export type IssuedInvitation = {
  roomId: number;
  roomName: string;
  email: string;
  role: 'OWNER' | 'MANAGER' | 'EMPLOYEE';
  token: string;
  code: string;
  expiresAt: string;
};

export function InvitationDelivery({ invitation, onClose }: {
  invitation: IssuedInvitation;
  onClose: () => void;
}) {
  const url = `${window.location.origin}${window.location.pathname}#invitation=${invitation.token}`;
  const message = `Bonjour,\n\nVous êtes invité(e) à rejoindre ${invitation.roomName} sur GRAS.\nOuvrez ce lien : ${url}\nCode de vérification : ${invitation.code}\n\nCette invitation expire le ${new Date(invitation.expiresAt).toLocaleString('fr-CM')}. Ne transférez pas ce message.`;
  return <section className="invitation-delivery" aria-label="Invitation à envoyer">
    <h3>Invitation créée pour {invitation.email}</h3>
    <p>Envoyez ce message à cette adresse e-mail depuis votre messagerie. GRAS ne l’envoie pas automatiquement. Le lien et le code ne seront plus affichés après fermeture.</p>
    <textarea aria-label="Message d’invitation" readOnly value={message} rows={8} onFocus={event => event.currentTarget.select()} />
    <div className="invitation-actions"><button type="button" className="button button-secondary" onClick={() => void navigator.clipboard.writeText(message)}>Copier le message</button><button type="button" className="button button-secondary" onClick={onClose}>Fermer</button></div>
  </section>;
}
