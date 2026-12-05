-- Run after 001-multi-salles.sql and after confirming the exact existing
-- user ID with the owner. Replace VERIFIED_USER_ID below before execution.
-- Do not infer the platform owner from the old ADMIN role alone.

INSERT INTO platform_admins (user_id, created_at)
SELECT id, CURRENT_TIMESTAMP(6) FROM users WHERE id = VERIFIED_USER_ID;

INSERT INTO room_memberships (user_id, room_id, role, active)
SELECT id, 1, 'OWNER', TRUE FROM users WHERE id = VERIFIED_USER_ID;

-- Both queries must return 1 before the new backend is deployed.
SELECT COUNT(*) AS platform_admins_count FROM platform_admins;
SELECT COUNT(*) AS historical_room_owners FROM room_memberships
WHERE room_id = 1 AND role = 'OWNER' AND active = TRUE;
