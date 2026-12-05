import { useEffect, useState } from 'react';
import { EmptyState, LoadingState, PageHeading } from '../components/Ui';
import { useApp } from '../context/AppContext';

type Payment = { id: number; periodStart: string; amount: number; currency: string;
  paymentMethod: string; reference: string; recordedAt: string };
type RoomSubscription = { trialEndsAt: string | null; payments: Payment[] };

export function SubscriptionPage() {
  const { api, room } = useApp();
  const [payments, setPayments] = useState<Payment[]>([]);
  const [trialEndsAt, setTrialEndsAt] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    api<RoomSubscription>('/rooms/subscription-payments')
      .then(result => { if (active) { setPayments(result.payments); setTrialEndsAt(result.trialEndsAt); } })
      .catch(cause => { if (active) setError(cause instanceof Error ? cause.message : 'Chargement impossible.'); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [api]);
  return <div className="page-stack">
    <PageHeading eyebrow="MON ABONNEMENT" title={`Abonnement de ${room.name}`}
      description="Tarif de lancement : 5 000 FCFA par mois pour 10 postes, puis 500 FCFA par poste supplémentaire. Les règlements sont vérifiés et saisis manuellement par GRAS." />
    {trialEndsAt && <section className="panel platform-finance"><div><h2>Essai de 14 jours</h2><p>Fin prévue : {new Date(trialEndsAt).toLocaleDateString('fr-CM')}. L’administration GRAS te contactera pour la suite de l’abonnement.</p></div></section>}
    <section className="panel table-panel"><div className="table-panel-heading"><div className="panel-heading"><div><h2>Règlements enregistrés</h2><p>Ce journal ne constitue pas une preuve bancaire ; contactez l’administration GRAS pour toute correction.</p></div></div></div>
      {error && <p role="alert" className="form-error">{error}</p>}
      {loading ? <LoadingState /> : payments.length === 0 ? <EmptyState title="Aucun règlement enregistré" detail="Les paiements vérifiés par GRAS apparaîtront ici." /> :
        <div className="table-wrap"><table><thead><tr><th>MOIS</th><th>MONTANT</th><th>MODE</th><th>RÉFÉRENCE</th><th>ENREGISTRÉ LE</th></tr></thead><tbody>{payments.map(payment => <tr key={payment.id}><td>{payment.periodStart.slice(0, 7)}</td><td>{new Intl.NumberFormat('fr-CM').format(payment.amount)} FCFA</td><td>{payment.paymentMethod}</td><td>{payment.reference}</td><td>{new Date(payment.recordedAt).toLocaleDateString('fr-CM')}</td></tr>)}</tbody></table></div>}
    </section>
  </div>;
}
