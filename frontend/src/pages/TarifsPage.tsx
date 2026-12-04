import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, formatMoney } from '../lib/format';
import type { Poste, Tarif } from '../types';

export function TarifsPage() {
  const { api, token, notify } = useApp();
  const [tarifs, setTarifs] = useState<Tarif[]>([]);
  const [postes, setPostes] = useState<Poste[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<Tarif | null | 'new'>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try { const [tarifRows, posteRows] = await Promise.all([api<Tarif[]>('/tarifs', { token }), api<Poste[]>('/postes', { token })]); setTarifs(tarifRows || []); setPostes(posteRows || []); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les tarifs.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);

  async function save(data: Record<string, unknown>) {
    try { if (editing === 'new') await api('/tarifs', { method: 'POST', token, body: data }); else if (editing) await api(`/tarifs/${editing.id}`, { method: 'PUT', token, body: data }); notify(editing === 'new' ? 'La formule a été créée.' : 'La formule a été mise à jour.'); setEditing(null); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'La formule n’a pas pu être enregistrée.', 'error'); }
  }

  async function remove(tarif: Tarif) {
    if (!window.confirm(`Supprimer la formule « ${tarif.nom} » ?`)) return;
    try { await api(`/tarifs/${tarif.id}`, { method: 'DELETE', token }); notify('La formule a été supprimée.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'La formule ne peut pas être supprimée.', 'error'); }
  }

  const filtered = tarifs.filter((tarif) => tarif.nom.toLowerCase().includes(search.toLowerCase()));

  return <div className="page-stack">
    <PageHeading eyebrow="OFFRE COMMERCIALE" title="Tarifs" description="Définissez la durée et le prix des formules disponibles sur vos postes." action={<button className="button button-primary" onClick={() => setEditing('new')}><Icon name="plus" size={17} />Nouvelle formule</button>} />
    <div className="tarif-hero"><div className="tarif-hero-art"><div className="tarif-ring ring-a" /><div className="tarif-ring ring-b" /><div className="tarif-glow" /><div className="tarif-ticket"><Icon name="spark" size={21} /><span>GRAS</span></div></div><div className="tarif-hero-copy"><div className="eyebrow">UNE OFFRE LISIBLE, UNE SALLE QUI TOURNE</div><h2>Vos formules, au bon rythme.</h2><p>Chaque tarif associe un temps de jeu à un montant. Il peut être proposé sur un ou plusieurs postes.</p></div><div className="tarif-hero-stats"><div><b>{tarifs.length}</b><span>Formules</span></div><div><b>{tarifs.filter((tarif) => tarif.actif !== 0).length}</b><span>Actives</span></div></div></div>
    <section className="panel table-panel"><div className="panel-heading table-panel-heading"><div><div className="eyebrow">GRILLE TARIFAIRE</div><h2>Formules disponibles <span className="heading-count">{tarifs.length}</span></h2></div><div className="table-tools"><SearchInput value={search} onChange={setSearch} placeholder="Rechercher une formule" /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div></div>
      {loading ? <LoadingState /> : filtered.length === 0 ? <EmptyState title={tarifs.length ? 'Aucune formule trouvée' : 'Aucune formule créée'} detail={tarifs.length ? 'Essayez un autre nom.' : 'Créez une formule, puis associez-la à un ou plusieurs postes.'} action={!tarifs.length ? <button className="button button-soft" onClick={() => setEditing('new')}><Icon name="plus" size={15} />Créer une formule</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>FORMULE</th><th>DURÉE</th><th>PRIX</th><th>POSTES ASSOCIÉS</th><th>STATUT</th><th>MISE À JOUR</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filtered.map((tarif) => { const linked = postes.filter((poste) => poste.tarifs?.some((item) => item.id === tarif.id)); return <tr key={tarif.id}><td><span className="tarif-name"><span className="tarif-row-icon"><Icon name="clock" size={17} /></span><span><b>{tarif.nom}</b><small>Formule #{tarif.id}</small></span></span></td><td><span className="duration-value">{tarif.dureeMinutes}<small> min</small></span></td><td className="table-amount">{formatMoney(tarif.prix)}</td><td><div className="chip-list">{linked.length ? linked.slice(0, 3).map((poste) => <span className="mini-chip" key={poste.id}>{poste.code}</span>) : <span className="muted-copy">Non associée</span>}{linked.length > 3 && <span className="mini-chip">+{linked.length - 3}</span>}</div></td><td><StatusBadge value={tarif.actif === 0 ? 'OFFLINE' : 'DISPONIBLE'} /></td><td>{formatDate(tarif.updatedAt || tarif.createdAt, { dateStyle: 'medium' })}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Modifier" onClick={() => setEditing(tarif)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title="Supprimer" onClick={() => void remove(tarif)}><Icon name="trash" size={15} /></button></div></td></tr>; })}</tbody></table></div>}
      <div className="table-footer"><span>{filtered.length} formule{filtered.length === 1 ? '' : 's'}</span><span>Les sessions sont facturées selon le tarif au démarrage.</span></div>
    </section>
    {editing && <TarifModal tarif={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onSubmit={save} />}
  </div>;
}

function TarifModal({ tarif, onClose, onSubmit }: { tarif: Tarif | null; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [nom, setNom] = useState(tarif?.nom || '');
  const [dureeMinutes, setDureeMinutes] = useState(String(tarif?.dureeMinutes || 60));
  const [prix, setPrix] = useState(String(tarif?.prix ?? ''));
  const [actif, setActif] = useState(tarif ? tarif.actif !== 0 : true);
  function submit(event: FormEvent<HTMLFormElement>) { event.preventDefault(); onSubmit({ nom: nom.trim(), dureeMinutes: Number(dureeMinutes), prix: Number(prix), actif: actif ? 1 : 0 }); }
  return <Modal title={tarif ? 'Modifier la formule' : 'Créer une formule'} description="Les minutes ajoutées à une session sont calculées au prorata du prix de cette formule." onClose={onClose}>
    <Form onSubmit={submit} className="form-stack"><label className="field"><span>Nom de la formule</span><input value={nom} onChange={(event) => setNom(event.target.value)} placeholder="Ex. Session découverte" required maxLength={100} /></label>
      <div className="form-row"><label className="field"><span>Durée</span><div className="input-with-suffix"><input type="number" min="1" value={dureeMinutes} onChange={(event) => setDureeMinutes(event.target.value)} required /><span>minutes</span></div></label><label className="field"><span>Prix</span><div className="input-with-suffix"><input type="number" min="0" step="0.01" value={prix} onChange={(event) => setPrix(event.target.value)} required /><span>{import.meta.env.VITE_CURRENCY || 'XOF'}</span></div></label></div>
      <div className="price-preview-line"><span>Prix moyen par heure</span><b>{formatMoney(Number(prix || 0) * 60 / Math.max(1, Number(dureeMinutes)))}</b></div>
      <label className="switch-line"><span><b>Formule active</b><small>Une formule inactive ne peut pas être utilisée pour une nouvelle session.</small></span><input type="checkbox" checked={actif} onChange={(event) => setActif(event.target.checked)} /><i /></label>
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="check" size={16} />{tarif ? 'Enregistrer' : 'Créer la formule'}</button></div>
    </Form>
  </Modal>;
}
