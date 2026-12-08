# Déploiement GRAS multi-salles — 6 décembre 2026

> Historique du déploiement v1.2. Les étapes décrites ci-dessous sont archivées.
> Pour l'inscription autonome v1.3, consulter `self-service-registration.md`.

## État

La nouvelle version est publiée sur la branche `feature/multi-salles` du dépôt
GitHub. La branche `main` reste la version actuellement déployée sur Render et
Netlify. Le schéma TiDB `test` est encore celui de l'installation historique.
Déployer l'API multi-salles sur ce schéma avec `GRAS_DDL_AUTO=validate` ferait
échouer son démarrage.

La compilation frontend, les tests frontend et les tests Maven passent sur la
branche de travail. Aucun test de restauration TiDB ni essai de bout en bout
contre une copie de la base de production n'a encore été effectué.

## Étapes avant la bascule

1. Obtenir un export SQL du schéma `test` ou vérifier une sauvegarde TiDB
   restaurable, puis vérifier que la copie contient les tables et lignes
   historiques attendues. Garder cette copie hors du dépôt public.
2. Exécuter les requêtes en lecture seule de `migration-preflight.sql` et
   confirmer le compte qui doit devenir administrateur de la plateforme.
3. Tester `migrations/001-multi-salles.sql` et
   `migrations/002-activate-platform-admin.sql` sur une copie isolée. Vérifier
   les comptes, les postes, les tarifs et les sessions après migration.
4. Appliquer la migration à la base en ligne, vérifier les comptes et les
   rattachements de salle, puis déployer ensemble le backend et le frontend.
5. Tester connexion, droits de deux salles distinctes, invitations, sessions,
   tarifs, appareils et règlements manuels. Revenir à la version précédente si
   une vérification échoue.

## Hébergement

Render Free reste susceptible de s'endormir après 15 minutes d'inactivité.
Les changements fonctionnels ne suppriment pas cette limite de l'hébergeur.
La demande d'un backend toujours actif à 0 € et sans carte n'est pas satisfaite
par la configuration actuelle.
