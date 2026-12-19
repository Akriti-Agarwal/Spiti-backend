-- Adds missing SOS lifecycle columns and safely normalizes responder keys to users.id INTEGER.
BEGIN;
DO $$ DECLARE c record; typ text; BEGIN
 IF to_regclass('public.sos_alerts') IS NULL OR to_regclass('public.users') IS NULL THEN RAISE EXCEPTION 'Prerequisites public.sos_alerts and public.users must exist'; END IF;
 IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='sos_alerts' AND column_name='trip_id') OR NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='sos_alerts' AND column_name='created_at') THEN RAISE EXCEPTION 'Existing sos_alerts.trip_id and created_at are required'; END IF;
END $$;
ALTER TABLE public.sos_alerts ADD COLUMN IF NOT EXISTS status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', ADD COLUMN IF NOT EXISTS acknowledged_by_id INTEGER, ADD COLUMN IF NOT EXISTS acknowledged_at TIMESTAMP, ADD COLUMN IF NOT EXISTS resolved_by_id INTEGER, ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP;
DO $$ DECLARE col text; dt text; BEGIN
 FOREACH col IN ARRAY ARRAY['acknowledged_by_id','resolved_by_id'] LOOP
  SELECT data_type INTO dt FROM information_schema.columns WHERE table_schema='public' AND table_name='sos_alerts' AND column_name=col;
  IF dt NOT IN ('integer','bigint') THEN RAISE EXCEPTION 'sos_alerts.% has unexpected type %',col,dt; END IF;
  IF dt='bigint' THEN
   EXECUTE format('SELECT EXISTS(SELECT 1 FROM public.sos_alerts WHERE %I IS NOT NULL AND (%I < %s OR %I > %s))',col,col,-2147483648,col,2147483647) INTO dt;
   IF dt::boolean THEN RAISE EXCEPTION 'sos_alerts.% contains values outside INTEGER range',col; END IF;
   EXECUTE format('ALTER TABLE public.sos_alerts ALTER COLUMN %I TYPE INTEGER USING %I::INTEGER',col,col);
  END IF;
 END LOOP;
 IF EXISTS(SELECT 1 FROM public.sos_alerts WHERE status NOT IN ('ACTIVE','ACKNOWLEDGED','RESOLVED')) THEN RAISE EXCEPTION 'Unexpected existing SOS status'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.sos_alerts WHERE status IS NULL) THEN NULL; END IF;
 IF EXISTS(SELECT 1 FROM public.sos_alerts s LEFT JOIN public.users u ON u.id=s.acknowledged_by_id WHERE s.acknowledged_by_id IS NOT NULL AND u.id IS NULL) OR EXISTS(SELECT 1 FROM public.sos_alerts s LEFT JOIN public.users u ON u.id=s.resolved_by_id WHERE s.resolved_by_id IS NOT NULL AND u.id IS NULL) THEN RAISE EXCEPTION 'Orphan SOS responder user IDs exist'; END IF;
END $$;
CREATE INDEX IF NOT EXISTS idx_sos_alerts_trip_created ON public.sos_alerts(trip_id,created_at);
-- Deliberately no FK is added/dropped here: inspect and preserve any existing responder FKs first.
COMMIT;
