# GRAS — interface et salle 3D

Direction : conserver l’identité violette de GRAS, l’associer à un fond graphite ou ivoire, une typographie éditoriale et des surfaces translucides discrètes. L’application privilégie la lecture des sessions et des paiements. La connexion présente le produit en trois étapes au défilement, sans bloquer l’accès au formulaire.

- Thème système, sombre ou clair, persistant sur ce navigateur. Préférence de mouvement réduit respectée.
- Tailwind CSS via le plugin Vite officiel : https://tailwindcss.com/docs/installation/using-vite. Les composants existants conservent leurs styles de formulaires ; les nouveaux composants utilisent les utilitaires Tailwind.
- Salle en CSS 3D, vue 2D, rotation, zoom, ambiances, orientation et échange des emplacements. Aucun moteur WebGL ni ressource externe nécessaire.
- Les postes proviennent de `GET /api/postes`. Leurs états sont datés et actualisables explicitement. Les réglages d’aperçu se mettent à jour immédiatement.
- La disposition est enregistrée automatiquement dans le navigateur, par compte (`gras.room.v1.<id>`). Elle ne se synchronise pas entre ordinateurs. Le plan JSON peut être exporté.
- La démonstration est clairement signalée et ne crée aucun poste en base. La lumière de l’aperçu ne commande pas de matériel.
- Les positions sont réparées à l’ouverture si l’inventaire évolue ou si les préférences sont corrompues. Deux postes ne partagent jamais une même case.

Vérification : `npm run build`, `node --test tests/room-layout.test.mjs`, contrôle navigateur en clair/sombre, mobile et grand écran. Aucun changement de comptes, d’authentification ou de données métier.
