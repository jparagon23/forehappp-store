-- Migration: a coupon can have no per-buyer limit (max_uses_per_user = NULL)
-- Compatible with MySQL (Workbench). Run once BEFORE deploying this backend version.
-- Existing coupons keep their current limit.

ALTER TABLE store_coupons MODIFY COLUMN max_uses_per_user INT NULL;

-- Check
SELECT COLUMN_NAME, IS_NULLABLE, COLUMN_TYPE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME   = 'store_coupons'
  AND COLUMN_NAME  = 'max_uses_per_user';
