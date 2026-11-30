-- Reshape record table for Terminal API data
ALTER TABLE goinsight_greenpay_record
  DROP COLUMN printer,
  DROP COLUMN battery_healthy,
  DROP COLUMN offline_duration,
  DROP COLUMN mobile_carrier,
  DROP COLUMN iccid,
  DROP COLUMN `signal`,
  DROP COLUMN is_charging,
  DROP COLUMN battery_rate_avg,
  DROP COLUMN battery_rate_consume,
  ADD COLUMN tid VARCHAR(64) NULL AFTER terminal_sn,
  ADD COLUMN battery DECIMAL(5,2) NULL AFTER geofence,
  ADD COLUMN online_status INT NULL AFTER battery,
  ADD COLUMN network VARCHAR(32) NULL AFTER online_status,
  ADD COLUMN mac_address VARCHAR(64) NULL AFTER network;

ALTER TABLE goinsight_greenpay_record
  MODIFY geofence TINYINT(1) NULL,
  MODIFY location_raw VARCHAR(128) NULL;

-- Reshape snapshot table for Terminal API data
ALTER TABLE goinsight_greenpay_snapshot
  DROP COLUMN printer,
  DROP COLUMN battery_healthy,
  DROP COLUMN offline_duration,
  DROP COLUMN mobile_carrier,
  DROP COLUMN iccid,
  DROP COLUMN `signal`,
  DROP COLUMN is_charging,
  DROP COLUMN battery_rate_avg,
  DROP COLUMN battery_rate_consume,
  ADD COLUMN tid VARCHAR(64) NULL AFTER terminal_sn,
  ADD COLUMN battery DECIMAL(5,2) NULL AFTER geofence,
  ADD COLUMN online_status INT NULL AFTER battery,
  ADD COLUMN network VARCHAR(32) NULL AFTER online_status,
  ADD COLUMN mac_address VARCHAR(64) NULL AFTER network;

ALTER TABLE goinsight_greenpay_snapshot
  MODIFY geofence TINYINT(1) NULL,
  MODIFY location_raw VARCHAR(128) NULL;
