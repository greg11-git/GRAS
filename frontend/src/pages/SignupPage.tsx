import { useEffect, useRef, useState, type FormEvent } from 'react';
import { apiRequest, waitForApiReady } from '../lib/api';

type Started = { email: string; token: string };

export function SignupPage({ onCreated, onCancel }: {
  onCreated: (email: string, password: string) => Promise<void>;
  onCancel: () => void;
}) {
  const [email, setEmail] = useState('');
  const [token, setToken] = useState('');
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [roomName, setRoomName] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [progress, setProgress] = useState('');
  const currentRequest = useRef<AbortController | null>(null);

  useEffect(() => () => currentRequest.current?.abort(), []);

  async function sendCode(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    const controller = new AbortController();
    currentRequest.current = controller;
    try {
      setProgress('Connexion au serveur GRAS… La première ouverture peut prendre 2 à 3 minutes.');
      await waitForApiReady(controller.signal);
      setProgress('Envoi du code…');
      const started = await apiRequest<Started>('/auth/registrations', {
        method: 'POST', body: { email: email.trim() }, signal: controller.signal,
      });
      setEmail(started.email);
      setToken(started.token);
    } catch (cause) {
      if (!controller.signal.aborted) setError(cause instanceof Error ? cause.message : 'Impossible d’envoyer le code.');
    } finally { currentRequest.current = null; setProgress(''); setBusy(false); }
  }

  async function createRoom(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      await apiRequest('/auth/registrations/complete', {
        method: 'POST', body: { token, code, name: name.trim(), password, roomName: roomName.trim() },
      });
      await onCreated(email, password);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Impossible de créer votre salle.');
    } finally { setBusy(false); }
  }

  return <main className="invitation-page"><section className="panel invitation-card">
    <span className="eyebrow">GRAS · NOUVELLE SALLE</span>
    <h1>Créez votre espace</h1>
    {!token ? <>
      <p>Saisissez votre adresse e-mail. Nous vous enverrons un code de vérification à quatre chiffres.</p>
      <form className="form-stack" onSubmit={event => void sendCode(event)}>
        <label className="field"><span>Adresse e-mail</span><input type="email" value={email} onChange={event => setEmail(event.target.value)} required maxLength={150} autoComplete="email" /></label>
        {error && <p role="alert" className="form-error">{error}</p>}
        {progress && <p role="status">{progress}</p>}
        <button className="button button-primary" type="submit" disabled={busy}>{busy ? 'Envoi…' : 'Recevoir mon code'}</button>
      </form>
    </> : <>
      <p>Si cette adresse est nouvelle, un code valable 10 minutes a été envoyé à <strong>{email}</strong>. Si vous avez déjà un compte, revenez à la connexion.</p>
      <form className="form-stack" onSubmit={event => void createRoom(event)}>
        <label className="field"><span>Code reçu par e-mail</span><input value={code} onChange={event => setCode(event.target.value.replace(/\D/g, '').slice(0, 4))} required inputMode="numeric" pattern="[0-9]{4}" maxLength={4} autoComplete="one-time-code" /></label>
        <label className="field"><span>Votre nom complet</span><input value={name} onChange={event => setName(event.target.value)} required maxLength={100} autoComplete="name" /></label>
        <label className="field"><span>Nom de votre salle</span><input value={roomName} onChange={event => setRoomName(event.target.value)} required maxLength={120} /></label>
        <label className="field"><span>Mot de passe (12 caractères minimum)</span><input type="password" value={password} onChange={event => setPassword(event.target.value)} required minLength={12} maxLength={200} autoComplete="new-password" /></label>
        {error && <p role="alert" className="form-error">{error}</p>}
        <button className="button button-primary" type="submit" disabled={busy}>{busy ? 'Création…' : 'Créer ma salle et accéder à GRAS'}</button>
      </form>
      <button type="button" className="text-button" onClick={() => { setToken(''); setCode(''); setError(''); }}>Recommencer avec une autre adresse</button>
    </>}
    <button type="button" className="text-button" onClick={() => { currentRequest.current?.abort(); onCancel(); }}>Retour à la connexion</button>
  </section></main>;
}
