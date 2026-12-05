# GRAS — passage à une plateforme multi-salles

## Situation actuelle

Le déploiement public est une installation unique. Le code d'installation du serveur
ne sert qu'à créer son premier compte `ADMIN`. Les utilisateurs, postes, tarifs,
sessions, appareils et transactions n'ont pas de salle propriétaire. Ne pas ouvrir
l'inscription de nouveaux clients ni présenter le service comme multi-salles tant
que tous les contrôles d'isolation ci-dessous ne sont pas opérationnels.

## Décisions produit

- Une salle est un espace client indépendant. Un propriétaire peut posséder ou
  rejoindre plusieurs salles, avec une appartenance et un rôle par salle.
- Le compte créé par le code d'installation devient l'administrateur **de la
  plateforme** après migration contrôlée. Ce secret n'est jamais communiqué aux
  clients. Aucun compte existant n'est promu sans vérification de son identité.
- L'accès client passe par une invitation à usage unique, expirante et liée à
  une salle et à un rôle. Au premier accès, l'adresse e-mail est vérifiée par
  un code unique à quatre chiffres. Ce code expire rapidement, est invalidé
  après usage et après un nombre limité d'essais, et ne devient pas un moyen
  d'accès permanent. Le compte reste disponible après la vérification.
  L'e-mail est envoyé uniquement lorsque le service d'envoi est configuré.
  Aucun code ni jeton en clair n'est conservé dans la base.
- Le code facultatif déverrouille l'interface sur un appareil où une session
  valide existe déjà. Il n'est pas un second facteur de connexion et ne
  remplace jamais le mot de passe. Lorsque la session expire ou sur un nouvel
  appareil, la connexion par mot de passe est obligatoire. Un code local court
  ne doit pas être présenté comme une protection du compte côté serveur.
- Les abonnements GRAS sont distincts des encaissements de sessions. La devise
  initiale est le XAF, pour le Cameroun. Le paiement souhaité est Mobile Money ;
  le prestataire marchand reste à choisir et à ouvrir. Aucun paiement n'est
  marqué reçu sur la seule foi du navigateur ou d'un simple retour de page.
- Les recettes des salles sont aujourd'hui des déclarations manuelles. Les
  dépenses, marges et commissions n'existent pas et ne doivent pas être
  affichées comme des sommes vérifiées avant leur implémentation.
- Le lancement au Cameroun doit prendre en charge MTN MoMo et Orange Money.
  Tarif de lancement décidé pour le Cameroun : **5 000 XAF par salle et par mois**,
  jusqu'à 10 postes, puis **500 XAF par poste supplémentaire et par mois**.
  Essai gratuit de 14 jours et aucune commission sur les recettes de la salle.
  Le client règle le prix affiché ; GRAS absorbe les frais du prestataire.
  Ce tarif reste une règle produit, sans souscription ni débit activé tant que
  la facturation, les limites de postes et le compte marchand ne sont pas
  opérationnels et vérifiés.

## Modules et ordre de construction

| Module | Responsabilité | Dépend de |
| --- | --- | --- |
| `salles` | Salle, statut, propriétaire, migration des données historiques | — |
| `identites` | Appartenances, rôles, invitations, connexion, récupération de compte | `salles` |
| `isolation` | Contrôles de salle sur toutes les API, tâches et commandes appareils | `identites` |
| `audit` | Auteur, date, cible, motif et résultat des opérations sensibles | `identites` |
| `support` | Accès temporaire, lecture seule par défaut, consentement et révocation | `audit`, `isolation` |
| `comptabilite-salle` | Encaissements, dépenses, corrections tracées, rapports | `isolation`, `audit` |
| `abonnements` | Plans, factures, échéances et suspensions, journal des règlements | `salles`, `audit` |
| `paiement-mobile` | Initialisation, notification signée, rapprochement et remboursements | `abonnements` |
| `pilotage` | Tableaux de bord plateforme et salle, métriques distinctes | `isolation`, `abonnements`, `comptabilite-salle` |
| `exploitation` | Sauvegardes, restauration, alertes, suivi des quotas et incidents | tous |

## Contrats de sécurité et critères de livraison

