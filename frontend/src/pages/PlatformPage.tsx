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

export function PlatformPage({ token, onRoomSpace, onLogout }: {
  token: string;
  onRoomSpace?: () => void;
  onLogout: () => void;
}) {
  const [summary, setSummary] = useState<PlatformSummary | null>(null);
  const [rooms, setRooms] = useState<RoomListing[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<PlatformSummary>('/platform/summary', { token }),
      apiRequest<RoomListing[]>('/platform/rooms', { token }),
    ]).then(([nextSummary, nextRooms]) => {
      if (active) { setSummary(nextSummary); setRooms(nextRooms); }
    }).catch(cause => { if (active) setError(cause instanceof Error ? cause.message : 'Chargement impossible.'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [token]);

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
          {rooms.length === 0 ? <EmptyState title="Aucune salle enregistrée" detail="Les nouvelles salles apparaîtront ici après leur création et invitation." /> :
            <div className="table-wrap"><table><thead><tr><th>SALLE</th><th>PROPRIÉTAIRE</th><th>STATUT</th><th>INSCRIPTION</th></tr></thead><tbody>{rooms.map(room => <tr key={room.id}><td><span className="table-main">{room.name}</span><span className="table-sub">#{room.id}</span></td><td>{room.ownerName || 'À attribuer'}<span className="table-sub">{room.ownerEmail || ''}</span></td><td>{room.status === 'ACTIVE' ? 'Active' : room.status === 'SUSPENDED' ? 'Suspendue' : room.status}</td><td>{formatDate(room.createdAt, { dateStyle: 'medium' })}</td></tr>)}</tbody></table></div>}
        </section>
      </>}
    </main>
  </div>;
}
