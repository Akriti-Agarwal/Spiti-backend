-- Additive SOS lifecycle fields. Existing alerts remain ACTIVE by default.
ALTER TABLE sos_alerts ADD COLUMN IF NOT EXISTS status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE sos_alerts ADD COLUMN IF NOT EXISTS acknowledged_by_id BIGINT;
ALTER TABLE sos_alerts ADD COLUMN IF NOT EXISTS acknowledged_at TIMESTAMP;
ALTER TABLE sos_alerts ADD COLUMN IF NOT EXISTS resolved_by_id BIGINT;
ALTER TABLE sos_alerts ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP;
CREATE INDEX IF NOT EXISTS idx_sos_alerts_trip_created ON sos_alerts (trip_id, created_at);
