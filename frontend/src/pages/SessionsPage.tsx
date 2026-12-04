import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, formatDuration, formatMoney, parseDetails } from '../lib/format';
import type { PaymentTransaction, Poste, Session, SessionEvent, Tarif } from '../types';

const activeStatuses = ['EN_COURS', 'EN_PAUSE'];

export function SessionsPage() {
  const { api, token, notify, user } = useApp();
  const [sessions, setSessions] = useState<Session[]>([]);
  const [postes, setPostes] = useState<Poste[]>([]);
  const [tarifs, setTarifs] = useState<Tarif[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('Toutes');
  const [search, setSearch] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [addTimeSession, setAddTimeSession] = useState<Session | null>(null);
  const [detailSession, setDetailSession] = useState<Session | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError('');
    try {
      const [sessionRows, posteRows, tarifRows] = await Promise.all([
        api<Session[]>('/sessions', { token }),
        api<Poste[]>('/postes', { token }),
        api<Tarif[]>('/tarifs', { token }),
      ]);
      setSessions(sessionRows || []); setPostes(posteRows || []); setTarifs(tarifRows || []);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Impossible de charger les sessions.'); }
    finally { setLoading(false); }
  }, [api, token]);

  useEffect(() => { void load(); }, [load]);

  const rows = useMemo(() => sessions.filter((session) => {
    const matchesFilter = filter === 'Toutes' || (filter === 'Actives' ? activeStatuses.includes(session.statut) : session.statut === filter);
    const text = `${session.id} ${session.poste?.nom || ''} ${session.poste?.code || ''} ${session.tarif?.nom || ''}`.toLowerCase();
    return matchesFilter && text.includes(search.toLowerCase());
  }).sort((a, b) => new Date(b.createdAt || 0).getTime() - new Date(a.createdAt || 0).getTime()), [sessions, filter, search]);

  async function doAction(session: Session, action: 'start' | 'pause' | 'resume' | 'stop') {
    if (action === 'stop' && !window.confirm(`Arrêter la session #${session.id} ?`)) return;
    setBusyId(session.id);
    try {
      await api<Session>(`/sessions/${session.id}/${action}`, { method: 'POST', token });
      notify(action === 'start' ? 'La session a démarré.' : action === 'pause' ? 'La session est en pause.' : action === 'resume' ? 'La session a repris.' : 'La session est arrêtée.');
      await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Action impossible.', 'error'); }
    finally { setBusyId(null); }
  }

  async function createAndStart(posteId: number, tarifId: number) {
    setBusyId(-1);
    try {
      const created = await api<Session>('/sessions', { method: 'POST', token, body: { poste: { id: posteId }, tarif: { id: tarifId } } });
      setCreateOpen(false);
      try {
        await api(`/sessions/${created.id}/start`, { method: 'POST', token });
        notify('La session a été créée et démarrée.');
      } catch (cause) {
        notify(`Session créée en attente. ${cause instanceof Error ? cause.message : ''}`.trim(), 'info');
      }
      await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'La session n’a pas pu être créée.', 'error'); }
    finally { setBusyId(null); }
  }

  async function addTime(minutes: number) {
    if (!addTimeSession) return;
    setBusyId(addTimeSession.id);
    try {
      await api(`/sessions/${addTimeSession.id}/add-time?minutes=${minutes}`, { method: 'POST', token });
      notify(`${minutes} minutes ajoutées à la session #${addTimeSession.id}.`);
      setAddTimeSession(null); await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible d’ajouter du temps.', 'error'); }
    finally { setBusyId(null); }
  }

  const newSessionButton = <button className="button button-primary" onClick={() => setCreateOpen(true)}><Icon name="plus" size={17} />Démarrer une session</button>;

  return (
    <div className="page-stack">
      <PageHeading eyebrow="PILOTAGE DE LA SALLE" title="Sessions" description="Démarrez, mettez en pause et suivez les sessions de vos postes." action={newSessionButton} />
      {error && <div className="error-banner"><Icon name="info" />{error}</div>}
      <div className="session-overview-strip"><div className="overview-intro"><span className="overview-icon"><Icon name="sessions" /></span><span><b>Activité de la salle</b><small>État des sessions et historique opérationnel.</small></span></div><div className="overview-stat"><b>{sessions.filter((item) => item.statut === 'EN_COURS').length}</b><span>En cours</span></div><div className="overview-stat"><b>{sessions.filter((item) => item.statut === 'EN_PAUSE').length}</b><span>En pause</span></div><div className="overview-stat"><b>{sessions.filter((item) => item.statut === 'EN_ATTENTE').length}</b><span>En attente</span></div><button className="icon-button refresh-button" onClick={() => void load()} aria-label="Actualiser"><Icon name="refresh" size={17} /></button></div>
      <section className="panel table-panel">
        <div className="table-panel-toolbar"><div className="filter-tabs" role="tablist" aria-label="Filtrer les sessions">{['Toutes', 'Actives', 'EN_ATTENTE', 'TERMINEE'].map((value) => <button key={value} role="tab" aria-selected={filter === value} className={filter === value ? 'filter-tab selected' : 'filter-tab'} onClick={() => setFilter(value)}>{value === 'EN_ATTENTE' ? 'À démarrer' : value === 'TERMINEE' ? 'Terminées' : value}</button>)}</div><div className="table-tools"><SearchInput value={search} onChange={setSearch} placeholder="Poste, tarif ou numéro" /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div></div>
        {loading ? <LoadingState label="Récupération des sessions…" /> : rows.length === 0 ? <EmptyState title={sessions.length === 0 ? 'Aucune session pour le moment' : 'Aucun résultat'} detail={sessions.length === 0 ? 'Choisissez un poste et un tarif pour lancer votre première session.' : 'Modifiez le filtre ou le terme de recherche.'} action={sessions.length === 0 ? newSessionButton : undefined} /> : <div className="table-wrap"><table><thead><tr><th>SESSION</th><th>POSTE</th><th>FORMULE</th><th>ÉTAT</th><th>TEMPS RESTANT</th><th>MONTANT</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{rows.map((session) => <SessionRow key={session.id} session={session} busy={busyId === session.id} onAction={doAction} onAddTime={setAddTimeSession} onDetails={setDetailSession} />)}</tbody></table></div>}
        <div className="table-footer"><span>{rows.length} session{rows.length === 1 ? '' : 's'} affichée{rows.length === 1 ? '' : 's'}</span><span>Connecté en tant que {user.nom}</span></div>
      </section>
      {createOpen && <CreateSessionModal postes={postes} tarifs={tarifs} sessions={sessions} onClose={() => setCreateOpen(false)} onSubmit={createAndStart} busy={busyId === -1} />}
      {addTimeSession && <AddTimeModal session={addTimeSession} onClose={() => setAddTimeSession(null)} onSubmit={addTime} busy={busyId === addTimeSession.id} />}
      {detailSession && <SessionDetailsModal session={detailSession} onClose={() => setDetailSession(null)} />}
    </div>
  );
}

function SessionRow({ session, busy, onAction, onAddTime, onDetails }: {
  session: Session; busy: boolean; onAction: (session: Session, action: 'start' | 'pause' | 'resume' | 'stop') => void;
  onAddTime: (session: Session) => void; onDetails: (session: Session) => void;
}) {
  const [now, setNow] = useState(Date.now());
  useEffect(() => { const timer = window.setInterval(() => setNow(Date.now()), 1000); return () => window.clearInterval(timer); }, []);
  const stored = Number(session.tempsRestantsSeconds || 0);
  const elapsed = session.statut === 'EN_COURS' && session.startedAt ? Math.max(0, Math.floor((now - new Date(session.startedAt).getTime()) / 1000)) : 0;
  const remaining = Math.max(0, stored - elapsed);
  const current = activeStatuses.includes(session.statut);
  return <tr><td><button className="table-main table-link" onClick={() => onDetails(session)}>#{session.id}</button><span className="table-sub">{formatDate(session.createdAt)}</span></td><td><span className="station-name"><span className={`station-mini ${current ? 'station-mini-live' : ''}`}>{session.poste?.code?.slice(0, 2) || 'P'}</span><span><b>{session.poste?.nom || session.poste?.code || `Poste ${session.poste?.id || '—'}`}</b><small>{session.poste?.code || '—'}</small></span></span></td><td><b className="table-main">{session.tarif?.nom || '—'}</b><span className="table-sub">{session.dureeInitialMinutes ?? session.tarif?.dureeMinutes ?? '—'} min · {formatMoney(session.prixApplique ?? session.tarif?.prix)}</span></td><td><StatusBadge value={session.statut} /></td><td><span className={`remaining-time ${remaining < 300 && current && session.statut === 'EN_COURS' ? 'remaining-warning' : ''}`}>{current ? formatDuration(remaining) : '—'}</span>{session.statut === 'EN_PAUSE' && <span className="table-sub">En pause</span>}</td><td className="table-amount">{formatMoney(session.prixApplique ?? session.tarif?.prix)}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Détails et historique" onClick={() => onDetails(session)}><Icon name="eye" size={16} /></button>{session.statut === 'EN_ATTENTE' && <button className="icon-button action-start" title="Démarrer" disabled={busy} onClick={() => onAction(session, 'start')}><Icon name="play" size={15} /></button>}{session.statut === 'EN_COURS' && <button className="icon-button action-pause" title="Mettre en pause" disabled={busy} onClick={() => onAction(session, 'pause')}><Icon name="pause" size={15} /></button>}{session.statut === 'EN_PAUSE' && <button className="icon-button action-start" title="Reprendre" disabled={busy} onClick={() => onAction(session, 'resume')}><Icon name="play" size={15} /></button>}{current && <><button className="icon-button action-add" title="Ajouter du temps" onClick={() => onAddTime(session)}><Icon name="plus" size={15} /></button><button className="icon-button action-stop" title="Arrêter" disabled={busy} onClick={() => onAction(session, 'stop')}><Icon name="stop" size={14} /></button></>}</div></td></tr>;
}

function CreateSessionModal({ postes, tarifs, sessions, onClose, onSubmit, busy }: {
  postes: Poste[]; tarifs: Tarif[]; sessions: Session[]; onClose: () => void; onSubmit: (posteId: number, tarifId: number) => void; busy: boolean;
}) {
  const occupied = new Set(sessions.filter((session) => activeStatuses.includes(session.statut)).map((session) => session.poste?.id));
  const available = postes.filter((poste) => poste.actif !== 0 && !occupied.has(poste.id));
  const [posteId, setPosteId] = useState<number>(available[0]?.id || 0);
  const chosen = available.find((poste) => poste.id === posteId);
  const allowedIds = new Set(chosen?.tarifs?.map((tarif) => tarif.id) || []);
  const choices = tarifs.filter((tarif) => tarif.actif !== 0 && allowedIds.has(tarif.id));
  const [tarifId, setTarifId] = useState<number>(choices[0]?.id || 0);
  useEffect(() => { if (!choices.some((tarif) => tarif.id === tarifId)) setTarifId(choices[0]?.id || 0); }, [posteId, choices, tarifId]);
  const selectedTarif = choices.find((tarif) => tarif.id === tarifId);
  function submit(event: FormEvent<HTMLFormElement>) { event.preventDefault(); if (posteId && tarifId) onSubmit(posteId, tarifId); }

  return <Modal title="Démarrer une session" description="Choisissez un poste libre et une formule disponible." onClose={onClose}>
    {available.length === 0 ? <><EmptyState title="Aucun poste libre" detail={postes.length ? 'Tous les postes sont occupés ou désactivés.' : 'Ajoutez un poste avant de créer une session.'} /><div className="modal-actions"><button className="button button-secondary" onClick={onClose}>Fermer</button></div></> : <Form onSubmit={submit} className="form-stack">
      <label className="field"><span>Poste</span><select value={posteId} required onChange={(event) => setPosteId(Number(event.target.value))}>{available.map((poste) => <option value={poste.id} key={poste.id}>{poste.nom || poste.code} · {poste.code}</option>)}</select></label>
      <label className="field"><span>Formule</span><select value={tarifId} required disabled={!choices.length} onChange={(event) => setTarifId(Number(event.target.value))}>{choices.length ? choices.map((tarif) => <option value={tarif.id} key={tarif.id}>{tarif.nom} · {tarif.dureeMinutes} min</option>) : <option value="">Aucune formule active pour ce poste</option>}</select></label>
      {selectedTarif && <div className="session-price-preview"><span className="preview-icon"><Icon name="clock" size={17} /></span><span><b>{selectedTarif.dureeMinutes} minutes</b><small>Durée de la formule</small></span><strong>{formatMoney(selectedTarif.prix)}</strong></div>}
      <div className="form-hint"><Icon name="info" size={15} />La session démarrera immédiatement. Le poste doit être libre au moment de la confirmation.</div>
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit" disabled={busy || !posteId || !tarifId}>{busy ? <span className="spinner spinner-light" /> : <Icon name="play" size={16} />} Démarrer</button></div>
    </Form>}
  </Modal>;
}

function AddTimeModal({ session, onClose, onSubmit, busy }: { session: Session; onClose: () => void; onSubmit: (minutes: number) => void; busy: boolean }) {
  const [minutes, setMinutes] = useState('15');
  return <Modal title="Ajouter du temps" description={`Session #${session.id} · ${session.poste?.nom || session.poste?.code || 'Poste'}`} onClose={onClose}>
    <Form onSubmit={(event) => { event.preventDefault(); onSubmit(Number(minutes)); }} className="form-stack">
      <label className="field"><span>Temps supplémentaire</span><div className="input-with-suffix"><input type="number" min="1" max="1440" value={minutes} onChange={(event) => setMinutes(event.target.value)} required /><span>minutes</span></div></label>
      <div className="form-hint"><Icon name="info" size={15} />Le supplément est ajouté à la durée et facturé au prorata de la formule.</div>
      <div className="quick-minutes">{[15, 30, 60].map((value) => <button type="button" className={`quick-minute ${Number(minutes) === value ? 'quick-minute-active' : ''}`} key={value} onClick={() => setMinutes(String(value))}>+{value} min</button>)}</div>
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit" disabled={busy || Number(minutes) < 1}>{busy ? <span className="spinner spinner-light" /> : <Icon name="plus" size={16} />} Ajouter</button></div>
    </Form>
  </Modal>;
}

function SessionDetailsModal({ session, onClose }: { session: Session; onClose: () => void }) {
  const { api, token } = useApp();
  const [events, setEvents] = useState<SessionEvent[]>([]);
  const [payments, setPayments] = useState<PaymentTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  useEffect(() => {
    Promise.all([
      api<SessionEvent[]>(`/sessions/${session.id}/events`, { token }),
      api<PaymentTransaction[]>(`/transactions/session/${session.id}`, { token }),
    ]).then(([eventRows, paymentRows]) => { setEvents(eventRows || []); setPayments(paymentRows || []); })
      .catch((cause) => { setError(cause instanceof Error ? cause.message : 'Impossible de charger le détail de la session.'); })
      .finally(() => setLoading(false));
  }, [api, token, session.id]);
  const paid = payments.reduce((sum, payment) => sum + Number(payment.montant || 0), 0);
  return <Modal title={`Session #${session.id}`} description={`${session.poste?.nom || session.poste?.code || 'Poste'} · ${session.tarif?.nom || 'Tarif'}`} onClose={onClose} size="wide">
    <div className="detail-summary-grid"><div><span>ÉTAT</span><StatusBadge value={session.statut} /></div><div><span>DURÉE INITIALE</span><b>{session.dureeInitialMinutes ?? session.tarif?.dureeMinutes ?? '—'} min</b></div><div><span>MONTANT</span><b>{formatMoney(session.prixApplique ?? session.tarif?.prix)}</b></div><div><span>DÉMARRÉE</span><b>{formatDate(session.startedAt)}</b></div><div><span>ENCAISSÉ</span><b>{formatMoney(paid)}</b></div></div>
    {error ? <div className="error-banner"><Icon name="info" />{error}</div> : loading ? <LoadingState /> : <div className="detail-columns"><section className="detail-section"><div className="detail-section-heading"><span className="detail-section-icon"><Icon name="clock" size={16} /></span><div><b>Historique</b><small>Événements de la session</small></div></div>{events.length === 0 ? <p className="muted-copy">Aucun événement enregistré.</p> : <div className="timeline">{events.map((event) => <div className="timeline-item" key={event.id}><span className="timeline-dot" /><div><b>{event.eventType.replaceAll('_', ' ')}</b><time>{formatDate(event.eventTime)}</time><pre>{parseDetails(event.details)}</pre></div></div>)}</div>}</section><section className="detail-section"><div className="detail-section-heading"><span className="detail-section-icon detail-icon-green"><Icon name="wallet" size={16} /></span><div><b>Paiements</b><small>{payments.length} transaction{payments.length === 1 ? '' : 's'}</small></div></div>{payments.length === 0 ? <p className="muted-copy">Aucun paiement enregistré.</p> : <div className="detail-payment-list">{payments.map((payment) => <div className="detail-payment" key={payment.id}><span><b>{payment.modePaiement}</b><small>{formatDate(payment.paidAt || payment.createdAt)}</small></span><strong>{formatMoney(payment.montant)}</strong></div>)}</div>}</section></div>}
  </Modal>;
}
