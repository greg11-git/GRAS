import { useCallback, useEffect, useMemo, useState } from 'react';
import { Icon } from './components/Icon';
import { AppContext, type Notice } from './context/AppContext';
import { ApiError, apiRequest, type ApiOptions } from './lib/api';
import type { AppPage, AuthResponse, UserProfile } from './types';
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
import './tailwind.css';
import './styles.css';
import './theme.css';
import './room.css';
import './story.css';

const pageLabels: Record<AppPage, string> = {
  room: 'Ma salle · 3D', dashboard: 'Vue d’ensemble', sessions: 'Sessions', postes: 'Postes', tarifs: 'Tarifs',
  devices: 'Appareils', transactions: 'Transactions', users: 'Équipe & accès', commands: 'Commandes',
};

function pageFromHash(): AppPage {
  const value = window.location.hash.replace('#', '') as AppPage;
  return value in pageLabels ? value : 'dashboard';
}

export default function App() {
  const [token, setToken] = useState(() => sessionStorage.getItem('gras.accessToken'));
  const [user, setUser] = useState<UserProfile | null>(null);
  const [page, setPage] = useState<AppPage>(pageFromHash);
  const [checking, setChecking] = useState(Boolean(token));
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState('');
  const [notice, setNotice] = useState<Notice | null>(null);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const admin = user?.role?.toUpperCase().replace('ROLE_', '') === 'ADMIN';

  useEffect(() => {
    if (!token) return;
    let alive = true;
    apiRequest<UserProfile>('/auth/me', { token })
      .then((profile) => { if (alive) setUser(profile); })
      .catch(() => {
        if (alive) {
          sessionStorage.removeItem('gras.accessToken');
          setToken(null);
          setUser(null);
        }
      })
      .finally(() => { if (alive) setChecking(false); });
    return () => { alive = false; };
  }, [token]);

  useEffect(() => {
    const onHashChange = () => setPage(pageFromHash());
    window.addEventListener('hashchange', onHashChange);
    return () => window.removeEventListener('hashchange', onHashChange);
  }, []);

  useEffect(() => {
    if (user && !admin && ['room', 'postes', 'tarifs', 'devices', 'users', 'commands'].includes(page)) {
      setPage('dashboard');
      window.location.hash = 'dashboard';
    }
  }, [admin, page, user]);

  useEffect(() => {
    if (notice) {
      const timer = window.setTimeout(() => setNotice(null), 4200);
      return () => window.clearTimeout(timer);
    }
  }, [notice]);

  const navigate = useCallback((next: AppPage) => {
    if (!admin && ['room', 'postes', 'tarifs', 'devices', 'users', 'commands'].includes(next)) {
      setNotice({ message: 'Cette rubrique est réservée à un administrateur.', kind: 'error' });
      return;
    }
    setPage(next);
    window.location.hash = next;
    setMobileNavOpen(false);
    window.scrollTo({ top: 0, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth' });
  }, [admin]);

  async function authenticate(payload: LoginPayload) {
    setAuthBusy(true);
    setAuthError('');
    try {
      const auth = await apiRequest<AuthResponse>(`/auth/${payload.mode}`, {
        method: 'POST',
        body: payload.mode === 'bootstrap'
          ? { nom: payload.nom, email: payload.email, password: payload.password, setupToken: payload.setupToken }
          : { email: payload.email, password: payload.password },
      });
      const newToken = auth.accessToken || auth.token;
      if (!newToken) throw new Error('Le serveur n’a pas renvoyé de jeton d’accès.');
      const profile = await apiRequest<UserProfile>('/auth/me', { token: newToken });
      sessionStorage.setItem('gras.accessToken', newToken);
      setToken(newToken);
      setUser(profile);
      setPage('dashboard');
      window.location.hash = 'dashboard';
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : 'La connexion a échoué.');
    } finally {
      setAuthBusy(false);
    }
  }

  const logout = useCallback(() => {
    sessionStorage.removeItem('gras.accessToken');
    setToken(null);
    setUser(null);
    setAuthError('');
    window.location.hash = '';
  }, []);

  const api = useCallback(async <T,>(path: string, options: ApiOptions = {}) => {
    try {
      return await apiRequest<T>(path, { ...options, token });
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        logout();
        setAuthError('Votre session a expiré. Connectez-vous à nouveau.');
      }
      throw error;
    }
  }, [logout, token]);

  const context = useMemo(() => token && user ? {
    token,
    user,
    api,
    notify: (message: string, kind: Notice['kind'] = 'success') => setNotice({ message, kind }),
    navigate,
    logout,
  } : null, [token, user, api, navigate, logout]);

  if (checking) return <div className="boot-screen"><span className="boot-mark"><Icon name="spark" /></span><span className="spinner" /><p>Préparation de votre espace…</p></div>;
  if (!token || !user) return <LoginPage onSubmit={authenticate} onModeChange={() => setAuthError('')} busy={authBusy} error={authError} />;
  if (!context) return null;

  let content;
  switch (page) {
    case 'room': content = <RoomPage />; break;
    case 'sessions': content = <SessionsPage />; break;
    case 'postes': content = <PostesPage />; break;
    case 'tarifs': content = <TarifsPage />; break;
    case 'devices': content = <DevicesPage />; break;
    case 'transactions': content = <TransactionsPage />; break;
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
          <nav className="sidebar-nav" aria-label="Navigation principale">
            <NavItem page="dashboard" label="Vue d’ensemble" icon="dashboard" current={page} navigate={navigate} />
            <NavItem page="sessions" label="Sessions" icon="sessions" current={page} navigate={navigate} />
            <div className="sidebar-section-label sidebar-admin-label">CONFIGURATION</div>
            {admin && <>
              <NavItem page="room" label="Ma salle · 3D" icon="postes" current={page} navigate={navigate} />
              <NavItem page="postes" label="Postes" icon="postes" current={page} navigate={navigate} />
              <NavItem page="tarifs" label="Tarifs" icon="tarifs" current={page} navigate={navigate} />
              <NavItem page="devices" label="Appareils" icon="devices" current={page} navigate={navigate} />
            </>}
            <NavItem page="transactions" label="Transactions" icon="transactions" current={page} navigate={navigate} />
            {admin && <>
              <div className="sidebar-section-label sidebar-admin-label">ADMINISTRATION</div>
              <NavItem page="users" label="Équipe & accès" icon="users" current={page} navigate={navigate} />
              <NavItem page="commands" label="Commandes MQTT" icon="commands" current={page} navigate={navigate} />
            </>}
          </nav>
          <div className="sidebar-bottom-card"><div className="sidebar-bottom-icon"><Icon name="spark" size={17} /></div><div><b>Tout est à portée</b><small>Un espace pour tout gérer.</small></div></div>
          <button className="sidebar-user" onClick={logout} title="Se déconnecter">
            <span className="avatar avatar-sidebar">{initials(user.nom || user.email)}</span>
            <span className="sidebar-user-copy"><b>{user.nom || user.email}</b><small>{admin ? 'Administrateur' : 'Opérateur'}</small></span>
            <Icon name="logout" size={17} />
          </button>
        </aside>
        <div className="workspace">
          <header className="topbar">
            <button className="icon-button menu-toggle" onClick={() => setMobileNavOpen(true)} aria-label="Ouvrir le menu"><Icon name="menu" /></button>
            <div className="breadcrumb"><span>GRAS</span><Icon name="chevron" size={14} /><b>{pageLabels[page]}</b></div>
            <div className="topbar-right"><ThemeControl /><span className="topbar-date"><Icon name="calendar" size={15} />{new Intl.DateTimeFormat('fr-FR', { weekday: 'short', day: 'numeric', month: 'short' }).format(new Date())}</span><span className="topbar-divider" /><span className="topbar-user-name">{user.nom}</span><span className="avatar avatar-top">{initials(user.nom || user.email)}</span></div>
          </header>
          <main className="main-content" id="main-content" tabIndex={-1}><div key={page} className="route-enter">{content}</div></main>
          <footer className="app-footer"><span>GRAS Studio</span><span>Gestion simple, activité maîtrisée.</span><span>v1.0</span></footer>
        </div>
        {notice && <div className={`toast toast-${notice.kind}`} role="status"><span className="toast-mark">{notice.kind === 'success' ? '✓' : notice.kind === 'error' ? '!' : 'i'}</span><span>{notice.message}</span><button onClick={() => setNotice(null)} aria-label="Fermer"><Icon name="close" size={15} /></button></div>}
      </div>
    </AppContext.Provider>
  );
}

function NavItem({ page, label, icon, current, navigate }: {
  page: AppPage; label: string; icon: 'dashboard' | 'sessions' | 'postes' | 'tarifs' | 'devices' | 'transactions' | 'users' | 'commands'; current: AppPage; navigate: (page: AppPage) => void;
}) {
  return <button className={`nav-item ${current === page ? 'nav-item-active' : ''}`} aria-current={current === page ? 'page' : undefined} onClick={() => navigate(page)}><Icon name={icon} size={18} /><span>{label}</span>{current === page && <span className="nav-active-marker" />}</button>;
}
