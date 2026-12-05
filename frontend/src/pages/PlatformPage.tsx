import { useEffect, useState } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, LoadingState, PageHeading } from '../components/Ui';
import { apiRequest } from '../lib/api';
import { formatDate } from '../lib/format';

type PlatformSummary = {
  totalRooms: number;
  activeRooms: number;
  suspendedRooms: number;
  totalSessions: number;
  declaredRoomReceipts: number;
};

type RoomListing = {
  id: number;
  name: string;
  status: string;
  createdAt: string;
  ownerName: string | null;
  ownerEmail: string | null;
};
type RoomPage = { items: RoomListing[]; page: number; totalPages: number };

type AuditEvent = {
  id: number;
  actorEmail: string;
  roomId: number | null;
  action: string;
  targetType: string;
  targetId: number;
  occurredAt: string;
};

export function PlatformPage({ token, onRoomSpace, onLogout }: {
  token: string;
  onRoomSpace?: () => void;
  onLogout: () => void;
}) {
  const [summary, setSummary] = useState<PlatformSummary | null>(null);
  const [rooms, setRooms] = useState<RoomListing[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [events, setEvents] = useState<AuditEvent[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [newRoomName, setNewRoomName] = useState('');
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    Promise.all([
      apiRequest<PlatformSummary>('/platform/summary', { token }),
      apiRequest<RoomPage>(`/platform/rooms?page=${page}`, { token }),
      apiRequest<AuditEvent[]>('/audit/platform', { token }),
    ]).then(([nextSummary, nextRooms, nextEvents]) => {
      if (active) { setSummary(nextSummary); setRooms(nextRooms.items); setTotalPages(nextRooms.totalPages); setEvents(nextEvents); }
    }).catch(cause => { if (active) setError(cause instanceof Error ? cause.message : 'Chargement impossible.'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [token, page, refreshKey]);

  async function createRoom(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (creating) return;
    setCreating(true);
    setCreateError('');
    try {
      await apiRequest<RoomListing>('/platform/rooms', {
        token, method: 'POST', body: { name: newRoomName.trim() },
      });
      setNewRoomName('');
      setPage(0);
      setRefreshKey(value => value + 1);
    } catch (cause) {
      setCreateError(cause instanceof Error ? cause.message : 'Création impossible.');
    } finally {
      setCreating(false);
    }
  }

  return <div className="platform-shell">
    <header className="platform-topbar"><span className="platform-brand"><span className="brand-mark"><Icon name="spark" size={18} /></span> GRAS <small>PLATEFORME</small></span><div>{onRoomSpace && <button className="button button-secondary" onClick={onRoomSpace}>Mon espace salle</button>}<button className="button button-secondary" onClick={onLogout}>Se déconnecter</button></div></header>
    <main className="platform-content">
      <PageHeading eyebrow="ADMINISTRATION DE LA PLATEFORME" title="Vue générale" description="Suivi des salles et de leur activité déclarée." />
      {error && <div className="error-banner" role="alert">{error}</div>}
      {loading ? <LoadingState /> : <>
        <div className="platform-stats">
          <article><small>Salles inscrites</small><strong>{summary?.totalRooms ?? 0}</strong></article>
          <article><small>Salles actives</small><strong>{summary?.activeRooms ?? 0}</strong></article>
          <article><small>Salles suspendues</small><strong>{summary?.suspendedRooms ?? 0}</strong></article>
          <article><small>Sessions enregistrées</small><strong>{summary?.totalSessions ?? 0}</strong></article>
        </div>
        <section className="panel platform-finance"><div><span className="eyebrow">ACTIVITÉ DES SALLES</span><h2>Recettes déclarées</h2><p>Encaissements de sessions enregistrés par les salles. Ce montant n’est pas le revenu des abonnements GRAS.</p></div><strong>{new Intl.NumberFormat('fr-CM', { style: 'currency', currency: 'XAF', maximumFractionDigits: 0 }).format(summary?.declaredRoomReceipts ?? 0)}</strong></section>
        <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><span className="eyebrow">CLIENTS</span><h2>Salles</h2></div></div></div>
          <form className="platform-room-form" onSubmit={event => void createRoom(event)}>
            <label htmlFor="new-room-name">Nouvelle salle</label>
            <div><input id="new-room-name" value={newRoomName} onChange={event => setNewRoomName(event.target.value)} placeholder="Nom de la salle" maxLength={120} required /><button className="button button-primary" type="submit" disabled={creating}>{creating ? 'Création…' : 'Créer la salle'}</button></div>
            <small>La salle reste en attente jusqu’à l’attribution d’un propriétaire.</small>
            {createError && <p role="alert" className="form-error">{createError}</p>}
          </form>
          {rooms.length === 0 ? <EmptyState title="Aucune salle enregistrée" detail="Les nouvelles salles apparaîtront ici après leur création et invitation." /> :
            <div className="table-wrap"><table><thead><tr><th>SALLE</th><th>PROPRIÉTAIRE</th><th>STATUT</th><th>INSCRIPTION</th></tr></thead><tbody>{rooms.map(room => <tr key={room.id}><td><span className="table-main">{room.name}</span><span className="table-sub">#{room.id}</span></td><td>{room.ownerName || 'À attribuer'}<span className="table-sub">{room.ownerEmail || ''}</span></td><td>{room.status === 'ACTIVE' ? 'Active' : room.status === 'SUSPENDED' ? 'Suspendue' : room.status === 'PENDING' ? 'En attente' : room.status}</td><td>{formatDate(room.createdAt, { dateStyle: 'medium' })}</td></tr>)}</tbody></table></div>}
          {totalPages > 1 && <div className="platform-pagination"><button className="button button-secondary" disabled={page === 0} onClick={() => setPage(value => value - 1)}>Précédent</button><span>Page {page + 1} sur {totalPages}</span><button className="button button-secondary" disabled={page >= totalPages - 1} onClick={() => setPage(value => value + 1)}>Suivant</button></div>}
        </section>
        <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><span className="eyebrow">TRAÇABILITÉ</span><h2>Actions récentes</h2><p>Les 100 dernières opérations sensibles enregistrées.</p></div></div></div>
          {events.length === 0 ? <EmptyState title="Aucune action enregistrée" detail="Les modifications de permissions et les encaissements déclarés apparaîtront ici." /> :
            <div className="table-wrap"><table><thead><tr><th>ACTION</th><th>AUTEUR</th><th>SALLE</th><th>DATE</th></tr></thead><tbody>{events.map(event => <tr key={event.id}><td><span className="table-main">{event.action === 'TEAM_ACCESS_UPDATED' ? 'Accès d’un membre modifié' : event.action === 'TEAM_ACCESS_DEACTIVATED' ? 'Accès d’un membre désactivé' : event.action === 'ROOM_PAYMENT_RECORDED' ? 'Encaissement déclaré' : event.action}</span><span className="table-sub">{event.targetType} #{event.targetId}</span></td><td>{event.actorEmail}</td><td>{event.roomId ?? 'Plateforme'}</td><td>{formatDate(event.occurredAt, { dateStyle: 'medium', timeStyle: 'short' })}</td></tr>)}</tbody></table></div>}
        </section>
      </>}
    </main>
  </div>;
}
