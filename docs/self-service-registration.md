# Inscription autonome des propriétaires

Une personne ouvre `#inscription` depuis « Créer ma salle ». Elle saisit son e-mail,
reçoit un code à quatre chiffres, puis renseigne son nom, son mot de passe et le nom
de sa salle. L'API crée un compte `USER`, une salle avec essai de 14 jours et un
rattachement `OWNER`. Le super-administrateur reste séparé des propriétaires.

Le code expire après 10 minutes et cinq échecs. Il est lié à un jeton aléatoire
long ; seuls leurs hachés sont stockés. La demande de code est limitée à cinq codes
par adresse sur 24 heures, et limitée par origine réseau. Une adresse déjà inscrite ne révèle pas son existence dans
la réponse de la première étape.

## Mise en service

1. Exécuter `docs/migrations/004-self-registration.sql` sur TiDB avant de déployer
   le backend (Hibernate est en mode `validate`). Sauvegarder et vérifier la base
   au préalable.
2. Activer l'API Gmail dans un projet Google Cloud appartenant au propriétaire de
   l'adresse expéditrice. Créer un client OAuth et accorder uniquement la portée
   `https://www.googleapis.com/auth/gmail.send` avec accès hors ligne. Le compte
   Gmail doit autoriser ce client. Le mode OAuth « Testing » peut produire un jeton
   de renouvellement qui expire en sept jours ; vérifier le mode de publication
   avant un usage durable.
3. Définir sur Render, sans les inscrire dans Git : `GRAS_MAIL_FROM` (l'adresse
   Gmail autorisée), `GRAS_GMAIL_CLIENT_ID`, `GRAS_GMAIL_CLIENT_SECRET` et
   `GRAS_GMAIL_REFRESH_TOKEN`. Redéployer le service.
4. Tester avec une nouvelle adresse e-mail réelle : réception du code, création
   de la salle, connexion, isolation d'une autre salle et présence dans l'espace
   plateforme. Ne mettre le formulaire public en service qu'après cet essai.

Render Free bloque les ports SMTP classiques. L'envoi passe donc par l'API Gmail
en HTTPS. Tant que les paramètres OAuth ne sont pas présents, l'API retourne
`503` et aucune inscription n'est créée. Ne jamais utiliser le mot de passe Gmail
ordinaire comme secret GRAS.
