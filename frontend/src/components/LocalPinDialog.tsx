import { useState, type FormEvent } from 'react';
import { Icon } from './Icon';

export type PinMode = 'unlock' | 'setup' | 'disable';

export function LocalPinDialog({ mode, busy, error, onSubmit, onCancel, onLogout }: {
  mode: PinMode;
  busy: boolean;
  error: string;
  onSubmit: (pin: string) => Promise<void>;
  onCancel?: () => void;
  onLogout?: () => void;
}) {
  const [pin, setPin] = useState('');
  const [confirm, setConfirm] = useState('');
  const [localError, setLocalError] = useState('');
  const setup = mode === 'setup';
  const title = mode === 'unlock' ? 'Déverrouiller GRAS' : setup ? 'Activer le verrouillage' : 'Retirer le verrouillage';

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!/^\d{6}$/.test(pin)) { setLocalError('Saisissez exactement 6 chiffres.'); return; }
    if (setup && pin !== confirm) { setLocalError('Les deux codes sont différents.'); return; }
    setLocalError('');
    void onSubmit(pin).then(() => { setPin(''); setConfirm(''); });
  }

  return <main className="boot-screen local-pin-screen">
    <span className="boot-mark"><Icon name="spark" /></span>
    <form className="local-pin-card" onSubmit={submit}>
      <h1>{title}</h1>
      <p>{mode === 'unlock' ? 'Cette session est toujours ouverte sur cet appareil. Saisissez votre code local pour revenir à votre espace.' :
        setup ? 'Choisissez un code de 6 chiffres pour verrouiller l’interface sur cet appareil déjà connecté.' :
          'Saisissez votre code local actuel pour retirer le verrouillage de cet appareil.'}</p>
      <label className="field"><span>Code à 6 chiffres</span><input autoFocus inputMode="numeric" type="password" autoComplete="off" pattern="[0-9]{6}" maxLength={6} value={pin} onChange={event => setPin(event.target.value.replace(/\D/g, '').slice(0, 6))} required /></label>
      {setup && <label className="field"><span>Confirmer le code</span><input inputMode="numeric" type="password" autoComplete="off" pattern="[0-9]{6}" maxLength={6} value={confirm} onChange={event => setConfirm(event.target.value.replace(/\D/g, '').slice(0, 6))} required /></label>}
      {(error || localError) && <p className="local-pin-error" role="alert">{localError || error}</p>}
      <button className="button button-primary" type="submit" disabled={busy}>{busy ? 'Vérification…' : mode === 'unlock' ? 'Déverrouiller' : setup ? 'Activer le code' : 'Retirer le code'}</button>
      {onCancel && <button className="text-button" type="button" onClick={onCancel}>Annuler</button>}
      {onLogout && <button className="text-button" type="button" onClick={onLogout}>Se déconnecter et utiliser le mot de passe</button>}
      <small>Ce code protège seulement l’affichage local. Une session expirée exige le mot de passe.</small>
    </form>
  </main>;
}
