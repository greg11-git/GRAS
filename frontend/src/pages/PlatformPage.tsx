import { useEffect, useState } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, LoadingState, PageHeading } from '../components/Ui';
import { apiRequest } from '../lib/api';
import { formatDate } from '../lib/format';
import { InvitationDelivery, type IssuedInvitation } from '../components/InvitationDelivery';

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
type SubscriptionPayment = {
  id: number; roomId: number; roomName: string; periodStart: string; amount: number;
  currency: string; paymentMethod: string; reference: string; recordedAt: string;
};
type SubscriptionOverview = { revenue: number; recentPayments: SubscriptionPayment[] };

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
  const [ownerRoom, setOwnerRoom] = useState<RoomListing | null>(null);
  const [ownerEmail, setOwnerEmail] = useState('');
  const [issuedInvitation, setIssuedInvitation] = useState<IssuedInvitation | null>(null);
  const [inviting, setInviting] = useState(false);
  const [inviteError, setInviteError] = useState('');
  const [subscriptions, setSubscriptions] = useState<SubscriptionOverview | null>(null);
  const [billRoom, setBillRoom] = useState<RoomListing | null>(null);
  const [billMonth, setBillMonth] = useState(new Date().toISOString().slice(0, 7));
  const [billMethod, setBillMethod] = useState('MTN_MOMO');
  const [billReference, setBillReference] = useState('');
  const [billBusy, setBillBusy] = useState(false);
  const [billError, setBillError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    Promise.all([
      apiRequest<PlatformSummary>('/platform/summary', { token }),
      apiRequest<RoomPage>(`/platform/rooms?page=${page}`, { token }),
      apiRequest<AuditEvent[]>('/audit/platform', { token }),
      apiRequest<SubscriptionOverview>('/platform/subscriptions', { token }),
    ]).then(([nextSummary, nextRooms, nextEvents, nextSubscriptions]) => {
      if (active) { setSummary(nextSummary); setRooms(nextRooms.items); setTotalPages(nextRooms.totalPages); setEvents(nextEvents); setSubscriptions(nextSubscriptions); }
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

  async function inviteOwner(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!ownerRoom || inviting) return;
    setInviting(true);
    setInviteError('');
    try {
      setIssuedInvitation(await apiRequest<IssuedInvitation>(`/platform/rooms/${ownerRoom.id}/invitations`, {
        token, method: 'POST', body: { email: ownerEmail.trim() },
      }));
      setOwnerRoom(null);
      setOwnerEmail('');
    } catch (cause) {
      setInviteError(cause instanceof Error ? cause.message : 'Invitation impossible.');
    } finally { setInviting(false); }
  }

  async function recordSubscription(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!billRoom || billBusy) return;
    setBillBusy(true);
    setBillError('');
    try {
      await apiRequest(`/platform/rooms/${billRoom.id}/subscription-payments`, {
        token, method: 'POST', body: {
          periodStart: `${billMonth}-01`, method: billMethod, reference: billReference.trim(),
        },
      });
      setBillRoom(null);
      setBillReference('');
      setRefreshKey(value => value + 1);
    } catch (cause) {
      setBillError(cause instanceof Error ? cause.message : 'Déclaration impossible.');
    } finally { setBillBusy(false); }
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
        <section className="panel platform-finance"><div><span className="eyebrow">ABONNEMENTS GRAS</span><h2>Règlements déclarés</h2><p>Montants enregistrés manuellement par l’administration après vérification du paiement. Aucun paiement automatique n’est effectué.</p></div><strong>{new Intl.NumberFormat('fr-CM', { style: 'currency', currency: 'XAF', maximumFractionDigits: 0 }).format(subscriptions?.revenue ?? 0)}</strong></section>
        <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><span className="eyebrow">CLIENTS</span><h2>Salles</h2></div></div></div>
          <form className="platform-room-form" onSubmit={event => void createRoom(event)}>
            <label htmlFor="new-room-name">Nouvelle salle</label>
            <div><input id="new-room-name" value={newRoomName} onChange={event => setNewRoomName(event.target.value)} placeholder="Nom de la salle" maxLength={120} required /><button className="button button-primary" type="submit" disabled={creating}>{creating ? 'Création…' : 'Créer la salle'}</button></div>
            <small>La salle reste en attente jusqu’à l’attribution d’un propriétaire.</small>
            {createError && <p role="alert" className="form-error">{createError}</p>}
          </form>
          {rooms.length === 0 ? <EmptyState title="Aucune salle enregistrée" detail="Les nouvelles salles apparaîtront ici après leur création et invitation." /> :
            <div className="table-wrap"><table><thead><tr><th>SALLE</th><th>PROPRIÉTAIRE</th><th>STATUT</th><th>INSCRIPTION</th><th>ACTION</th></tr></thead><tbody>{rooms.map(room => <tr key={room.id}><td><span className="table-main">{room.name}</span><span className="table-sub">#{room.id}</span></td><td>{room.ownerName || 'À attribuer'}<span className="table-sub">{room.ownerEmail || ''}</span></td><td>{room.status === 'ACTIVE' ? 'Active' : room.status === 'SUSPENDED' ? 'Suspendue' : room.status === 'PENDING' ? 'En attente' : room.status}</td><td>{formatDate(room.createdAt, { dateStyle: 'medium' })}</td><td>{!room.ownerEmail && room.status === 'PENDING' && <button type="button" className="button button-secondary" onClick={() => { setOwnerRoom(room); setIssuedInvitation(null); setInviteError(''); }}>Inviter le propriétaire</button>}{room.status === 'ACTIVE' && <button type="button" className="button button-secondary" onClick={() => { setBillRoom(room); setBillError(''); }}>Déclarer un règlement</button>}</td></tr>)}</tbody></table></div>}
          {ownerRoom && <form className="platform-room-form" onSubmit={event => void inviteOwner(event)}><label htmlFor="owner-email">Adresse e-mail du propriétaire de {ownerRoom.name}</label><div><input id="owner-email" type="email" value={ownerEmail} onChange={event => setOwnerEmail(event.target.value)} required maxLength={150} /><button type="submit" className="button button-primary" disabled={inviting}>{inviting ? 'Création…' : 'Créer l’invitation'}</button><button type="button" className="button button-secondary" onClick={() => setOwnerRoom(null)}>Annuler</button></div>{inviteError && <p role="alert" className="form-error">{inviteError}</p>}</form>}
          {issuedInvitation && <InvitationDelivery invitation={issuedInvitation} onClose={() => setIssuedInvitation(null)} />}
          {billRoom && <form className="platform-room-form" onSubmit={event => void recordSubscription(event)}><h3>Abonnement de {billRoom.name}</h3><p>Déclarez ce mois comme payé uniquement après avoir reçu et vérifié le règlement. Le serveur calcule 5 000 FCFA pour 10 postes, puis 500 FCFA par poste supplémentaire.</p><div><label className="field"><span>Mois</span><input type="month" value={billMonth} onChange={event => setBillMonth(event.target.value)} required /></label><label className="field"><span>Mode reçu</span><select value={billMethod} onChange={event => setBillMethod(event.target.value)}><option value="MTN_MOMO">MTN MoMo</option><option value="ORANGE_MONEY">Orange Money</option><option value="CASH">Espèces</option><option value="BANK_TRANSFER">Virement</option></select></label><label className="field"><span>Référence ou reçu</span><input value={billReference} onChange={event => setBillReference(event.target.value)} required maxLength={100} /></label><button className="button button-primary" type="submit" disabled={billBusy}>{billBusy ? 'Enregistrement…' : 'Marquer comme payé'}</button><button className="button button-secondary" type="button" onClick={() => setBillRoom(null)}>Annuler</button></div>{billError && <p role="alert" className="form-error">{billError}</p>}</form>}
          {totalPages > 1 && <div className="platform-pagination"><button className="button button-secondary" disabled={page === 0} onClick={() => setPage(value => value - 1)}>Précédent</button><span>Page {page + 1} sur {totalPages}</span><button className="button button-secondary" disabled={page >= totalPages - 1} onClick={() => setPage(value => value + 1)}>Suivant</button></div>}
        </section>
        <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><span className="eyebrow">FACTURATION MANUELLE</span><h2>Derniers règlements</h2></div></div></div>{subscriptions?.recentPayments.length ? <div className="table-wrap"><table><thead><tr><th>SALLE</th><th>MOIS</th><th>MONTANT</th><th>MODE</th><th>RÉFÉRENCE</th></tr></thead><tbody>{subscriptions.recentPayments.map(payment => <tr key={payment.id}><td>{payment.roomName}</td><td>{payment.periodStart.slice(0, 7)}</td><td>{new Intl.NumberFormat('fr-CM').format(payment.amount)} FCFA</td><td>{payment.paymentMethod}</td><td>{payment.reference}</td></tr>)}</tbody></table></div> : <EmptyState title="Aucun règlement déclaré" detail="Les paiements vérifiés et saisis apparaîtront ici." />}</section>
        <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><span className="eyebrow">TRAÇABILITÉ</span><h2>Actions récentes</h2><p>Les 100 dernières opérations sensibles enregistrées.</p></div></div></div>
          {events.length === 0 ? <EmptyState title="Aucune action enregistrée" detail="Les modifications de permissions et les encaissements déclarés apparaîtront ici." /> :
            <div className="table-wrap"><table><thead><tr><th>ACTION</th><th>AUTEUR</th><th>SALLE</th><th>DATE</th></tr></thead><tbody>{events.map(event => <tr key={event.id}><td><span className="table-main">{event.action === 'TEAM_ACCESS_UPDATED' ? 'Accès d’un membre modifié' : event.action === 'TEAM_ACCESS_DEACTIVATED' ? 'Accès d’un membre désactivé' : event.action === 'ROOM_PAYMENT_RECORDED' ? 'Encaissement déclaré' : event.action}</span><span className="table-sub">{event.targetType} #{event.targetId}</span></td><td>{event.actorEmail}</td><td>{event.roomId ?? 'Plateforme'}</td><td>{formatDate(event.occurredAt, { dateStyle: 'medium', timeStyle: 'short' })}</td></tr>)}</tbody></table></div>}
        </section>
      </>}
    </main>
  </div>;
}
