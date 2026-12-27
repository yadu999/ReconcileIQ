
--liquibase formatted sql

--changeset reconcileiq:012-add-reconciliation-run-heartbeat

ALTER TABLE reconciliation_runs
ADD COLUMN last_heartbeat_at TIMESTAMPTZ;

-- Backfill existing runs so the new recovery logic
-- has a reliable timestamp for previously created records.
UPDATE reconciliation_runs
SET last_heartbeat_at = COALESCE(started_at, created_at)
WHERE last_heartbeat_at IS NULL;

-- Index only active runs to keep heartbeat recovery efficient.
CREATE INDEX idx_reconciliation_runs_heartbeat
ON reconciliation_runs (last_heartbeat_at)
WHERE status = 'RUNNING';
