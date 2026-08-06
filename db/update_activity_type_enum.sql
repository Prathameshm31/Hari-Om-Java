-- Hari Om Enterprises - Add new order workflow activity types
-- ==============================================================
-- The retailer_activity.activity_type column is a MySQL ENUM created before
-- the Retailer Order Approval workflow existed. The new ActivityType values
-- (ORDER_APPROVED, ORDER_REJECTED, ORDER_CANCELLED) are not in the column
-- definition, so inserts with those values fail with
-- "Data truncated for column 'activity_type'" (SQL Error 1265).
--
-- Hibernate's ddl-auto=update does NOT alter existing MySQL ENUM columns,
-- so this migration must be applied manually once against an existing DB:
--
--     mysql -u <user> -p <dbname> < db/update_activity_type_enum.sql
--
-- Fresh databases created by Hibernate (when retailer_activity is generated
-- from the ActivityType entity) do not need this script.

ALTER TABLE retailer_activity
    MODIFY COLUMN activity_type ENUM (
        'FIRST_ORDER', 'LARGE_PURCHASE', 'LAST_ORDER', 'LOGIN', 'LOGOUT',
        'ORDER_PLACED', 'PASSWORD_RESET', 'PROFILE_UPDATE', 'REGISTERED',
        'REWARD_BONUS', 'REWARD_DEDUCT', 'REWARD_REDEEM', 'STATUS_CHANGE',
        'TIER_UPGRADE',
        'ORDER_APPROVED', 'ORDER_REJECTED', 'ORDER_CANCELLED'
    ) NOT NULL;
