# GRAS Frontend

Application web d’administration GRAS, construite avec React, TypeScript et Vite.

## Démarrage local

Prérequis : Node.js 20.19+ ou 22.12+.

1. Démarrer le backend GRAS sur `http://127.0.0.1:8081` avec sa configuration MySQL et JWT.
2. Dans un autre terminal PowerShell :

   ```powershell
   cd frontend
   Copy-Item .env.example .env
   npm install
   npm run dev
   ```

3. Ouvrir `http://127.0.0.1:5174`. Vite relaie automatiquement `/api` vers le backend sur le port 8081.
4. Connectez-vous avec un compte existant ou utilisez « Première configuration ? » si `users` est vide.

Pour un backend distant, renseignez `VITE_API_BASE_URL=https://votre-serveur/api` dans `.env` et ajoutez l’origine du frontend à `GRAS_CORS_ALLOWED_ORIGINS` côté backend. Configurez `VITE_CURRENCY` selon la devise de la salle (XAF par défaut pour le Cameroun).

## Build de production

```powershell
npm run build
npm run preview
```

Le build statique se trouve dans `dist/`. Servez ce dossier derrière HTTPS et configurez `VITE_API_BASE_URL` vers l’API de production. Ne commitez pas `.env`.

## Fonctionnalités

- Connexion, création initiale de l’administrateur et session d’accès persistée dans l’onglet.
- Vue d’ensemble avec indicateurs, période, revenus quotidiens, sessions actives et encaissements récents.
- Démarrage, pause, reprise, ajout de temps, arrêt et historique des sessions.
- Administration des postes, tarifs, contrôleurs ESP32, utilisateurs, rôles et file de commandes MQTT.
- Déclaration manuelle des encaissements par un administrateur, avec affichage du solde restant et les limites serveur appliquées. Les paiements électroniques ne sont pas vérifiés auprès d'un prestataire.
- Navigation responsive, recherche, filtres, validations et retours de chargement/erreur en français.
