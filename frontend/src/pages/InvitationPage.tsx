import { useState, type FormEvent } from 'react';
import { apiRequest } from '../lib/api';

export function InvitationPage({ token, onAccepted, onCancel }: {
  token: string;
  onAccepted: (email: string, password: string) => Promise<void>;
  onCancel: () => void;
}) {
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      const accepted = await apiRequest<{ email: string; roomId: number }>('/auth/invitations/accept', {
        method: 'POST', body: { token, code, name, password },
      });
      await onAccepted(accepted.email, password);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Invitation impossible à valider.');
    } finally { setBusy(false); }
  }

  return <main className="invitation-page"><section className="panel invitation-card">
    <span className="eyebrow">GRAS · NOUVEL ACCÈS</span>
    <h1>Rejoindre votre salle</h1>
    <p>Saisissez le code à quatre chiffres transmis avec votre invitation. Créez un mot de passe d’au moins 12 caractères, ou saisissez votre mot de passe actuel si vous avez déjà un compte GRAS.</p>
    <form className="form-stack" onSubmit={event => void submit(event)}>
      <label className="field"><span>Nom complet</span><input value={name} onChange={event => setName(event.target.value)} required maxLength={100} autoComplete="name" /></label>
      <label className="field"><span>Code reçu</span><input value={code} onChange={event => setCode(event.target.value.replace(/\D/g, '').slice(0, 4))} required inputMode="numeric" pattern="[0-9]{4}" maxLength={4} autoComplete="one-time-code" /></label>
      <label className="field"><span>Mot de passe</span><input type="password" value={password} onChange={event => setPassword(event.target.value)} required autoComplete="new-password" /></label>
      {error && <p role="alert" className="form-error">{error}</p>}
      <button className="button button-primary" type="submit" disabled={busy}>{busy ? 'Validation…' : 'Accéder à GRAS'}</button>
    </form>
    <button type="button" className="text-button" onClick={onCancel}>Retour à la connexion</button>
  </section></main>;
}
