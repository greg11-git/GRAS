# Inventaire TiDB du 5 décembre 2026

Lecture seule dans la console TiDB Cloud de l'instance `gras-db`, plan Starter,
mode MySQL Compatible. La requête `SHOW DATABASES` a retourné les schémas
`INFORMATION_SCHEMA`, `PERFORMANCE_SCHEMA`, `mysql`, `sys` et `test`.
Après le chargement de l'arborescence, le schéma `test` affiche les tables
`device_commands`, `devices`, `poste_tarifs`, `postes`, `roles`, `sessions`,
`sessions_events`, `tarifs`, `transactions` et `users`.

Un comptage en lecture seule a donné :

| Table | Lignes |
| --- | ---: |
| `users` | 1 |
| `postes` | 1 |
| `tarifs` | 1 |
| `sessions` | 1 |
| `sessions_events` | 1 |
| `devices` | 1 |
| `device_commands` | 0 |
| `transactions` | 0 |

Le compte existant possède le rôle historique `ADMIN` (un compte). Les colonnes,
index et contraintes restent à inventorier avant la migration.

Le nom de compte TiDB configuré dans Render correspond à celui de cette instance,
et son URL JDBC pointe vers le schéma `test` sur le port 4000. Avant toute
migration, relever les colonnes, index et volumes de données, puis produire une
sauvegarde exportée et testée. Aucune donnée ni aucun schéma n'ont été modifiés
pendant cet inventaire.
