-- Allows INACTIVE while preserving the statuses currently allowed by
-- trip_status_check: UPCOMING, ACTIVE, and COMPLETED.
-- Run once against the existing PostgreSQL database in a transaction.
BEGIN;

LOCK TABLE trip IN ACCESS EXCLUSIVE MODE;

DO $$
DECLARE
    current_definition text;
    current_values text[];
BEGIN
    SELECT pg_get_constraintdef(oid)
      INTO current_definition
      FROM pg_constraint
     WHERE conrelid = 'trip'::regclass
       AND conname = 'trip_status_check';

    IF current_definition IS NULL THEN
        RAISE EXCEPTION 'Expected constraint trip_status_check was not found';
    END IF;

    SELECT array_agg(value ORDER BY value)
      INTO current_values
      FROM (
          SELECT (regexp_matches(current_definition, '''([A-Z_]+)''', 'g'))[1] AS value
      ) AS values_in_constraint;

    IF current_values IS DISTINCT FROM ARRAY['ACTIVE', 'COMPLETED', 'UPCOMING']::text[] THEN
        RAISE EXCEPTION 'trip_status_check differs from the inspected constraint: %', current_definition;
    END IF;
END $$;

ALTER TABLE trip DROP CONSTRAINT trip_status_check;

ALTER TABLE trip
    ADD CONSTRAINT trip_status_check
    CHECK (status IS NULL OR status IN ('UPCOMING', 'ACTIVE', 'COMPLETED', 'INACTIVE'))
    NOT VALID;

ALTER TABLE trip VALIDATE CONSTRAINT trip_status_check;

COMMIT;
