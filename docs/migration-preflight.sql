-- Read-only inventory before converting the existing GRAS database.
-- Run against the intended GRAS schema. Do not publish the output: it can reveal
-- table names and identifiers. A separate database export is required before DDL.

SELECT DATABASE() AS selected_schema, VERSION() AS database_version;

SELECT table_name, column_name, column_type, is_nullable, column_key, extra
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name IN (
    'users', 'roles', 'postes', 'tarifs', 'poste_tarifs', 'sessions',
    'sessions_events', 'devices', 'device_commands', 'transactions',
    'rooms', 'room_memberships', 'room_membership_permissions',
    'platform_admins', 'audit_events'
  )
ORDER BY table_name, ordinal_position;

SELECT table_name, index_name, non_unique, column_name, seq_in_index
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name IN (
    'users', 'postes', 'tarifs', 'poste_tarifs', 'sessions', 'sessions_events',
    'devices', 'device_commands', 'transactions'
  )
ORDER BY table_name, index_name, seq_in_index;

SELECT table_name, constraint_name, column_name,
       referenced_table_name, referenced_column_name
FROM information_schema.key_column_usage
WHERE table_schema = DATABASE()
  AND referenced_table_name IS NOT NULL
ORDER BY table_name, constraint_name, ordinal_position;

SELECT 'users' AS entity, COUNT(*) AS rows_count FROM users
UNION ALL SELECT 'postes', COUNT(*) FROM postes
UNION ALL SELECT 'tarifs', COUNT(*) FROM tarifs
UNION ALL SELECT 'sessions', COUNT(*) FROM sessions
UNION ALL SELECT 'sessions_events', COUNT(*) FROM sessions_events
UNION ALL SELECT 'devices', COUNT(*) FROM devices
UNION ALL SELECT 'device_commands', COUNT(*) FROM device_commands
UNION ALL SELECT 'transactions', COUNT(*) FROM transactions;

SELECT u.id, r.nom AS global_role, u.actif, u.created_at
FROM users u LEFT JOIN roles r ON r.id = u.role_id
WHERE UPPER(r.nom) = 'ADMIN'
ORDER BY u.created_at, u.id;
