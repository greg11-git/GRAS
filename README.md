# GRAS Backend

Backend REST de gestion des postes, tarifs et sessions de jeu. Il utilise Java 17, Spring Boot, Spring Data JPA et MySQL.

## Configuration locale

Le projet attend une base MySQL existante nommée `gras`. Hibernate utilise `ddl-auto=validate` : il vérifie les tables et colonnes sans modifier le schéma.

Avec Laragon, démarrez d'abord MySQL, puis lancez le backend depuis PowerShell à la racine du dépôt :

```powershell
powershell.exe -ExecutionPolicy Bypass -File .\run-backend.ps1
```

Le script utilise `root` et `jdbc:mysql://127.0.0.1:3306/gras` par défaut, puis demande uniquement le mot de passe MySQL dans un champ masqué. Il ne l'enregistre pas dans un fichier et génère une clé JWT pour cette exécution. Pour une autre connexion, passe `-DatabaseUsername` et `-DatabaseUrl` au script.


Dans PowerShell, renseignez les variables de connexion et une clé secrète de 32 caractères minimum avant de démarrer l’application :

```powershell
$env:GRAS_DB_URL = "jdbc:mysql://localhost:3306/gras"
$env:GRAS_DB_USERNAME = "votre_utilisateur_mysql"
$env:GRAS_DB_PASSWORD = "votre_mot_de_passe_mysql"
$env:GRAS_JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
$env:GRAS_MQTT_ENABLED = "true"
$env:GRAS_MQTT_SERVER_URI = "tcp://localhost:1883"
$env:GRAS_MQTT_USERNAME = "gras-backend"
$env:GRAS_MQTT_PASSWORD = "votre_mot_de_passe_broker"
.\mvnw.cmd spring-boot:run
```

## Frontend

Une application web React/TypeScript est disponible dans `frontend/`. Démarrez d’abord l’API sur le port 8081, puis dans un autre terminal PowerShell :

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Ouvrez ensuite `http://127.0.0.1:5174`. Vite relaie `/api` vers le backend local sur 8081. Ces ports évitent le conflit avec une autre application locale sur 8080 et 5173. La configuration des devises et des déploiements distants est décrite dans [frontend/README.md](frontend/README.md).

Le frontend statique est publié par GitHub Pages à `https://greg11-git.github.io/GRAS/`. Pour le relier à un backend public, définissez la variable GitHub Actions `GRAS_API_BASE_URL` avec une adresse HTTPS terminant par `/api`, puis relancez le workflow « Publish frontend ». Cette variable est intégrée au JavaScript public : elle doit contenir une URL, jamais un secret. GitHub Pages n'héberge ni l'API Java ni MySQL.

## Démonstration en ligne

Le dépôt fournit un `Dockerfile` pour l'API Spring Boot, un `render.yaml` pour un service Render de formule gratuite et un `netlify.toml` pour le frontend. L'API peut utiliser TiDB Cloud Starter en mode compatible MySQL. Render doit recevoir `GRAS_DB_URL`, `GRAS_DB_USERNAME` et `GRAS_DB_PASSWORD` dans ses variables privées. L'URL JDBC doit viser la base `test` de TiDB sur le port 4000 et imposer `sslMode=VERIFY_IDENTITY`. Ne placez jamais ces valeurs dans Git ou dans une variable `VITE_`.

Le profil `cloud` crée les tables manquantes au premier démarrage (`GRAS_DDL_AUTO=update`) ; après la création initiale, réglez `GRAS_DDL_AUTO=validate` pour que les redéploiements ne modifient plus le schéma. Le profil refuse de démarrer si `GRAS_BOOTSTRAP_TOKEN` contient moins de 32 caractères. Render génère ce code et `GRAS_JWT_SECRET`; le code d'installation est saisi une seule fois dans le formulaire « Créer l'administrateur ». Configurez `GRAS_CORS_ALLOWED_ORIGINS` avec l'origine HTTPS exacte du frontend Netlify, sans chemin final. Netlify doit recevoir `VITE_API_BASE_URL=https://adresse-de-l-api.onrender.com/api` comme variable de build, puis être redéployé.

Ces formules gratuites servent à une démonstration. Render peut arrêter le serveur après une période sans requête, puis mettre environ une minute à le réveiller. TiDB limite les requêtes lorsque le quota gratuit est épuisé. Une disponibilité permanente n'est pas garantie.

