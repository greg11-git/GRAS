import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, formatMoney } from '../lib/format';
import type { Poste, Tarif } from '../types';

export function PostesPage() {
  const { api, token, notify } = useApp();
  const [postes, setPostes] = useState<Poste[]>([]);
  const [tarifs, setTarifs] = useState<Tarif[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<Poste | null | 'new'>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [posteRows, tarifRows] = await Promise.all([api<Poste[]>('/postes', { token }), api<Tarif[]>('/tarifs', { token })]);
      setPostes(posteRows || []); setTarifs(tarifRows || []);
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les postes.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);

  async function save(payload: Record<string, unknown>) {
    try {
      if (editing === 'new') await api('/postes', { method: 'POST', token, body: payload });
      else if (editing) await api(`/postes/${editing.id}`, { method: 'PUT', token, body: payload });
      notify(editing === 'new' ? 'Le poste a été créé.' : 'Le poste a été mis à jour.');
      setEditing(null); await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Le poste n’a pas pu être enregistré.', 'error'); }
  }

  async function remove(poste: Poste) {
    if (!window.confirm(`Supprimer le poste « ${poste.nom || poste.code} » ?`)) return;
    try { await api(`/postes/${poste.id}`, { method: 'DELETE', token }); notify('Le poste a été supprimé.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Le poste ne peut pas être supprimé.', 'error'); }
  }

  const filtered = postes.filter((poste) => `${poste.code} ${poste.nom || ''} ${poste.type || ''}`.toLowerCase().includes(search.toLowerCase()));
  const availableCount = postes.filter((poste) => poste.statut === 'DISPONIBLE' && poste.actif !== 0).length;

  return <div className="page-stack">
    <PageHeading eyebrow="CONFIGURATION DE LA SALLE" title="Postes" description="Organisez les stations et les formules proposées à vos clients." action={<button className="button button-primary" onClick={() => setEditing('new')}><Icon name="plus" size={17} />Ajouter un poste</button>} />
    <div className="resource-summary-row"><div className="resource-summary"><span className="resource-summary-icon resource-lilac"><Icon name="postes" /></span><span><b>{postes.length}</b><small>Postes configurés</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-green"><Icon name="play" /></span><span><b>{availableCount}</b><small>Prêts à l’emploi</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-amber"><Icon name="tarifs" /></span><span><b>{tarifs.filter((tarif) => tarif.actif !== 0).length}</b><small>Formules actives</small></span></div><div className="resource-summary resource-summary-search"><SearchInput value={search} onChange={setSearch} placeholder="Code, nom ou type" /></div></div>
    <section className="panel table-panel"><div className="panel-heading table-panel-heading"><div><div className="eyebrow">INVENTAIRE</div><h2>Postes de jeu <span className="heading-count">{postes.length}</span></h2></div><button className="icon-button subtle" title="Actualiser" onClick={() => void load()}><Icon name="refresh" size={16} /></button></div>
      {loading ? <LoadingState /> : filtered.length === 0 ? <EmptyState title={postes.length ? 'Aucun poste trouvé' : 'Aucun poste configuré'} detail={postes.length ? 'Essayez un autre terme de recherche.' : 'Ajoutez votre premier poste puis associez-lui des formules.'} action={!postes.length ? <button className="button button-soft" onClick={() => setEditing('new')}><Icon name="plus" size={15} />Ajouter un poste</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>POSTE</th><th>TYPE</th><th>FORMULES</th><th>STATUT</th><th>AJOUTÉ LE</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filtered.map((poste) => <tr key={poste.id}><td><span className="station-name"><span className="station-mini station-mini-lilac"><Icon name="postes" size={14} /></span><span><b>{poste.nom || poste.code}</b><small>{poste.code}</small></span></span></td><td>{poste.type || <span className="muted-copy">Non précisé</span>}</td><td><div className="chip-list">{poste.tarifs?.length ? poste.tarifs.map((tarif) => <span className="mini-chip" key={tarif.id}>{tarif.nom}</span>) : <span className="muted-copy">Aucune formule</span>}</div></td><td><StatusBadge value={poste.actif === 0 ? 'OFFLINE' : poste.statut || 'DISPONIBLE'} /></td><td>{formatDate(poste.createdAt, { dateStyle: 'medium' })}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Modifier" onClick={() => setEditing(poste)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title="Supprimer" onClick={() => void remove(poste)}><Icon name="trash" size={15} /></button></div></td></tr>)}</tbody></table></div>}
      <div className="table-footer"><span>{filtered.length} poste{filtered.length === 1 ? '' : 's'}</span><span>Les postes actifs peuvent recevoir une session.</span></div>
    </section>
    {editing && <PosteModal poste={editing === 'new' ? null : editing} tarifs={tarifs} onClose={() => setEditing(null)} onSubmit={save} />}
  </div>;
}

function PosteModal({ poste, tarifs, onClose, onSubmit }: { poste: Poste | null; tarifs: Tarif[]; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [code, setCode] = useState(poste?.code || '');
  const [nom, setNom] = useState(poste?.nom || '');
  const [type, setType] = useState(poste?.type || '');
  const [statut, setStatut] = useState(poste?.statut || 'DISPONIBLE');
  const [actif, setActif] = useState(poste ? poste.actif !== 0 : true);
  const [tarifIds, setTarifIds] = useState<number[]>(poste?.tarifs?.map((tarif) => tarif.id) || []);
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit({ code: code.trim(), nom: nom.trim(), type: type.trim() || null, statut, actif: actif ? 1 : 0, tarifs: tarifIds.map((id) => ({ id })) });
  }
  return <Modal title={poste ? 'Modifier le poste' : 'Ajouter un poste'} description="Un poste relie une station physique à ses formules de jeu." onClose={onClose}>
    <Form onSubmit={submit} className="form-stack"><div className="form-row"><label className="field"><span>Code du poste</span><input value={code} onChange={(event) => setCode(event.target.value)} placeholder="Ex. P-01" required maxLength={50} /></label><label className="field"><span>Nom affiché</span><input value={nom} onChange={(event) => setNom(event.target.value)} placeholder="Ex. PlayStation 5" maxLength={100} /></label></div>
      <label className="field"><span>Type de station</span><input value={type} onChange={(event) => setType(event.target.value)} placeholder="PS5, Xbox, PC…" maxLength={50} /></label>
      <label className="field"><span>État</span><select value={statut} onChange={(event) => setStatut(event.target.value)}><option value="DISPONIBLE">Disponible</option><option value="OCCUPE">Occupé</option><option value="MAINTENANCE">Maintenance</option></select></label>
      <div className="field"><span>Formules associées</span>{tarifs.length ? <div className="checkbox-grid">{tarifs.map((tarif) => <label className="check-card" key={tarif.id}><input type="checkbox" checked={tarifIds.includes(tarif.id)} onChange={(event) => setTarifIds((current) => event.target.checked ? [...current, tarif.id] : current.filter((id) => id !== tarif.id))} /><span><b>{tarif.nom}</b><small>{tarif.dureeMinutes} min · {formatMoney(tarif.prix)}</small></span></label>)}</div> : <p className="muted-copy">Créez d’abord une formule dans la rubrique Tarifs.</p>}</div>
      <label className="switch-line"><span><b>Poste actif</b><small>Un poste désactivé ne peut pas recevoir de nouvelle session.</small></span><input type="checkbox" checked={actif} onChange={(event) => setActif(event.target.checked)} /><i /></label>
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="check" size={16} />{poste ? 'Enregistrer' : 'Créer le poste'}</button></div>
    </Form>
  </Modal>;
}
