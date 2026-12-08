import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Icon } from './components/Icon';
import { AppContext, type Notice } from './context/AppContext';
import { ApiError, apiRequest, type ApiOptions } from './lib/api';
import type { AppPage, AuthResponse, RoomAccess, UserProfile } from './types';
import { LoginPage, type LoginPayload } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { SessionsPage } from './pages/SessionsPage';
import { PostesPage } from './pages/PostesPage';
import { TarifsPage } from './pages/TarifsPage';
import { DevicesPage } from './pages/DevicesPage';
import { TransactionsPage } from './pages/TransactionsPage';
import { UsersPage } from './pages/UsersPage';
import { CommandsPage } from './pages/CommandsPage';
import { initials } from './lib/format';
import { ThemeControl } from './components/ThemeControl';
import { RoomPage } from './pages/RoomPage';
import { PlatformPage } from './pages/PlatformPage';
import { SubscriptionPage } from './pages/SubscriptionPage';
import { InvitationPage } from './pages/InvitationPage';
import { SignupPage } from './pages/SignupPage';
import { LocalPinDialog, type PinMode } from './components/LocalPinDialog';
import { hasLocalPin, removeLocalPin, setLocalPin, verifyLocalPin } from './lib/localPin';
import './tailwind.css';
import './styles.css';
import './theme.css';
import './room.css';
import './story.css';

const pageLabels: Record<AppPage, string> = {
  platform: 'Plateforme',
  room: 'Ma salle · 3D', dashboard: 'Vue d’ensemble', sessions: 'Sessions', postes: 'Postes', tarifs: 'Tarifs',
  devices: 'Appareils', transactions: 'Transactions', subscription: 'Abonnement', users: 'Équipe & accès', commands: 'Commandes',
};

function pageFromHash(): AppPage {
  const value = window.location.hash.replace('#', '') as AppPage;
  return value in pageLabels ? value : 'dashboard';
}

