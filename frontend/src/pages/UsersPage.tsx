import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { initials } from '../lib/format';
import { InvitationDelivery, type IssuedInvitation } from '../components/InvitationDelivery';

type Permission = 'READ_DASHBOARD' | 'READ_POSTES' | 'MANAGE_POSTES' | 'READ_TARIFS'
  | 'MANAGE_TARIFS' | 'READ_SESSIONS' | 'MANAGE_SESSIONS' | 'READ_PAYMENTS'
  | 'RECORD_PAYMENTS' | 'MANAGE_DEVICES';

type TeamMember = {
  id: number;
  userId: number;
  name: string;
  email: string;
  role: 'OWNER' | 'MANAGER' | 'EMPLOYEE';
  active: boolean;
  permissions: Permission[];
};

const permissionLabels: Record<Permission, string> = {
  READ_DASHBOARD: 'Voir le tableau de bord', READ_POSTES: 'Voir les postes',
  MANAGE_POSTES: 'Gérer les postes', READ_TARIFS: 'Voir les tarifs',
  MANAGE_TARIFS: 'Gérer les tarifs', READ_SESSIONS: 'Voir les sessions',
  MANAGE_SESSIONS: 'Gérer les sessions', READ_PAYMENTS: 'Voir les encaissements',
  RECORD_PAYMENTS: 'Déclarer un encaissement', MANAGE_DEVICES: 'Gérer les appareils',
};

