import { useCallback, useEffect, useState } from 'react';
import { useApp } from '../context/AppContext';
import { Icon } from '../components/Icon';
import { EmptyState, LoadingState, PageHeading, StatusBadge } from '../components/Ui';
import { demoStations, RoomScene } from '../components/RoomScene';
import { moveStation, readLayout, reconcileLayout, type RoomLayout } from '../lib/room-layout';
import type { Poste } from '../types';

export function RoomPage() {
  const { api, user, navigate } = useApp();
  const storageKey = `gras.room.v1.${user.id}`;
  const [postes, setPostes] = useState<Poste[]>([]);
  const [layout, setLayout] = useState<RoomLayout>(() => {
    try { return reconcileLayout([], readLayout(localStorage.getItem(storageKey))); }
    catch { return reconcileLayout([]); }
  });
  const [selected, setSelected] = useState<number>();
  const [demo, setDemo] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saved, setSaved] = useState('');
  const [updated, setUpdated] = useState('');
  const [angle, setAngle] = useState(-26);
  const [zoom, setZoom] = useState(1);
  const [flat, setFlat] = useState(false);

  const load = useCallback(async (signal?: AbortSignal) => {
    setLoading(true); setError('');
    try {
      const rows = await api<Poste[]>('/postes', { signal });
      if (signal?.aborted) return;
      setPostes(rows);
      let persisted: RoomLayout | undefined;
      try { persisted = readLayout(localStorage.getItem(storageKey)); } catch { /* Local storage is optional. */ }
      setLayout(current => reconcileLayout(rows.map(p => p.id), persisted || current));
      setSelected(current => rows.some(p => p.id === current) ? current : rows[0]?.id);
      setUpdated(new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit' }).format(new Date()));
    } catch (cause) {
      if (!signal?.aborted) setError(cause instanceof Error ? cause.message : 'Les postes ne sont pas disponibles.');
    } finally { if (!signal?.aborted) setLoading(false); }
  }, [api, storageKey]);

  useEffect(() => { const controller = new AbortController(); void load(controller.signal); return () => controller.abort(); }, [load]);
  useEffect(() => {
    if (loading || error || demo) return;
    try { localStorage.setItem(storageKey, JSON.stringify(layout)); setSaved('Disposition enregistrée sur ce navigateur'); }
    catch { setSaved('Enregistrement indisponible : exportez votre disposition.'); }
  }, [layout, storageKey, loading, error, demo]);

  const stations = demo ? demoStations : postes;
  const current = stations.find(p => p.id === selected);
  const position = selected === undefined ? undefined : layout.positions[selected];
  const move = (column: number, row: number) => selected !== undefined && setLayout(value => moveStation(value, selected, column, row));

  function toggleDemo() {
    const next = !demo;
    setDemo(next);
    let previous;
    try { previous = readLayout(localStorage.getItem(storageKey)); } catch { /* Use default layout. */ }
    const rows = next ? demoStations : postes;
    setLayout(reconcileLayout(rows.map(p => p.id), next ? { ...reconcileLayout([]), columns: 3, rows: 3 } : previous));
    setSelected(rows[0]?.id);
  }

  function exportPlan() {
    const blob = new Blob([JSON.stringify({ ...layout, stations: stations.map(p => ({ id: p.id, code: p.code, nom: p.nom })), demo }, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a'); link.href = url; link.download = 'gras-disposition-salle.json'; link.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  return <div className="page-stack room-page">
    <PageHeading eyebrow="VOTRE ESPACE, SOUS UN NOUVEL ANGLE" title="Composez votre salle." description="Placez vos postes. Ajustez l’ambiance. Visualisez chaque détail." action={<button className="button button-secondary" onClick={() => navigate('postes')}><Icon name="plus" size={16} />Gérer les postes</button>} />
    {error && <div className="error-banner" role="alert">{error}<button className="text-button" onClick={() => void load()}>Réessayer</button></div>}
    <div className="room-workbench">
      <section className="room-viewport panel" aria-label="Aperçu de la salle">
        <div className="room-viewport-top flex flex-wrap items-center justify-between gap-3">
          <div><span className="eyebrow">{demo ? 'SALLE DE DÉMONSTRATION' : 'PLAN DE VOTRE SALLE'}</span><p>{stations.length} poste{stations.length !== 1 ? 's' : ''} · grille {layout.columns} × {layout.rows}</p></div>
          <div className="segmented-control" aria-label="Mode de visualisation"><button aria-pressed={!flat} onClick={() => setFlat(false)}>Vue 3D</button><button aria-pressed={flat} onClick={() => setFlat(true)}>Plan 2D</button></div>
        </div>
        {loading ? <LoadingState /> : <RoomScene postes={stations} layout={layout} selected={selected} onSelect={setSelected} angle={flat ? 0 : angle} zoom={zoom} flat={flat} />}
        {!loading && stations.length === 0 && <div className="room-empty-overlay"><EmptyState title="Votre salle prend forme ici" detail="Ajoutez vos postes ou explorez un exemple de disposition." action={<button className="button button-primary" onClick={toggleDemo}>Essayer la démonstration<Icon name="chevron" size={16} /></button>} /></div>}
        <div className="room-camera flex flex-wrap items-center justify-between gap-4">
          <label>Rotation <input aria-label="Rotation de la vue" type="range" min="-70" max="70" value={angle} disabled={flat} onChange={e => setAngle(Number(e.target.value))} /></label>
          <label>Zoom <input aria-label="Zoom de la vue" type="range" min="0.6" max="1.4" step="0.05" value={zoom} onChange={e => setZoom(Number(e.target.value))} /></label>
          <button className="icon-button" title="Recentrer la vue" aria-label="Recentrer la vue" onClick={() => { setAngle(-26); setZoom(1); }}><Icon name="refresh" size={16} /></button>
        </div>
      </section>
      <aside className="room-inspector panel" aria-label="Réglages de la salle">
        <div className="inspector-heading"><span className="eyebrow">CONFIGURATEUR</span><h2>À votre mesure.</h2></div>
        <fieldset><legend>01 / La disposition</legend>
          <div className="grid grid-cols-2 gap-3"><label className="field"><span>Colonnes</span><select value={layout.columns} onChange={e => setLayout(value => reconcileLayout(stations.map(p => p.id), { ...value, columns: Number(e.target.value) }))}>{Array.from({ length: 9 }, (_, i) => <option key={i} value={i + 2}>{i + 2}</option>)}</select></label>
            <label className="field"><span>Rangées</span><select value={layout.rows} onChange={e => setLayout(value => reconcileLayout(stations.map(p => p.id), { ...value, rows: Number(e.target.value) }))}>{Array.from({ length: Math.max(10, layout.rows) - 1 }, (_, i) => i + 2).filter(n => n * layout.columns >= stations.length).map(n => <option key={n}>{n}</option>)}</select></label></div>
          <button className="text-button" onClick={() => setLayout(value => reconcileLayout(stations.map(p => p.id), { ...value, positions: {} }))}>Aligner automatiquement <Icon name="refresh" size={13} /></button>
        </fieldset>
        <fieldset><legend>02 / L’ambiance</legend><div className="ambience-options flex gap-2">{(['violet', 'mint', 'amber'] as const).map(tone => <button key={tone} className={`ambience-option atmosphere-${tone}`} aria-pressed={layout.atmosphere === tone} onClick={() => setLayout(value => ({ ...value, atmosphere: tone }))}><i />{tone === 'violet' ? 'Violet' : tone === 'mint' ? 'Menthe' : 'Ambre'}</button>)}</div><p className="control-help">Éclairage de l’aperçu uniquement.</p></fieldset>
        <fieldset><legend>03 / Le poste sélectionné</legend>
          <label className="field"><span className="sr-only">Poste à déplacer</span><select aria-label="Poste à déplacer" disabled={!stations.length} value={selected ?? ''} onChange={e => setSelected(Number(e.target.value))}>{!stations.length && <option value="">Aucun poste</option>}{stations.map(p => <option key={p.id} value={p.id}>{p.code} — {p.nom || 'Poste'}</option>)}</select></label>
          {current && position && <><div className="station-inspector-meta"><StatusBadge value={current.actif === 0 ? 'OFFLINE' : current.statut} /><span>Col. {position.column + 1} · Rangée {position.row + 1}</span></div>
            <div className="placement-grid" style={{ gridTemplateColumns: `repeat(${layout.columns}, 1fr)` }} aria-label="Emplacements disponibles">{Array.from({ length: layout.rows * layout.columns }, (_, index) => {
              const column = index % layout.columns, row = Math.floor(index / layout.columns);
              const occupant = stations.find(p => layout.positions[p.id]?.column === column && layout.positions[p.id]?.row === row);
              return <button key={index} className={`${occupant ? 'cell-occupied' : ''} ${occupant?.id === selected ? 'cell-selected' : ''}`} aria-label={`Placer en colonne ${column + 1}, rangée ${row + 1}${occupant ? `, échanger avec ${occupant.code}` : ''}`} aria-pressed={occupant?.id === selected} onClick={() => move(column, row)}>{occupant ? <Icon name="postes" size={12} /> : '·'}</button>;
            })}</div><p className="control-help">Choisissez une case. Deux postes échangent leur place si la case est occupée.</p>
            <button className="button button-secondary w-full" onClick={() => setLayout(value => ({ ...value, positions: { ...value.positions, [current.id]: { ...position, rotation: (position.rotation + 90) % 360 } } }))}><Icon name="refresh" size={15} />Pivoter le poste · {position.rotation}°</button>
          </>}
        </fieldset>
      </aside>
    </div>
    <div className="room-save-bar flex flex-wrap items-center justify-between gap-4"><div role="status"><Icon name={demo ? 'info' : 'check'} size={16} /><span>{demo ? 'Démonstration : aucun poste réel n’est créé ou modifié.' : saved}<small>{!demo && updated ? `États des postes relevés à ${updated}.` : 'Explorez librement les réglages.'}</small></span></div><div className="flex flex-wrap gap-2"><button className="button button-secondary" onClick={exportPlan}><Icon name="download" size={15} />Exporter le plan</button>{demo ? <button className="button button-soft" onClick={toggleDemo}>Revenir à ma salle</button> : <button className="button button-secondary" disabled={loading} onClick={() => void load()}><Icon name="refresh" size={15} />Actualiser les postes</button>}</div></div>
  </div>;
}