1. Chaque table de métier possède une salle propriétaire non nulle ; les
   références entre tables sont vérifiées dans la même salle. Les données
   existantes sont attribuées à une salle historique avant activation.
2. Chaque lecture, écriture, export, tâche planifiée et commande d'appareil
   utilise la salle issue de l'identité authentifiée, jamais un ID de salle
   fourni seul par le navigateur. Changer un ID de ressource ne révèle rien
   d'une autre salle. Les tests couvrent chaque famille d'API.
3. Les permissions sont vérifiées côté serveur. Le propriétaire gère sa salle,
   ses employés et ses finances ; les employés ne reçoivent que des permissions
   explicites. Seule l'administration de plateforme gère les salles et plans.
4. Le support exige une justification, une durée maximale, un périmètre et une
   trace. Le propriétaire peut voir et révoquer les accès. Les secrets et mots
   de passe ne sont jamais affichés. Les modifications sont interdites par
   défaut et toutes les exceptions sont journalisées.
5. Chaque invitation expire, ne peut servir qu'une fois et ne permet pas de
   choisir librement un rôle plus élevé. Suspendre une salle bloque ses comptes
   sans supprimer les données. Les sessions déjà émises sont réévaluées.
   Le code e-mail à quatre chiffres est lié à l'utilisateur et à un défi
   précis, limité en durée, essais et demandes par adresse/IP ; sa validation
   est atomique. Une adresse non vérifiée ne donne aucun accès à la salle.
6. Une facture contient un montant et une devise fixés côté serveur. Le
   prestataire Mobile Money est interrogé ou sa notification authentifiée est
   vérifiée avant activation. Les événements dupliqués ne créent ni double
   règlement ni double accès. La perte de notification est réparée par
   rapprochement. Aucun PIN Mobile Money n'est collecté par GRAS.
7. Les revenus d'abonnement GRAS et les recettes déclarées par les salles sont
   toujours présentés séparément. Les dépenses et marges restent indisponibles
   tant qu'elles ne sont pas effectivement enregistrées.
8. Les données personnelles sont minimisées ; exports, correction, suppression
   et conservation sont définis. Les journaux d'audit ne contiennent ni jetons
   ni secrets. Les sauvegardes et une restauration testée précèdent la vente.
9. Les limites de l'hébergement gratuit sont visibles dans l'exploitation.
   Le service commercial nécessite disponibilité, surveillance et capacité
   adaptées, à vérifier avant tout contrat client.

## Migration et activation

1. Sauvegarder et inventorier la base TiDB et ses contraintes.
2. Créer la salle historique et rattacher les données existantes sans perte.
3. Ajouter les nouvelles colonnes et contraintes via migrations versionnées ;
   ne pas remplacer `validate` par une mise à jour automatique en production.
4. Activer l'isolation uniquement après les tests de lecture, écriture,
   relations croisées, tâches planifiées et commandes d'appareils.
5. Créer et vérifier le compte propriétaire de la plateforme par un canal sûr.
6. Déployer l'interface et l'API compatibles, puis lancer un essai avec deux
   salles de test ; vérifier qu'aucune donnée ne traverse la frontière.

L'inventaire SQL en lecture seule se trouve dans `docs/migration-preflight.sql`.
L'observation de `gras-db` du 5 décembre 2026 se trouve dans
`docs/tidb-inventory-2026-12-05.md` ; les tables historiques sont présentes
dans `test` et Render pointe vers cette instance.
La console TiDB doit être accessible et une sauvegarde exportée avant toute
migration. La branche de travail ne doit pas remplacer la version publique
tant que cette étape et les parcours d'invitation et de facturation ne passent
pas les tests de bout en bout.

## Décisions externes encore nécessaires

- Prestataire Mobile Money disposant d'un compte marchand activé au Cameroun,
  pour MTN MoMo et Orange Money ; frais, contrat et identifiants restent à
  définir. Fapshi est le candidat de lancement à vérifier lors de l'ouverture
  du compte marchand. Le code d'intégration peut être préparé sans clé de production.
- Service d'envoi des invitations et adresse expéditrice vérifiée.
- Conditions commerciales et délai avant suspension à formaliser avant vente.
  Ne débiter aucun client avant l'activation et la vérification du compte marchand.