export function UsersPage() {
  const { api, room, notify, user } = useApp();
  const [members, setMembers] = useState<TeamMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<TeamMember | null>(null);
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<'MANAGER' | 'EMPLOYEE'>('EMPLOYEE');
  const [issuedInvitation, setIssuedInvitation] = useState<IssuedInvitation | null>(null);
  const [inviteError, setInviteError] = useState('');
  const [inviting, setInviting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try { setMembers(await api<TeamMember[]>('/users')); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger l’équipe.', 'error'); }
    finally { setLoading(false); }
  }, [api, notify]);

  useEffect(() => { void load(); }, [load]);

  async function save(member: TeamMember, role: TeamMember['role'], active: boolean, permissions: Permission[]) {
    try {
      await api(`/users/${member.id}`, { method: 'PUT', body: { role, active, permissions } });
      notify('Les accès de ce membre ont été mis à jour.');
      setEditing(null);
      await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Modification impossible.', 'error'); }
  }

  async function deactivate(member: TeamMember) {
    if (!window.confirm(`Désactiver l’accès de ${member.name} à ${room.name} ?`)) return;
    try {
      await api(`/users/${member.id}`, { method: 'DELETE' });
      notify('L’accès à cette salle a été désactivé.');
      await load();
    } catch (cause) { notify(cause instanceof Error ? cause.message : 'Désactivation impossible.', 'error'); }
  }

  async function invite(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (inviting) return;
    setInviting(true);
    setInviteError('');
    try {
      setIssuedInvitation(await api<IssuedInvitation>('/users/invitations', {
        method: 'POST', body: { email: inviteEmail.trim(), role: inviteRole },
      }));
      setInviteEmail('');
    } catch (cause) {
      setInviteError(cause instanceof Error ? cause.message : 'Invitation impossible.');
    } finally { setInviting(false); }
  }

  const visible = members.filter(member => `${member.name} ${member.email}`.toLowerCase().includes(search.toLowerCase()));

  return <div className="page-stack">
    <PageHeading eyebrow="GESTION DES ACCÈS" title="Équipe & accès" description={`Membres de ${room.name} et permissions propres à cette salle.`} />
    <section className="panel platform-room-form"><h2>Inviter un membre</h2><p>Le propriétaire crée l’invitation, puis envoie le message à l’employé depuis sa messagerie.</p><form onSubmit={event => void invite(event)}><label className="field"><span>Adresse e-mail</span><input type="email" value={inviteEmail} onChange={event => setInviteEmail(event.target.value)} required maxLength={150} /></label><label className="field"><span>Rôle</span><select value={inviteRole} onChange={event => setInviteRole(event.target.value as 'MANAGER' | 'EMPLOYEE')}><option value="EMPLOYEE">Employé</option><option value="MANAGER">Gérant</option></select></label><button type="submit" className="button button-primary" disabled={inviting}>{inviting ? 'Création…' : 'Créer l’invitation'}</button></form>{inviteError && <p role="alert" className="form-error">{inviteError}</p>}{issuedInvitation && <InvitationDelivery invitation={issuedInvitation} onClose={() => setIssuedInvitation(null)} />}</section>
    <section className="panel table-panel">
      <div className="table-panel-toolbar"><SearchInput value={search} onChange={setSearch} placeholder="Nom ou e-mail" /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div>
      {loading ? <LoadingState /> : visible.length === 0 ? <EmptyState title="Aucun membre trouvé" detail="Les membres invités à cette salle apparaîtront ici." /> :
        <div className="table-wrap"><table><thead><tr><th>MEMBRE</th><th>RÔLE DANS LA SALLE</th><th>STATUT</th><th className="align-right">ACTIONS</th></tr></thead>
          <tbody>{visible.map(member => <tr key={member.id}>
            <td><span className="member-cell"><span className="avatar member-avatar">{initials(member.name)}</span><span><b>{member.name}</b><small>{member.email}{member.userId === user.id ? ' · Vous' : ''}</small></span></span></td>
            <td><span className="role-label">{member.role === 'OWNER' ? 'Propriétaire' : member.role === 'MANAGER' ? 'Gérant' : 'Employé'}</span></td>
            <td>{member.active ? 'Actif' : 'Désactivé'}</td>
            <td className="align-right">{member.role !== 'OWNER' && <div className="row-actions"><button className="icon-button action-detail" title="Modifier les accès" onClick={() => setEditing(member)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title="Désactiver l’accès" disabled={!member.active} onClick={() => void deactivate(member)}><Icon name="trash" size={15} /></button></div>}</td>
          </tr>)}</tbody></table></div>}
      <div className="table-footer"><span>{visible.length} membre{visible.length > 1 ? 's' : ''}</span><span>Accès limité à cette salle.</span></div>
    </section>
    {editing && <MemberModal key={editing.id} member={editing} onClose={() => setEditing(null)} onSubmit={save} />}
  </div>;
}

function MemberModal({ member, onClose, onSubmit }: {
  member: TeamMember;
  onClose: () => void;
  onSubmit: (member: TeamMember, role: TeamMember['role'], active: boolean, permissions: Permission[]) => void;
}) {
  const [role, setRole] = useState<'MANAGER' | 'EMPLOYEE'>(member.role === 'MANAGER' ? 'MANAGER' : 'EMPLOYEE');
  const [active, setActive] = useState(member.active);
  const [permissions, setPermissions] = useState<Permission[]>(member.permissions.filter(value => value in permissionLabels));
  function submit(event: FormEvent<HTMLFormElement>) { event.preventDefault(); onSubmit(member, role, active, permissions); }
  function toggle(permission: Permission) { setPermissions(current => current.includes(permission) ? current.filter(value => value !== permission) : [...current, permission]); }

  return <Modal title={`Accès de ${member.name}`} description="Ces permissions s’appliquent seulement à cette salle." onClose={onClose}>
    <Form onSubmit={submit} className="form-stack">
      <label className="field"><span>Rôle</span><select value={role} onChange={event => setRole(event.target.value as 'MANAGER' | 'EMPLOYEE')}><option value="MANAGER">Gérant</option><option value="EMPLOYEE">Employé</option></select></label>
      <label className="switch-line"><span><b>Accès actif</b><small>Désactiver bloque l’accès à cette salle.</small></span><input type="checkbox" checked={active} onChange={event => setActive(event.target.checked)} /><i /></label>
      <fieldset className="team-permissions"><legend>Permissions</legend>{(Object.keys(permissionLabels) as Permission[]).map(permission => <label key={permission}><input type="checkbox" checked={permissions.includes(permission)} onChange={() => toggle(permission)} /><span>{permissionLabels[permission]}</span></label>)}</fieldset>
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="check" size={16} />Enregistrer</button></div>
    </Form>
  </Modal>;
}