Ne stockez pas ces secrets dans Git. En production, fournissez-les au gestionnaire de secrets de l’environnement d’exécution. Le jeton JWT expire après huit heures par défaut; `GRAS_JWT_EXPIRATION_SECONDS` permet de changer cette durée.

## Premier accès

Si la table `users` est vide, créez le premier administrateur une seule fois :

```http
POST /api/auth/bootstrap
Content-Type: application/json

{"nom":"Administrateur","email":"admin@example.com","password":"une-phrase-secrete-d-au-moins-12-caracteres"}
```

La réponse contient un jeton Bearer. Envoyez-le dans l’en-tête `Authorization` pour utiliser les routes protégées. Si la base contient déjà des utilisateurs, connectez-vous avec `POST /api/auth/login`. Un ancien mot de passe stocké en clair est remplacé par son empreinte BCrypt après une première connexion réussie.

## Routes principales

- `/api/auth` : connexion et création initiale de l’administrateur.
- `/api/sessions` : création, démarrage, pause, reprise, ajout de temps, arrêt et consultation des événements.
- `/api/postes`, `/api/tarifs`, `/api/devices` : gestion des ressources.
- `/api/device-commands` : consultation et gestion des commandes enregistrées.
- `/api/transactions` : lecture pour les comptes connectés; déclaration de paiement réservée à `ADMIN`. Le montant total vient du prix de la session.
- `/api/dashboard/summary` : sessions en cours, nombre total, paiements et recettes sur une période.
- `/api/users`, `/api/roles` : administration réservée au rôle `ADMIN`.

Les minutes ajoutées sont facturées au prorata du tarif de base. Les paiements peuvent être enregistrés en plusieurs transactions, sans dépasser le montant dû. Il s'agit d'une caisse manuelle : GRAS ne vérifie pas les paiements auprès d'une banque ou d'un service Mobile Money. Après dix échecs de connexion depuis une même adresse, les tentatives sont bloquées jusqu'à la fin d'une fenêtre de quinze minutes. En production, utilisez un utilisateur MySQL dédié avec les seuls droits nécessaires, HTTPS et un secret JWT stable fourni par l'environnement.

## Contrat MQTT pour ESP32

Le dépôt n’avait ni adresse de broker, ni identifiants, ni firmware, ni topics. GRAS définit donc ce contrat MQTT 3.1.1 par défaut. Activez le transport avec `GRAS_MQTT_ENABLED=true` et fournissez l’URI ainsi que les identifiants du broker. Sans broker joignable, les commandes restent dans MySQL et sont réessayées.

- Le backend publie vers `gras/devices/{deviceCode}/commands` avec QoS 1.
- Exemple de commande : `{"commandId":"uuid","type":"START","sessionId":12,"payload":{"sessionId":12,"remainingSeconds":3600},"issuedAt":"2026-11-01T14:00:00"}`.
- L’ESP32 publie vers `gras/devices/{deviceCode}/acks` avec QoS 1. Les statuts acceptés sont `ACKNOWLEDGED`, `EXECUTED` et `ERROR`; un accusé contient `commandId`, `status` et, en cas d’erreur, `error`.
- L’ESP32 publie son état vers `gras/devices/{deviceCode}/status`, par exemple `{"status":"ONLINE","firmwareVersion":"1.0.0"}`. Les états reconnus sont `ONLINE`, `OFFLINE` et `ERREUR`.
- Le broker doit limiter chaque ESP32 à la lecture de son topic `commands` et à la publication sur ses topics `acks` et `status`. Le backend doit pouvoir publier les commandes et s’abonner aux accusés et états.
- QoS 1 peut livrer un message plus d’une fois. Le firmware doit mémoriser les `commandId` déjà exécutés afin qu’une reprise ne répète pas une action. Le backend republie une commande envoyée sans accusé après le délai configuré.

Cette machine n’a pas de configuration broker, de variable MQTT, ni de binaire Mosquitto trouvé. Le transport est donc implémenté et configurable, mais la connexion réelle et le firmware restent à valider sur l’installation cible.

## Schéma MySQL déjà présent

Le code s’aligne sur les tables existantes, dont `sessions_events`. Cette table utilise actuellement les colonnes `even_time` et `details`; elles sont conservées dans le mapping jusqu’à une migration planifiée. La colonne de temps restant de `sessions` est `temps_restants_secondes`.
