import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, initials } from '../lib/format';
import type { Role, UserProfile } from '../types';

type ManagedUser = Omit<UserProfile, 'role'> & { role: Role; actif: number; createdAt?: string; updatedAt?: string };

export function UsersPage() {
  const { api, token, notify, user } = useApp();
  const [users, setUsers] = useState<ManagedUser[]>([]);
  const [roles, setRoles] = useState<Role[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [tab, setTab] = useState<'users' | 'roles'>('users');
  const [editingUser, setEditingUser] = useState<ManagedUser | null | 'new'>(null);
  const [editingRole, setEditingRole] = useState<Role | null | 'new'>(null);
  const load = useCallback(async () => {
    setLoading(true);
    try { const [userRows, roleRows] = await Promise.all([api<ManagedUser[]>('/users', { token }), api<Role[]>('/roles', { token })]); setUsers(userRows || []); setRoles(roleRows || []); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les accès.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);
  async function saveUser(data: Record<string, unknown>) {
    try { if (editingUser === 'new') await api('/users', { method: 'POST', token, body: data }); else if (editingUser) await api(`/users/${editingUser.id}`, { method: 'PUT', token, body: data }); notify(editingUser === 'new' ? 'Le compte a été créé.' : 'Le compte a été mis à jour.'); setEditingUser(null); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Le compte n’a pas pu être enregistré.', 'error'); }
  }
  async function removeUser(person: ManagedUser) {
    if (person.id === user.id) { notify('Vous ne pouvez pas supprimer votre propre compte connecté.', 'error'); return; }
    if (!window.confirm(`Supprimer le compte de ${person.nom} ?`)) return;
    try { await api(`/users/${person.id}`, { method: 'DELETE', token }); notify('Le compte a été supprimé.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Le compte ne peut pas être supprimé.', 'error'); }
  }
  async function saveRole(data: Record<string, unknown>) {
    try { if (editingRole === 'new') await api('/roles', { method: 'POST', token, body: data }); else if (editingRole) await api(`/roles/${editingRole.id}`, { method: 'PUT', token, body: data }); notify(editingRole === 'new' ? 'Le rôle a été créé.' : 'Le rôle a été mis à jour.'); setEditingRole(null); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Le rôle n’a pas pu être enregistré.', 'error'); }
  }
  async function removeRole(role: Role) {
    if (!window.confirm(`Supprimer le rôle « ${role.nom} » ?`)) return;
    try { await api(`/roles/${role.id}`, { method: 'DELETE', token }); notify('Le rôle a été supprimé.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Ce rôle est peut-être encore attribué à un utilisateur.', 'error'); }
  }
  const filteredUsers = users.filter((person) => `${person.nom} ${person.email} ${person.role?.nom || ''}`.toLowerCase().includes(search.toLowerCase()));
  const filteredRoles = roles.filter((role) => `${role.nom} ${role.description || ''}`.toLowerCase().includes(search.toLowerCase()));

  return <div className="page-stack">
    <PageHeading eyebrow="GESTION DES ACCÈS" title="Équipe & accès" description="Gérez les comptes, les rôles et les autorisations de votre équipe." action={tab === 'users' ? <button className="button button-primary" onClick={() => setEditingUser('new')}><Icon name="plus" size={17} />Ajouter un membre</button> : <button className="button button-primary" onClick={() => setEditingRole('new')}><Icon name="plus" size={17} />Créer un rôle</button>} />
    <div className="team-banner"><div className="team-avatar-stack">{users.slice(0, 4).map((person, index) => <span className={`avatar team-avatar team-avatar-${index}`} key={person.id}>{initials(person.nom)}</span>)}</div><div><b>Votre équipe GRAS</b><span>{users.filter((person) => person.actif !== 0).length} compte{users.length === 1 ? '' : 's'} actif{users.length === 1 ? '' : 's'} · {roles.length} rôle{roles.length === 1 ? '' : 's'} configuré{roles.length === 1 ? '' : 's'}</span></div><span className="team-banner-badge"><Icon name="users" size={15} /> ACCÈS SÉCURISÉS</span></div>
    <section className="panel table-panel"><div className="table-panel-toolbar"><div className="filter-tabs" role="tablist" aria-label="Comptes ou rôles"><button className={`filter-tab ${tab === 'users' ? 'selected' : ''}`} role="tab" aria-selected={tab === 'users'} onClick={() => { setTab('users'); setSearch(''); }}>Membres <span>{users.length}</span></button><button className={`filter-tab ${tab === 'roles' ? 'selected' : ''}`} role="tab" aria-selected={tab === 'roles'} onClick={() => { setTab('roles'); setSearch(''); }}>Rôles <span>{roles.length}</span></button></div><div className="table-tools"><SearchInput value={search} onChange={setSearch} placeholder={tab === 'users' ? 'Nom ou e-mail' : 'Nom du rôle'} /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div></div>
          {loading ? <LoadingState /> : tab === 'users' ? filteredUsers.length === 0 ? <EmptyState title={users.length ? 'Aucun membre trouvé' : 'Aucun membre enregistré'} detail="Créez les comptes de votre équipe pour leur donner un accès individuel." action={!users.length ? <button className="button button-soft" onClick={() => setEditingUser('new')}><Icon name="plus" size={15} />Ajouter un membre</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>MEMBRE</th><th>RÔLE</th><th>STATUT</th><th>CRÉÉ LE</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filteredUsers.map((person, index) => <tr key={person.id}><td><span className="member-cell"><span className={`avatar member-avatar member-color-${index % 4}`}>{initials(person.nom)}</span><span><b>{person.nom}</b><small>{person.email}{person.id === user.id ? ' · Vous' : ''}</small></span></span></td><td><span className={`role-label ${person.role?.nom.toUpperCase() === 'ADMIN' ? 'role-admin' : ''}`}><span />{person.role?.nom || 'USER'}</span></td><td><StatusBadge value={person.actif === 0 ? 'OFFLINE' : 'ONLINE'} /></td><td>{formatDate(person.createdAt, { dateStyle: 'medium' })}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Modifier" onClick={() => setEditingUser(person)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title={person.id === user.id ? 'Vous ne pouvez pas supprimer votre compte' : 'Supprimer'} disabled={person.id === user.id} onClick={() => void removeUser(person)}><Icon name="trash" size={15} /></button></div></td></tr>)}</tbody></table></div> : filteredRoles.length === 0 ? <EmptyState title={roles.length ? 'Aucun rôle trouvé' : 'Aucun rôle configuré'} detail="Les rôles déterminent quelles rubriques sont accessibles dans GRAS." action={!roles.length ? <button className="button button-soft" onClick={() => setEditingRole('new')}><Icon name="plus" size={15} />Créer un rôle</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>RÔLE</th><th>DESCRIPTION</th><th>MEMBRES</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filteredRoles.map((role) => { const count = users.filter((person) => person.role?.nom.toUpperCase() === role.nom.toUpperCase()).length; return <tr key={role.id}><td><span className={`role-label ${role.nom.toUpperCase() === 'ADMIN' ? 'role-admin' : ''}`}><span />{role.nom}</span></td><td>{role.description || <span className="muted-copy">Aucune description</span>}</td><td><span className="member-count"><Icon name="users" size={14} />{count}</span></td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Modifier" onClick={() => setEditingRole(role)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title="Supprimer" disabled={role.nom.toUpperCase() === 'ADMIN'} onClick={() => void removeRole(role)}><Icon name="trash" size={15} /></button></div></td></tr>; })}</tbody></table></div>}
      <div className="table-footer"><span>{tab === 'users' ? `${filteredUsers.length} membre${filteredUsers.length === 1 ? '' : 's'}` : `${filteredRoles.length} rôle${filteredRoles.length === 1 ? '' : 's'}`}</span><span>Les mots de passe ne sont jamais affichés.</span></div>
    </section>
    {editingUser && <UserModal person={editingUser === 'new' ? null : editingUser} roles={roles} isSelf={editingUser !== 'new' && editingUser.id === user.id} onClose={() => setEditingUser(null)} onSubmit={saveUser} />}
    {editingRole && <RoleModal role={editingRole === 'new' ? null : editingRole} onClose={() => setEditingRole(null)} onSubmit={saveRole} />}
  </div>;
}

function UserModal({ person, roles, isSelf, onClose, onSubmit }: { person: ManagedUser | null; roles: Role[]; isSelf: boolean; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [nom, setNom] = useState(person?.nom || '');
  const [email, setEmail] = useState(person?.email || '');
  const [password, setPassword] = useState('');
  const [roleId, setRoleId] = useState(String(roles.find((role) => role.nom.toUpperCase() === (person?.role?.nom || '').toUpperCase())?.id || roles[0]?.id || ''));
  const [actif, setActif] = useState(person ? person.actif !== 0 : true);
  function submit(event: FormEvent<HTMLFormElement>) { event.preventDefault(); const body: Record<string, unknown> = { nom: nom.trim(), email: email.trim(), role: { id: Number(roleId) }, actif: actif ? 1 : 0 }; if (password) body.password = password; onSubmit(body); }
  return <Modal title={person ? 'Modifier le membre' : 'Ajouter un membre'} description={person ? 'Un mot de passe vide laisse le mot de passe actuel inchangé.' : 'Chaque membre dispose de ses propres identifiants.'} onClose={onClose}>
    <Form onSubmit={submit} className="form-stack"><label className="field"><span>Nom complet</span><input value={nom} onChange={(event) => setNom(event.target.value)} required maxLength={100} /></label><label className="field"><span>Adresse e-mail</span><input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required maxLength={150} /></label><label className="field"><span>{person ? 'Nouveau mot de passe' : 'Mot de passe'}</span><input type="password" value={password} onChange={(event) => setPassword(event.target.value)} placeholder={person ? 'Laisser vide pour conserver' : '8 caractères minimum'} required={!person} minLength={password || !person ? 8 : undefined} autoComplete="new-password" /></label><label className="field"><span>Rôle {isSelf && <i>Verrouillé pour votre compte</i>}</span><select value={roleId} onChange={(event) => setRoleId(event.target.value)} required disabled={isSelf}><option value="">Choisir un rôle</option>{roles.map((role) => <option value={role.id} key={role.id}>{role.nom}</option>)}</select></label><label className="switch-line"><span><b>Compte actif</b><small>Un compte désactivé ne peut plus se connecter.</small></span><input type="checkbox" checked={actif} onChange={(event) => setActif(event.target.checked)} disabled={isSelf} /><i /></label>{isSelf && <div className="form-hint"><Icon name="info" size={15} />Votre rôle et votre accès restent actifs pour éviter de bloquer l’administration.</div>}<div className="form-hint"><Icon name="info" size={15} />Le mot de passe doit contenir au moins 8 caractères.</div><div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit" disabled={!roles.length}><Icon name="check" size={16} />{person ? 'Enregistrer' : 'Créer le compte'}</button></div></Form>
  </Modal>;
}

function RoleModal({ role, onClose, onSubmit }: { role: Role | null; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [nom, setNom] = useState(role?.nom || '');
  const [description, setDescription] = useState(role?.description || '');
  const isAdminRole = role?.nom.toUpperCase() === 'ADMIN';
  return <Modal title={role ? 'Modifier le rôle' : 'Créer un rôle'} description="Les comptes peuvent être affectés à un rôle existant." onClose={onClose}><Form onSubmit={(event) => { event.preventDefault(); onSubmit({ nom: nom.trim(), description: description.trim() || null }); }} className="form-stack"><label className="field"><span>Nom du rôle {isAdminRole && <i>Protégé</i>}</span><input value={nom} onChange={(event) => setNom(event.target.value)} required maxLength={50} placeholder="Ex. OPÉRATEUR" readOnly={isAdminRole} /></label><label className="field"><span>Description</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={3} maxLength={255} placeholder="Responsabilités et périmètre de l’équipe" /></label><div className="form-hint"><Icon name="info" size={15} />Seul le rôle ADMIN peut gérer les utilisateurs, appareils, postes, tarifs et commandes. Le nom du rôle ADMIN est protégé.</div><div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="check" size={16} />{role ? 'Enregistrer' : 'Créer le rôle'}</button></div></Form></Modal>;
}