export default function App() {
  const [token, setToken] = useState(() => sessionStorage.getItem('gras.accessToken'));
  const [user, setUser] = useState<UserProfile | null>(null);
  const [rooms, setRooms] = useState<RoomAccess[]>([]);
  const [platformAdmin, setPlatformAdmin] = useState(false);
  const [selectedRoomId, setSelectedRoomId] = useState<number | null>(null);
  const [page, setPage] = useState<AppPage>(pageFromHash);
  const [signupVisible, setSignupVisible] = useState(window.location.hash === '#inscription');
  const [checking, setChecking] = useState(Boolean(token));
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState('');
  const [notice, setNotice] = useState<Notice | null>(null);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [pinState, setPinState] = useState<'checking' | 'unlocked' | 'locked'>('checking');
  const [pinEnabled, setPinEnabled] = useState(false);
  const [pinMode, setPinMode] = useState<PinMode | null>(null);
  const [pinBusy, setPinBusy] = useState(false);
  const [pinError, setPinError] = useState('');
  const justAuthenticated = useRef(false);
  const room = rooms.find(item => item.id === selectedRoomId && item.status === 'ACTIVE') ?? null;
  const invitationToken = window.location.hash.startsWith('#invitation=')
    ? window.location.hash.slice('#invitation='.length) : null;
  const can = (permission: string) => room?.role === 'OWNER' || room?.permissions.includes(permission) === true;
  const canSeeRoomSettings = can('READ_POSTES') || can('READ_TARIFS') || can('MANAGE_DEVICES');
  const canManageUsers = room?.role === 'OWNER';
  const canReadPayments = can('READ_PAYMENTS');

  useEffect(() => {
    if (!token || user) return;
    let alive = true;
    Promise.all([
      apiRequest<UserProfile>('/auth/me', { token }),
      apiRequest<RoomAccess[]>('/auth/rooms', { token }),
      apiRequest<{ platformAdmin: boolean }>('/auth/platform-access', { token }),
    ])
      .then(([profile, availableRooms, platformAccess]) => {
        if (!alive) return;
        setUser(profile);
        setRooms(availableRooms);
        setPlatformAdmin(platformAccess.platformAdmin);
        const savedId = Number(sessionStorage.getItem('gras.roomId'));
        const selected = availableRooms.find(item => item.id === savedId && item.status === 'ACTIVE')
          ?? availableRooms.find(item => item.status === 'ACTIVE');
        setSelectedRoomId(selected?.id ?? null);
      })
      .catch(() => {
        if (alive) {
          sessionStorage.removeItem('gras.accessToken');
          sessionStorage.removeItem('gras.roomId');
          setToken(null);
          setUser(null);
          setRooms([]);
          setPlatformAdmin(false);
          setSelectedRoomId(null);
        }
      })
      .finally(() => { if (alive) setChecking(false); });
    return () => { alive = false; };
  }, [token, user]);

  useEffect(() => {
    if (!token || !user) return;
    const enabled = hasLocalPin(user.id);
    setPinEnabled(enabled);
    setPinState(enabled && !justAuthenticated.current ? 'locked' : 'unlocked');
    justAuthenticated.current = false;
  }, [token, user]);

  useEffect(() => {
    if (!pinEnabled || pinState !== 'unlocked') return;
    let timer: number;
    const reset = () => {
      window.clearTimeout(timer);
      timer = window.setTimeout(() => { setPinMode(null); setPinState('locked'); }, 15 * 60 * 1000);
    };
    const events = ['pointerdown', 'keydown', 'touchstart'] as const;
    events.forEach(event => window.addEventListener(event, reset));
    reset();
    return () => { window.clearTimeout(timer); events.forEach(event => window.removeEventListener(event, reset)); };
  }, [pinEnabled, pinState]);

  useEffect(() => {
    const onHashChange = () => { setPage(pageFromHash()); setSignupVisible(window.location.hash === '#inscription'); };
    window.addEventListener('hashchange', onHashChange);
    return () => window.removeEventListener('hashchange', onHashChange);
  }, []);

  useEffect(() => {
    const allowed = page === 'room' ? can('READ_POSTES') : page === 'postes' ? can('READ_POSTES')
      : page === 'tarifs' ? can('READ_TARIFS') : page === 'devices' || page === 'commands' ? can('MANAGE_DEVICES')
      : page === 'users' || page === 'subscription' ? canManageUsers : page === 'transactions' ? canReadPayments : true;
    if (user && ((page === 'platform' && !platformAdmin) || (room && !allowed))) {
      setPage('dashboard');
      window.location.hash = 'dashboard';
    }
  }, [room, page, user, canManageUsers, canReadPayments, platformAdmin]);

  useEffect(() => {
    if (notice) {
      const timer = window.setTimeout(() => setNotice(null), 4200);
      return () => window.clearTimeout(timer);
    }
  }, [notice]);

  const navigate = useCallback((next: AppPage) => {
    setPage(next);
    window.location.hash = next;
    setMobileNavOpen(false);
    window.scrollTo({ top: 0, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth' });
  }, []);

  const selectRoom = useCallback((roomId: number) => {
    if (!rooms.some(item => item.id === roomId && item.status === 'ACTIVE')) return;
    sessionStorage.setItem('gras.roomId', String(roomId));
    setSelectedRoomId(roomId);
    setPage('dashboard');
    window.location.hash = 'dashboard';
    setMobileNavOpen(false);
  }, [rooms]);

  async function authenticate(payload: LoginPayload) {
    setAuthBusy(true);
    setAuthError('');
    try {
      const auth = await apiRequest<AuthResponse>('/auth/login', {
        method: 'POST',
        body: { email: payload.email, password: payload.password },
      });
      const newToken = auth.accessToken || auth.token;
      if (!newToken) throw new Error('Le serveur n’a pas renvoyé de jeton d’accès.');
      const [profile, availableRooms, platformAccess] = await Promise.all([
        apiRequest<UserProfile>('/auth/me', { token: newToken }),
        apiRequest<RoomAccess[]>('/auth/rooms', { token: newToken }),
        apiRequest<{ platformAdmin: boolean }>('/auth/platform-access', { token: newToken }),
      ]);
      sessionStorage.setItem('gras.accessToken', newToken);
      justAuthenticated.current = true;
      setToken(newToken);
      setUser(profile);
      setRooms(availableRooms);
      setPlatformAdmin(platformAccess.platformAdmin);
      const initialRoomId = availableRooms.find(item => item.status === 'ACTIVE')?.id ?? null;
      setSelectedRoomId(initialRoomId);
      if (initialRoomId != null) sessionStorage.setItem('gras.roomId', String(initialRoomId));
      const landingPage = platformAccess.platformAdmin && initialRoomId == null ? 'platform' : 'dashboard';
      setPage(landingPage);
      window.location.hash = landingPage;
      return true;
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : 'La connexion a échoué.');
      return false;
    } finally {
      setAuthBusy(false);
    }
  }

  const logout = useCallback(() => {
    sessionStorage.removeItem('gras.accessToken');
    sessionStorage.removeItem('gras.roomId');
    sessionStorage.removeItem('gras.pinFailures');
    setToken(null);
    setUser(null);
    setRooms([]);
    setPlatformAdmin(false);
    setSelectedRoomId(null);
    setAuthError('');
    setPinState('checking');
    setPinMode(null);
    setPinError('');
    window.location.hash = '';
  }, []);

  async function handlePin(pin: string) {
    if (!user) return;
    setPinBusy(true);
    setPinError('');
    try {
      if (pinMode === 'setup') {
        await setLocalPin(user.id, pin);
        setPinEnabled(true);
        setPinMode(null);
        setNotice({ message: 'Le verrouillage local est activé.', kind: 'success' });
        return;
      }
      const valid = await verifyLocalPin(user.id, pin);
      if (!valid) {
        const attempts = Number(sessionStorage.getItem('gras.pinFailures') || '0') + 1;
        sessionStorage.setItem('gras.pinFailures', String(attempts));
        if (attempts >= 5) {
          logout();
          setAuthError('Trop d’essais. Connectez-vous avec votre mot de passe.');
        } else setPinError(`Code incorrect. ${5 - attempts} essai${attempts === 4 ? '' : 's'} restant${attempts === 4 ? '' : 's'}.`);
        return;
      }
      sessionStorage.removeItem('gras.pinFailures');
      if (pinMode === 'disable') {
        removeLocalPin(user.id);
        setPinEnabled(false);
        setPinMode(null);
        setNotice({ message: 'Le verrouillage local est retiré.', kind: 'success' });
      } else {
        await apiRequest('/auth/me', { token });
        setPinState('unlocked');
      }
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        logout();
        setAuthError('Votre session a expiré. Connectez-vous avec votre mot de passe.');
      } else setPinError(cause instanceof Error ? cause.message : 'Vérification impossible.');
    } finally { setPinBusy(false); }
  }

  const api = useCallback(async <T,>(path: string, options: ApiOptions = {}) => {
    try {
      return await apiRequest<T>(path, { ...options, token, roomId: selectedRoomId });
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        logout();
        setAuthError('Votre session a expiré. Connectez-vous à nouveau.');
      }
      throw error;
    }
  }, [logout, token, selectedRoomId]);

  const context = useMemo(() => token && user && room ? {
    token,
    user,
    room,
    api,
    notify: (message: string, kind: Notice['kind'] = 'success') => setNotice({ message, kind }),
    navigate,
    logout,
  } : null, [token, user, room, api, navigate, logout]);

  if (invitationToken) return <InvitationPage token={invitationToken}
    onAccepted={async (email, password) => {
      if (!await authenticate({ mode: 'login', email, password })) {
        throw new Error('Compte créé, mais la connexion a échoué. Revenez à la page de connexion.');
      }
    }}
    onCancel={() => { window.location.hash = ''; setPage('dashboard'); }} />;
  if (signupVisible && !token) return <SignupPage
    onCreated={async (email, password) => {
      if (!await authenticate({ mode: 'login', email, password })) {
        throw new Error('Compte créé, mais la connexion a échoué. Revenez à la page de connexion.');
      }
      window.location.hash = '';
      setSignupVisible(false);
    }}
    onCancel={() => { window.location.hash = ''; setSignupVisible(false); }} />;
  if (checking) return <div className="boot-screen"><span className="boot-mark"><Icon name="spark" /></span><span className="spinner" /><p>Préparation de votre espace…</p></div>;
  if (!token || !user) return <LoginPage onSubmit={authenticate} busy={authBusy} error={authError}
    onSignup={() => { window.location.hash = 'inscription'; setSignupVisible(true); }} />;
  if (pinState === 'checking') return <div className="boot-screen"><span className="spinner" /><p>Ouverture de votre espace…</p></div>;
  if (pinState === 'locked') return <LocalPinDialog mode="unlock" busy={pinBusy} error={pinError} onSubmit={handlePin} onLogout={logout} />;
  if (platformAdmin && (page === 'platform' || !room)) return <PlatformPage token={token} onRoomSpace={room ? () => navigate('dashboard') : undefined} onLogout={logout} />;
  if (!room) return <main className="boot-screen"><span className="boot-mark"><Icon name="spark" /></span><p>Aucune salle active n’est associée à ce compte.</p><button className="button button-primary" onClick={logout}>Se déconnecter</button></main>;
  if (!context) return null;

  let content;
  switch (page) {
    case 'room': content = <RoomPage />; break;
    case 'sessions': content = <SessionsPage />; break;
    case 'postes': content = <PostesPage />; break;
    case 'tarifs': content = <TarifsPage />; break;
    case 'devices': content = <DevicesPage />; break;
    case 'transactions': content = <TransactionsPage />; break;
    case 'subscription': content = <SubscriptionPage />; break;
    case 'users': content = <UsersPage />; break;
    case 'commands': content = <CommandsPage />; break;
    default: content = <DashboardPage />;
  }

  return (
    <AppContext.Provider value={context}>
      <div className="app-shell"><a className="skip-link" href="#main-content" onClick={event => { event.preventDefault(); document.getElementById('main-content')?.focus(); }}>Aller au contenu</a>
        {mobileNavOpen && <button className="mobile-scrim" aria-label="Fermer le menu" onClick={() => setMobileNavOpen(false)} />}
        <aside className={`sidebar ${mobileNavOpen ? 'sidebar-open' : ''}`}>
          <a href="#dashboard" className="brand-lockup sidebar-brand" onClick={() => navigate('dashboard')}><span className="brand-mark"><Icon name="spark" size={20} /></span><span>GRAS</span><span className="brand-caption">STUDIO</span></a>
          <div className="sidebar-section-label">ESPACE DE TRAVAIL</div>
          <div className="room-switcher">
            <label htmlFor="room-select">Salle active</label>
            <select id="room-select" value={room.id} onChange={event => selectRoom(Number(event.target.value))} disabled={rooms.filter(item => item.status === 'ACTIVE').length < 2}>
              {rooms.filter(item => item.status === 'ACTIVE').map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
            </select>
          </div>
          <nav className="sidebar-nav" aria-label="Navigation principale">
            {platformAdmin && <NavItem page="platform" label="Plateforme" icon="dashboard" current={page} navigate={navigate} />}
            <NavItem page="dashboard" label="Vue d’ensemble" icon="dashboard" current={page} navigate={navigate} />
            <NavItem page="sessions" label="Sessions" icon="sessions" current={page} navigate={navigate} />
            <div className="sidebar-section-label sidebar-admin-label">CONFIGURATION</div>
            {canSeeRoomSettings && <>
              {can('READ_POSTES') && <NavItem page="room" label="Ma salle · 3D" icon="postes" current={page} navigate={navigate} />}
              {can('READ_POSTES') && <NavItem page="postes" label="Postes" icon="postes" current={page} navigate={navigate} />}
              {can('READ_TARIFS') && <NavItem page="tarifs" label="Tarifs" icon="tarifs" current={page} navigate={navigate} />}
              {can('MANAGE_DEVICES') && <NavItem page="devices" label="Appareils" icon="devices" current={page} navigate={navigate} />}
            </>}
            {canReadPayments && <NavItem page="transactions" label="Transactions" icon="transactions" current={page} navigate={navigate} />}
            {canManageUsers && <NavItem page="subscription" label="Abonnement GRAS" icon="transactions" current={page} navigate={navigate} />}
            {(canManageUsers || can('MANAGE_DEVICES')) && <>
              <div className="sidebar-section-label sidebar-admin-label">ADMINISTRATION</div>
              {canManageUsers && <NavItem page="users" label="Équipe & accès" icon="users" current={page} navigate={navigate} />}
              {can('MANAGE_DEVICES') && <NavItem page="commands" label="Commandes MQTT" icon="commands" current={page} navigate={navigate} />}
            </>}
          </nav>
          <div className="sidebar-bottom-card"><div className="sidebar-bottom-icon"><Icon name="spark" size={17} /></div><div><b>Tout est à portée</b><small>Un espace pour tout gérer.</small></div></div>
          <div className="sidebar-lock-actions"><button onClick={() => { setPinError(''); setPinMode(pinEnabled ? 'disable' : 'setup'); }}>{pinEnabled ? 'Retirer le code local' : 'Configurer un code local'}</button>{pinEnabled && <button onClick={() => { setPinError(''); setPinState('locked'); }}>Verrouiller maintenant</button>}</div>
          <button className="sidebar-user" onClick={logout} title="Se déconnecter">
            <span className="avatar avatar-sidebar">{initials(user.nom || user.email)}</span>
            <span className="sidebar-user-copy"><b>{user.nom || user.email}</b><small>{room.role === 'OWNER' ? 'Propriétaire' : room.role === 'MANAGER' ? 'Gérant' : 'Employé'}</small></span>
            <Icon name="logout" size={17} />
          </button>
        </aside>
        <div className="workspace">
          <header className="topbar">
            <button className="icon-button menu-toggle" onClick={() => setMobileNavOpen(true)} aria-label="Ouvrir le menu"><Icon name="menu" /></button>
            <div className="breadcrumb"><span>GRAS</span><Icon name="chevron" size={14} /><b>{pageLabels[page]}</b></div>
            <div className="topbar-right"><ThemeControl /><span className="topbar-date"><Icon name="calendar" size={15} />{new Intl.DateTimeFormat('fr-FR', { weekday: 'short', day: 'numeric', month: 'short' }).format(new Date())}</span><span className="topbar-divider" /><span className="topbar-user-name">{user.nom}</span><span className="avatar avatar-top">{initials(user.nom || user.email)}</span></div>
          </header>
          <main className="main-content" id="main-content" tabIndex={-1}><div key={`${room.id}-${page}`} className="route-enter">{content}</div></main>
          <footer className="app-footer"><span>GRAS Studio</span><span>Gestion simple, activité maîtrisée.</span><span>v1.3.0</span></footer>
        </div>
        {notice && <div className={`toast toast-${notice.kind}`} role="status"><span className="toast-mark">{notice.kind === 'success' ? '✓' : notice.kind === 'error' ? '!' : 'i'}</span><span>{notice.message}</span><button onClick={() => setNotice(null)} aria-label="Fermer"><Icon name="close" size={15} /></button></div>}
        {pinMode && <div className="local-pin-overlay"><LocalPinDialog mode={pinMode} busy={pinBusy} error={pinError} onSubmit={handlePin} onCancel={() => { setPinMode(null); setPinError(''); }} /></div>}
      </div>
    </AppContext.Provider>
  );
}

function NavItem({ page, label, icon, current, navigate }: {
  page: AppPage; label: string; icon: 'dashboard' | 'sessions' | 'postes' | 'tarifs' | 'devices' | 'transactions' | 'users' | 'commands'; current: AppPage; navigate: (page: AppPage) => void;
}) {
  return <button className={`nav-item ${current === page ? 'nav-item-active' : ''}`} aria-current={current === page ? 'page' : undefined} onClick={() => navigate(page)}><Icon name={icon} size={18} /><span>{label}</span>{current === page && <span className="nav-active-marker" />}</button>;
}
