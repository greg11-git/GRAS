import { useEffect, useMemo, useState } from 'react';
import { Icon } from '../components/Icon';
import { RoomScene, demoStations } from '../components/RoomScene';
import { reconcileLayout } from '../lib/room-layout';
const previewLayout = reconcileLayout(demoStations.map(p => p.id), { ...reconcileLayout([]), columns: 3, rows: 2 });
import { EmptyState, LoadingState, PageHeading, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, formatDateInput, formatDuration, formatMoney } from '../lib/format';
import type { DashboardSummary as Summary, PaymentTransaction, Session } from '../types';

export function DashboardPage() {
  const { api, token, navigate, user } = useApp();
  const today = new Date();
  const weekAgo = new Date(today);
  weekAgo.setDate(today.getDate() - 6);
  const [from, setFrom] = useState(formatDateInput(weekAgo));
  const [to, setTo] = useState(formatDateInput(today));
  const [summary, setSummary] = useState<Summary | null>(null);
  const [sessions, setSessions] = useState<Session[]>([]);
  const [transactions, setTransactions] = useState<PaymentTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [tick, setTick] = useState(Date.now());

  useEffect(() => {
    const timer = window.setInterval(() => setTick(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError('');
    const params = new URLSearchParams({ from, to });
    Promise.all([
      api<Summary>(`/dashboard/summary?${params}`, { token, signal: controller.signal }),
      api<Session[]>('/sessions', { token, signal: controller.signal }),
      api<PaymentTransaction[]>('/transactions', { token, signal: controller.signal }),
    ]).then(([result, sessionRows, paymentRows]) => {
      setSummary(result);
      setSessions(sessionRows || []);
      setTransactions(paymentRows || []);
    }).catch((cause) => {
      if (!controller.signal.aborted) setError(cause instanceof Error ? cause.message : 'Impossible de charger les indicateurs.');
    }).finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [api, token, from, to]);

  const chart = useMemo(() => {
    const rangeStart = new Date(`${from}T12:00:00`);
    const rangeEnd = new Date(`${to}T12:00:00`);
    const dayCount = Math.max(1, Math.floor((rangeEnd.getTime() - rangeStart.getTime()) / 86_400_000) + 1);
    const bucketCount = Math.min(7, dayCount);
    const days = Array.from({ length: bucketCount }, (_, index) => {
      const startOffset = Math.floor((index * dayCount) / bucketCount);
      const endOffset = Math.floor(((index + 1) * dayCount) / bucketCount) - 1;
      const start = new Date(rangeStart); start.setDate(start.getDate() + startOffset);
      const end = new Date(rangeStart); end.setDate(end.getDate() + endOffset);
      const startKey = formatDateInput(start);
      const endKey = formatDateInput(end);
      const amount = transactions.filter((transaction) => transaction.statut === 'PAYEE' && transaction.paidAt
        && transaction.paidAt.slice(0, 10) >= startKey && transaction.paidAt.slice(0, 10) <= endKey)
        .reduce((sum, transaction) => sum + Number(transaction.montant || 0), 0);
      const dateLabel = (date: Date) => `${date.getDate()}/${String(date.getMonth() + 1).padStart(2, '0')}`;
      return { key: startKey, label: startKey === endKey ? dateLabel(start) : `${dateLabel(start)}–${dateLabel(end)}`, amount };
    });
    const max = Math.max(1, ...days.map((day) => day.amount));
    return days.map((day) => ({ ...day, height: Math.max(5, Math.round((day.amount / max) * 100)) }));
  }, [transactions, from, to]);

  const liveSessions = sessions.filter((session) => session.statut === 'EN_COURS' || session.statut === 'EN_PAUSE')
    .slice(0, 4);
  const onGoingValue = (session: Session) => {
    const stored = Number(session.tempsRestantsSeconds || 0);
    const elapsed = session.statut === 'EN_COURS' && session.startedAt ? Math.max(0, Math.floor((tick - new Date(session.startedAt).getTime()) / 1000)) : 0;
    return Math.max(0, stored - elapsed);
  };

  return (
    <div className="page-stack">
      <PageHeading eyebrow="VOTRE SALLE, EN UN COUP D’ŒIL" title="Vue d’ensemble" description="Suivez l’activité et gardez le rythme de votre espace." action={<button className="button button-primary" onClick={() => navigate('sessions')}><Icon name="plus" size={17} />Nouvelle session</button>} />
      {error && <div className="error-banner"><Icon name="info" />{error}</div>}
      <div className="dashboard-toolbar"><span className="toolbar-note"><span className="live-dot" /> Données actualisées à la demande</span><div className="date-range"><label><span>Du</span><input type="date" value={from} max={to} onChange={(event) => setFrom(event.target.value)} /></label><span className="date-range-dash">—</span><label><span>Au</span><input type="date" value={to} min={from} onChange={(event) => setTo(event.target.value)} /></label></div></div>
      {loading && !summary ? <LoadingState /> : <>
        <div className="stat-grid">
          <StatCard icon="sessions" label="Sessions en cours" value={summary?.activeSessions ?? 0} note="Actives ou en pause" tone="violet" onClick={() => navigate('sessions')} />
          <StatCard icon="trend" label="Revenus encaissés" value={formatMoney(summary?.revenue)} note={`${summary?.paymentsReceived ?? 0} paiements sur la période`} tone="mint" />
          <StatCard icon="dashboard" label="Sessions enregistrées" value={summary?.totalSessions ?? 0} note="Depuis le démarrage" tone="blue" />
          <StatCard icon="wallet" label="Paiements reçus" value={summary?.paymentsReceived ?? 0} note="Sur la période sélectionnée" tone="amber" />
        </div>
        <section className="studio-entry"><div className="studio-entry-copy"><span className="eyebrow">LE STUDIO / CONFIGURATEUR 3D</span><h2>Une nouvelle perspective<br />sur votre salle.</h2><p>Imaginez la disposition de vos postes et trouvez l’équilibre de votre espace.</p>{user.role.toUpperCase().replace('ROLE_', '') === 'ADMIN' ? <button className="text-button" onClick={() => navigate('room')}>Composer ma salle <Icon name="chevron" size={16} /></button> : <button className="text-button" onClick={() => navigate('sessions')}>Retrouver mes sessions <Icon name="chevron" size={16} /></button>}</div><div className="studio-entry-art" aria-hidden="true"><RoomScene postes={demoStations} layout={previewLayout} decorative /><span>Illustration de la vue 3D</span></div></section>
        <div className="dashboard-grid">
          <section className="panel revenue-panel">
            <div className="panel-heading"><div><div className="eyebrow">ACTIVITÉ FINANCIÈRE</div><h2>Revenus encaissés</h2><p>Répartition sur la période sélectionnée</p></div><div className="panel-heading-icon"><Icon name="trend" size={17} /></div></div>
            <div className="chart-total"><strong>{formatMoney(summary?.revenue)}</strong><span><Icon name="arrowUp" size={14} /> période choisie</span></div>
            <div className="bar-chart" role="img" aria-label="Revenus sur la période sélectionnée">
              {chart.map((day) => <div className="bar-column" key={day.key} title={`${day.label} : ${formatMoney(day.amount)}`}><span className="bar-value">{day.amount > 0 ? formatMoney(day.amount) : ''}</span><div className="bar-track"><div className={`bar-fill ${day.key === to ? 'bar-fill-current' : ''}`} style={{ height: `${day.height}%` }} /></div><span className="bar-label">{day.label}</span></div>)}
            </div>
            <div className="chart-footnote"><span className="chart-legend-dot" /> Montants encaissés</div>
          </section>
          <section className="panel live-panel">
            <div className="panel-heading"><div><div className="eyebrow">SUIVI EN DIRECT</div><h2>Sessions actives <span className="live-count">{liveSessions.length}</span></h2><p>Les postes actuellement occupés</p></div><button className="text-button panel-link" onClick={() => navigate('sessions')}>Tout voir <Icon name="chevron" size={14} /></button></div>
            {liveSessions.length === 0 ? <EmptyState title="Aucune session active" detail="Démarrez une session pour la voir apparaître ici." action={<button className="button button-soft" onClick={() => navigate('sessions')}><Icon name="plus" size={16} />Créer une session</button>} /> : <div className="live-session-list">{liveSessions.map((session) => <div className="live-session-row" key={session.id}><span className={`station-avatar ${session.statut === 'EN_PAUSE' ? 'station-paused' : ''}`}><Icon name={session.statut === 'EN_PAUSE' ? 'pause' : 'play'} size={15} /></span><div className="live-session-copy"><b>{session.poste?.nom || session.poste?.code || `Poste ${session.poste?.id ?? '—'}`}</b><span>Session #{session.id} · {session.tarif?.nom || 'Tarif'}</span></div><div className="live-session-time"><b>{formatDuration(onGoingValue(session))}</b><StatusBadge value={session.statut} /></div></div>)}</div>}
            <div className="live-panel-footer"><span><span className="live-dot" /> {sessions.filter((session) => session.statut === 'EN_COURS').length} en cours</span><span>{sessions.filter((session) => session.statut === 'EN_PAUSE').length} en pause</span></div>
          </section>
        </div>
        <section className="panel recent-panel"><div className="panel-heading"><div><div className="eyebrow">DERNIERS ENCAISSEMENTS</div><h2>Transactions récentes</h2></div><button className="text-button panel-link" onClick={() => navigate('transactions')}>Voir les transactions <Icon name="chevron" size={14} /></button></div>
          {transactions.length === 0 ? <EmptyState title="Pas encore de transaction" detail="Les paiements de vos sessions apparaîtront ici." /> : <div className="table-wrap"><table><thead><tr><th>Session</th><th>Poste</th><th>Mode de paiement</th><th>Date</th><th className="align-right">Montant</th></tr></thead><tbody>{[...transactions].sort((a, b) => new Date(b.paidAt || b.createdAt || 0).getTime() - new Date(a.paidAt || a.createdAt || 0).getTime()).slice(0, 5).map((transaction) => <tr key={transaction.id}><td><span className="table-main">#{transaction.session?.id ?? '—'}</span></td><td>{transaction.session?.poste?.nom || transaction.session?.poste?.code || '—'}</td><td><span className="payment-method"><span className="payment-method-icon"><Icon name="wallet" size={14} /></span>{transaction.modePaiement}</span></td><td>{formatDate(transaction.paidAt || transaction.createdAt)}</td><td className="align-right table-amount">{formatMoney(transaction.montant)}</td></tr>)}</tbody></table></div>}
        </section>
      </>}
    </div>
  );
}

function StatCard({ icon, label, value, note, tone, onClick }: {
  icon: 'sessions' | 'trend' | 'dashboard' | 'wallet'; label: string; value: string | number; note: string; tone: string; onClick?: () => void;
}) {
  return <button className={`stat-card stat-${tone} ${onClick ? 'stat-clickable' : ''}`} onClick={onClick} disabled={!onClick}><div className="stat-top"><span className="stat-icon"><Icon name={icon} size={18} /></span><span className="stat-decoration"><Icon name="arrowUp" size={15} /></span></div><div className="stat-value">{value}</div><div className="stat-label">{label}</div><div className="stat-note">{note}</div></button>;
}
