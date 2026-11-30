DROP VIEW IF EXISTS vw_greenpay_latest;
CREATE VIEW vw_greenpay_latest AS
SELECT s.id               AS id,
       s.terminal_sn      AS terminal_sn,
       s.captured_at      AS captured_at,
       s.tid              AS tid,
       s.merchant         AS merchant,
       s.model            AS model,
       s.status           AS status,
       s.location_raw     AS location_raw,
       s.latitude         AS latitude,
       s.longitude        AS longitude,
       s.geofence         AS geofence,
       s.battery          AS battery,
       s.online_status    AS online_status,
       s.network          AS network,
       s.mac_address      AS mac_address
FROM goinsight_greenpay_snapshot s
JOIN (
  SELECT terminal_sn, MAX(captured_at) AS max_captured_at
  FROM goinsight_greenpay_snapshot
  GROUP BY terminal_sn
) m ON m.terminal_sn = s.terminal_sn AND m.max_captured_at = s.captured_at;

DROP VIEW IF EXISTS vw_greenpay_timeline;
CREATE VIEW vw_greenpay_timeline AS
SELECT s.terminal_sn   AS terminal_sn,
       s.captured_at   AS event_time,
       s.tid           AS tid,
       s.merchant      AS merchant,
       s.model         AS model,
       s.status        AS status,
       s.location_raw  AS location_raw,
       s.latitude      AS latitude,
       s.longitude     AS longitude,
       s.geofence      AS geofence,
       s.battery       AS battery,
       s.online_status AS online_status,
       s.network       AS network,
       s.mac_address   AS mac_address
FROM goinsight_greenpay_snapshot s
UNION ALL
SELECT r.terminal_sn   AS terminal_sn,
       r.updated_at    AS event_time,
       r.tid           AS tid,
       r.merchant      AS merchant,
       r.model         AS model,
       r.status        AS status,
       r.location_raw  AS location_raw,
       r.latitude      AS latitude,
       r.longitude     AS longitude,
       r.geofence      AS geofence,
       r.battery       AS battery,
       r.online_status AS online_status,
       r.network       AS network,
       r.mac_address   AS mac_address
FROM goinsight_greenpay_record r;
