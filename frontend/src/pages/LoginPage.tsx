import { useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { ThemeControl } from '../components/ThemeControl';
import { StudioStory } from '../components/StudioStory';
import { RoomScene, demoStations } from '../components/RoomScene';
import { reconcileLayout } from '../lib/room-layout';
const heroLayout = reconcileLayout(demoStations.map(p => p.id), { ...reconcileLayout([]), columns: 3, rows: 2 });

export type LoginPayload = { email: string; password: string; nom?: string; setupToken?: string; mode: 'login' | 'bootstrap' };

export function LoginPage({
  onSubmit,
  onModeChange,
  busy,
  error,
}: {
  onSubmit: (payload: LoginPayload) => void;
  onModeChange: () => void;
  busy: boolean;
  error: string;
}) {
  const [mode, setMode] = useState<'login' | 'bootstrap'>('login');
  const [nom, setNom] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [setupToken, setSetupToken] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit({ mode, nom: mode === 'bootstrap' ? nom : undefined, setupToken: mode === 'bootstrap' ? setupToken : undefined, email: email.trim(), password });
  }

  return (
    <><main className="auth-layout" id="connexion">
      <section className="auth-story">
        <div className="brand-lockup"><span className="brand-mark"><Icon name="spark" size={21} /></span><span>GRAS</span></div>
        <div className="auth-story-copy">
          <span className="auth-kicker"><span className="live-dot" /> PLATEFORME DE GESTION</span>
          <h1>Chaque session.<br /><span>Chaque minute.</span><br />Sous contrôle.</h1>
          <p>Une vue claire de votre salle, de vos postes et de votre activité — réunis au même endroit.</p><a className="discover-link" href="#decouvrir">Découvrir l’expérience <span aria-hidden="true">↓</span></a>
        </div>
        <div className="auth-room-art" aria-hidden="true"><RoomScene postes={demoStations} layout={heroLayout} decorative /></div>
        <div className="auth-story-footer"><span>Gestion intelligente</span><span className="footer-line" /><span>Conçue pour le rythme du jeu</span></div>
      </section>
      <section className="auth-form-side"><div className="auth-theme"><ThemeControl /></div>
        <div className="auth-mobile-brand"><span className="brand-mark"><Icon name="spark" size={20} /></span><span>GRAS</span></div>
        <div className="auth-form-wrap">
          <div className="auth-form-heading">
            <div className="eyebrow">ESPACE DE TRAVAIL</div>
            <h2>{mode === 'login' ? 'Ravi de vous revoir' : 'Créer le compte administrateur'}</h2>
            <p>{mode === 'login' ? 'Connectez-vous pour accéder à votre espace GRAS.' : 'Cette étape est réservée à la toute première installation.'}</p>
          </div>
          <form className="auth-form" onSubmit={submit}>
            {mode === 'bootstrap' && <label className="field"><span>Nom complet</span><input value={nom} onChange={(event) => setNom(event.target.value)} placeholder="Ex. Amin Diallo" autoComplete="name" required minLength={2} /></label>}
            <label className="field"><span>Adresse e-mail</span><div className="input-with-icon"><span className="input-symbol">@</span><input type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="nom@entreprise.com" autoComplete="username" required /></div></label>
            <label className="field"><span>Mot de passe</span><div className="input-with-icon"><span className="input-symbol lock-symbol">•</span><input type={showPassword ? 'text' : 'password'} value={password} onChange={(event) => setPassword(event.target.value)} placeholder={mode === 'bootstrap' ? '8 caractères minimum' : 'Votre mot de passe'} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} required minLength={mode === 'bootstrap' ? 8 : 1} /><button className="password-toggle" type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}><Icon name="eye" size={16} /></button></div></label>
            {mode === 'bootstrap' && <label className="field"><span>Code d’installation</span><input type="password" value={setupToken} onChange={(event) => setSetupToken(event.target.value)} placeholder="Code défini sur le serveur" autoComplete="off" maxLength={512} /></label>}
            {error && <div className="inline-error" role="alert"><span>!</span>{error}</div>}
            <button className="button button-primary auth-submit" type="submit" disabled={busy}>{busy ? <><span className="spinner spinner-light" /> {mode === 'login' ? 'Connexion…' : 'Création…'}</> : <>{mode === 'login' ? 'Se connecter' : 'Créer le premier administrateur'}<Icon name="chevron" size={17} /></>}</button>
          </form>
          <div className="auth-switch">{mode === 'login' ? 'Première configuration ?' : 'Vous avez déjà un compte ?'} <button type="button" onClick={() => { setMode(mode === 'login' ? 'bootstrap' : 'login'); onModeChange(); }} className="text-button">{mode === 'login' ? 'Créer l’administrateur' : 'Se connecter'}</button></div>
          <div className="auth-help"><Icon name="info" size={15} /><span>Votre compte est protégé. Les données restent dans votre environnement GRAS.</span></div>
        </div>
        <div className="auth-bottom"><span>© {new Date().getFullYear()} GRAS</span><span>Conçu pour votre équipe</span></div>
      </section>
    </main><StudioStory /></>
  );
}
