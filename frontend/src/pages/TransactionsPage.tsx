import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, formatMoney } from '../lib/format';
import type { PaymentTransaction, Session } from '../types';

export function TransactionsPage() {
  const { api, token, notify, user } = useApp();
  const admin = user.role?.toUpperCase().replace('ROLE_', '') === 'ADMIN';
  const [transactions, setTransactions] = useState<PaymentTransaction[]>([]);
  const [sessions, setSessions] = useState<Session[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const load = useCallback(async () => {
    setLoading(true);
    try { const [paymentRows, sessionRows] = await Promise.all([api<PaymentTransaction[]>('/transactions', { token }), api<Session[]>('/sessions', { token })]); setTransactions(paymentRows || []); setSessions(sessionRows || []); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les transactions.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);

  const totals = useMemo(() => {
    const received = transactions.filter((row) => row.statut === 'PAYEE').reduce((sum, row) => sum + Number(row.montant || 0), 0);
    const paidBySession = new Map<number, number>();
    for (const row of transactions) {
      const sessionId = row.session?.id;
      if (sessionId && row.statut === 'PAYEE') paidBySession.set(sessionId, (paidBySession.get(sessionId) || 0) + Number(row.montant || 0));
    }
    const due = sessions.reduce((sum, session) => {
      const target = Number(session.prixApplique ?? session.tarif?.prix ?? 0);
      return sum + Math.max(0, target - (paidBySession.get(session.id) || 0));
    }, 0);
    return { received, due, paidBySession };
  }, [transactions, sessions]);
  const filtered = [...transactions].sort((a, b) => new Date(b.paidAt || b.createdAt || 0).getTime() - new Date(a.paidAt || a.createdAt || 0).getTime())
    .filter((transaction) => `${transaction.id} ${transaction.session?.id || ''} ${transaction.modePaiement} ${transaction.session?.poste?.nom || ''}`.toLowerCase().includes(search.toLowerCase()));

  async function createPayment(data: { sessionId: number; montant: number; modePaiement: string }) {
    try { await api('/transactions', { method: 'POST', token, body: data }); notify('Le paiement a été enregistré.'); setCreateOpen(false); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Le paiement n’a pas pu être enregistré.', 'error'); }
  }

  return <div className="page-stack">
    <PageHeading eyebrow="SUIVI DES ENCAISSEMENTS" title="Transactions" description="Journal de caisse saisi manuellement par un administrateur. Les paiements électroniques ne sont pas vérifiés auprès d'un prestataire." action={admin ? <button className="button button-primary" onClick={() => setCreateOpen(true)}><Icon name="plus" size={17} />Enregistrer un paiement</button> : undefined} />
    <div className="finance-summary"><div className="finance-summary-main"><span className="finance-summary-icon"><Icon name="wallet" size={19} /></span><div><small>TOTAL ENCAISSÉ</small><b>{formatMoney(totals.received)}</b><span>{transactions.length} transaction{transactions.length === 1 ? '' : 's'} enregistrée{transactions.length === 1 ? '' : 's'}</span></div><div className="finance-summary-orb" /></div><div className="finance-summary-side"><span className="finance-summary-side-icon"><Icon name="clock" size={17} /></span><div><small>SOLDE À ENCAISSER</small><b>{formatMoney(totals.due)}</b><span>Montant restant sur les sessions</span></div></div></div>
    <div className="finance-metric-row"><div className="finance-mini-card"><span className="finance-mini-icon finance-mini-lilac"><Icon name="transactions" size={16} /></span><span><b>{transactions.filter((item) => item.statut === 'PAYEE').length}</b><small>Paiements déclarés</small></span></div><div className="finance-mini-card"><span className="finance-mini-icon finance-mini-green"><Icon name="sessions" size={16} /></span><span><b>{sessions.length}</b><small>Sessions facturables</small></span></div><div className="finance-mini-card"><span className="finance-mini-icon finance-mini-amber"><Icon name="wallet" size={16} /></span><span><b>{sessions.filter((session) => (session.prixApplique ?? session.tarif?.prix ?? 0) > (totals.paidBySession.get(session.id) || 0)).length}</b><small>Soldes ouverts</small></span></div><div className="finance-metric-tip"><Icon name="info" size={16} /><span>Les paiements sont plafonnés au montant dû de chaque session.</span></div></div>
    <section className="panel table-panel"><div className="panel-heading table-panel-heading"><div><div className="eyebrow">JOURNAL DE CAISSE</div><h2>Tous les paiements <span className="heading-count">{transactions.length}</span></h2></div><div className="table-tools"><SearchInput value={search} onChange={setSearch} placeholder="Session, poste ou mode" /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div></div>
      {loading ? <LoadingState /> : filtered.length === 0 ? <EmptyState title={transactions.length ? 'Aucun paiement trouvé' : 'Aucun paiement enregistré'} detail={transactions.length ? 'Essayez une autre recherche.' : 'Les encaissements apparaîtront ici après leur saisie par un administrateur.'} action={!transactions.length && admin ? <button className="button button-soft" onClick={() => setCreateOpen(true)}><Icon name="plus" size={15} />Enregistrer un paiement</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>RÉFÉRENCE</th><th>SESSION / POSTE</th><th>MODE</th><th>ENCAISSÉ LE</th><th>OPÉRATEUR</th><th>STATUT</th><th className="align-right">MONTANT</th></tr></thead><tbody>{filtered.map((transaction) => <tr key={transaction.id}><td><span className="table-main">TRX-{String(transaction.id).padStart(5, '0')}</span><span className="table-sub">#{transaction.id}</span></td><td><span className="table-main">Session #{transaction.session?.id ?? '—'}</span><span className="table-sub">{transaction.session?.poste?.nom || transaction.session?.poste?.code || 'Poste inconnu'}</span></td><td><span className="payment-method"><span className="payment-method-icon"><Icon name="wallet" size={14} /></span>{transaction.modePaiement}</span></td><td>{formatDate(transaction.paidAt || transaction.createdAt)}</td><td>{transaction.createdBy?.nom || transaction.createdBy?.email || '—'}</td><td><StatusBadge value={transaction.statut} /></td><td className="align-right table-amount">{formatMoney(transaction.montant)}</td></tr>)}</tbody></table></div>}
      <div className="table-footer"><span>{filtered.length} transaction{filtered.length === 1 ? '' : 's'}</span><span>Le total est calculé à partir des paiements déclarés.</span></div>
    </section>
    {admin && createOpen && <PaymentModal sessions={sessions} paidBySession={totals.paidBySession} onClose={() => setCreateOpen(false)} onSubmit={createPayment} />}
  </div>;
}

function PaymentModal({ sessions, paidBySession, onClose, onSubmit }: {
  sessions: Session[]; paidBySession: Map<number, number>; onClose: () => void; onSubmit: (data: { sessionId: number; montant: number; modePaiement: string }) => void;
}) {
  const payables = sessions.map((session) => ({ session, due: Math.max(0, Number(session.prixApplique ?? session.tarif?.prix ?? 0) - (paidBySession.get(session.id) || 0)) })).filter((row) => row.due > 0);
  const [sessionId, setSessionId] = useState(payables[0]?.session.id || 0);
  const selected = payables.find((row) => row.session.id === sessionId);
  const [montant, setMontant] = useState(selected ? String(selected.due) : '');
  const [modePaiement, setModePaiement] = useState('ESPECES');
  const [error, setError] = useState('');
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const amount = Number(montant);
    if (!selected) return;
    if (amount <= 0 || amount > selected.due) { setError(`Le montant doit être compris entre 0 et ${formatMoney(selected.due)}.`); return; }
    onSubmit({ sessionId, montant: amount, modePaiement });
  }
  return <Modal title="Déclarer un paiement reçu" description="Saisie manuelle : vérifiez vous-même la réception avant de confirmer. GRAS ne contacte aucun prestataire de paiement." onClose={onClose}>
    {payables.length === 0 ? <><EmptyState title="Aucun solde à régler" detail="Toutes les sessions sont soldées ou aucune session n’a encore été créée." /><div className="modal-actions"><button className="button button-secondary" onClick={onClose}>Fermer</button></div></> : <Form onSubmit={submit} className="form-stack">
      <label className="field"><span>Session</span><select value={sessionId} onChange={(event) => { const id = Number(event.target.value); setSessionId(id); const next = payables.find((row) => row.session.id === id); setMontant(next ? String(next.due) : ''); setError(''); }}>{payables.map(({ session, due }) => <option value={session.id} key={session.id}>Session #{session.id} · {session.poste?.nom || session.poste?.code || 'Poste'} · solde {formatMoney(due)}</option>)}</select></label>
      {selected && <div className="due-preview"><span><small>MONTANT RESTANT</small><b>{formatMoney(selected.due)}</b></span><span><small>PRIX DE LA SESSION</small><b>{formatMoney(selected.session.prixApplique ?? selected.session.tarif?.prix)}</b></span></div>}
      <label className="field"><span>Montant encaissé</span><div className="input-with-suffix"><input type="number" min="0.01" max={selected?.due} step="0.01" value={montant} onChange={(event) => { setMontant(event.target.value); setError(''); }} required /><span>{import.meta.env.VITE_CURRENCY || 'XOF'}</span></div></label>
      <label className="field"><span>Mode de paiement</span><select value={modePaiement} onChange={(event) => setModePaiement(event.target.value)}><option value="ESPECES">Espèces</option><option value="MOBILE_MONEY">Mobile Money</option><option value="CARTE">Carte bancaire</option><option value="VIREMENT">Virement</option><option value="AUTRE">Autre</option></select></label>
      {error && <div className="inline-error"><span>!</span>{error}</div>}
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="check" size={16} />Confirmer le paiement</button></div>
    </Form>}
  </Modal>;
}
