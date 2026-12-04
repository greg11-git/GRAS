# Vérification de la refonte GRAS — 21 novembre 2026

- Compilation TypeScript et Vite : réussie (`npm run build`).
- Tests du configurateur : 4 réussis (`node --test tests/room-layout.test.mjs`). Couvrent changement d’inventaire, échange de positions, limites de la grille, préférences corrompues et 143 postes sans chevauchement.
- Connexion administrateur : réussie dans le navigateur via `http://localhost:5173/`.
- Navigation : tableau de bord, sessions, postes, tarifs, appareils, transactions, utilisateurs et commandes accessibles ; aucune erreur JavaScript relevée pendant les contrôles.
- Thèmes : sombre et clair vérifiés visuellement, préférence conservée au rechargement.
- Configurateur : sélection, changement de grille, déplacement, rotation, ambiance, 2D/3D et retour à la vraie salle vérifiés. Réglage de la salle conservé après rechargement, puis remis à sa valeur initiale.
- Responsive : contrôles à 320, 390, 768, 1024 et 1440 px. Absence de débordement horizontal de la page aux petites tailles vérifiées.
- Formulaire : contrôlé sur petit écran ; focus placé dans la fenêtre et navigation Tab vérifiée. Aucun utilisateur ajouté.
- Présentation : passage au chapitre Sessions et changement de scène observés au défilement. Préférence de mouvement réduit prise en charge dans le CSS ; pas d’émulation système pendant cette vérification.

Limites : la base ne contient aucun poste ni session. La manipulation des postes a donc été exercée avec la démonstration, qui ne modifie pas MySQL. L’enregistrement spatial est local au navigateur et au compte. Les états des postes sont lus depuis l’API et peuvent être actualisés ; la prévisualisation 3D réagit immédiatement aux réglages. Aucun test matériel ESP32/MQTT ni création de paiement n’a été réalisé pour cette refonte.
