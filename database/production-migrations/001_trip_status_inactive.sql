-- Proposed guarded migration. Apply only if the old constraint is present.
BEGIN;
DO $$ DECLARE d text; vals text[]; BEGIN
 IF to_regclass('public.trip') IS NULL THEN RAISE EXCEPTION 'Prerequisite table public.trip is missing'; END IF;
 SELECT pg_get_constraintdef(oid) INTO d FROM pg_constraint WHERE conrelid='public.trip'::regclass AND conname='trip_status_check';
 IF d IS NULL THEN RAISE EXCEPTION 'Expected trip_status_check not found; inspect current schema'; END IF;
 SELECT array_agg(v ORDER BY v) INTO vals FROM (SELECT (regexp_matches(d, '''([A-Z_]+)''','g'))[1] v) q;
 IF vals = ARRAY['ACTIVE','COMPLETED','UPCOMING']::text[] THEN
   ALTER TABLE public.trip DROP CONSTRAINT trip_status_check;
   ALTER TABLE public.trip ADD CONSTRAINT trip_status_check CHECK(status IS NULL OR status IN ('UPCOMING','ACTIVE','COMPLETED','INACTIVE')) NOT VALID;
   ALTER TABLE public.trip VALIDATE CONSTRAINT trip_status_check;
 ELSIF vals = ARRAY['ACTIVE','COMPLETED','INACTIVE','UPCOMING']::text[] THEN
   NULL; -- already at desired definition
 ELSE RAISE EXCEPTION 'trip_status_check has unexpected definition: %',d; END IF;
END $$;
COMMIT;
