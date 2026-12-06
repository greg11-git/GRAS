-- Read-only checks after the GRAS 1.2 schema expansion.
SELECT table_name
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('rooms', 'platform_admins', 'room_memberships',
    'room_membership_permissions', 'audit_events', 'room_invitations',
    'subscription_payments')
ORDER BY table_name;

SELECT 'users' AS entity, COUNT(*) AS rows_count FROM users
UNION ALL SELECT 'rooms', COUNT(*) FROM rooms
UNION ALL SELECT 'platform_admins', COUNT(*) FROM platform_admins
UNION ALL SELECT 'room_memberships', COUNT(*) FROM room_memberships
UNION ALL SELECT 'postes', COUNT(*) FROM postes
UNION ALL SELECT 'tarifs', COUNT(*) FROM tarifs
UNION ALL SELECT 'sessions', COUNT(*) FROM sessions
UNION ALL SELECT 'sessions_events', COUNT(*) FROM sessions_events
UNION ALL SELECT 'devices', COUNT(*) FROM devices
UNION ALL SELECT 'device_commands', COUNT(*) FROM device_commands
UNION ALL SELECT 'transactions', COUNT(*) FROM transactions;

SELECT 'postes' AS entity, COUNT(*) AS unassigned FROM postes WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'tarifs', COUNT(*) FROM tarifs WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'sessions', COUNT(*) FROM sessions WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'sessions_events', COUNT(*) FROM sessions_events WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'devices', COUNT(*) FROM devices WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'device_commands', COUNT(*) FROM device_commands WHERE room_id IS NULL OR room_id <> 1
UNION ALL SELECT 'transactions', COUNT(*) FROM transactions WHERE room_id IS NULL OR room_id <> 1;

SELECT COUNT(*) AS owner_bindings
FROM platform_admins pa
JOIN room_memberships rm ON rm.user_id = pa.user_id
WHERE rm.room_id = 1 AND rm.role = 'OWNER' AND rm.active = TRUE;
