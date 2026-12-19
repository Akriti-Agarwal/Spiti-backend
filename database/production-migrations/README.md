# Proposed production PostgreSQL migrations

This is a **proposed package only**. Nothing here has been connected to Neon or executed. The scripts are not certified for production execution until the assumptions and preflight queries below are checked against an authorized Neon schema export and the migration ledger. Existing files in `database/migrations` were not edited.

## Ordered scripts

Run only scripts that the catalog comparison shows are needed, in this order:

1. `001_trip_status_inactive.sql` — update the existing `trip_status_check` to include `INACTIVE`. Run only if it currently matches the exact old values `UPCOMING`, `ACTIVE`, `COMPLETED`.
2. `002_trip_itinerary.sql` — create/backfill trip itinerary parents and add itinerary parent/content columns.
3. `003_sos_lifecycle_integer_user_keys.sql` — add SOS lifecycle fields and convert responder IDs to `INTEGER` where existing bigint values are in integer range.
4. `004_trip_expenses_and_settlements.sql` — create expense, share, settlement, audit tables, indexes, and deferred share-total validation triggers.
5. `005_chat_gallery_sos_audit.sql` — create chat, gallery, and SOS event-history tables and indexes.

The order is based on dependencies, not an assertion that earlier scripts are unapplied. Base tables `users`, `trip`, `traveller`, `itinerary`, `expedition_status`, `sos_alerts`, `location`, and `location_old` are assumed present per operator statement; validate them independently. Some may already have feature objects from prior hand-run scripts or Hibernate `update`. Do not run a script just because its filename is next.

## Preconditions and assumptions to verify on Neon

Java mappings imply `Trip.id BIGINT`, `SosAlert.id BIGINT`, new feature IDs `BIGINT`, `User.id INTEGER` (`int`), and `Traveller.id INTEGER` (`int`). These are expected DB types, not verified physical types. Specifically verify:

- `users.id` is INTEGER and its identity/sequence/default is correct and owned; inspect current sequence value against maximum ID. Never reset it blindly.
- `trip.id` and `sos_alerts.id` are BIGINT and primary keys.
- `trip.status` has the expected named check before script 001. If its definition differs or constraint name is absent, stop and review manually.
- `itinerary.trip_id`, `itinerary.day_number`, `trip.trip_id` relationship, and parent columns use compatible types. Existing day records and duplicates/orphans must be reviewed before script 002 backfill/constraints.
- SOS responder ID values fit signed INTEGER. Script 003 fails if not. If dependent responder FKs exist, PostgreSQL may reject type alteration; inspect and plan a coordinated constraint-preserving conversion manually. Script intentionally does not drop or recreate responder FKs.
- Whether any target tables, indexes, constraints, functions, or triggers already exist, and whether their definitions exactly match. `CREATE TABLE IF NOT EXISTS` does not validate the definition of an existing relation. Compare catalog definitions before running scripts 002–005.
- `expense_share` has no duplicate `(expense_id,user_id)` rows and share totals already obey expense totals if any target tables exist.
- `trip_itinerary` has no multiple parents per trip and existing `itinerary.itinerary_id` references are valid.
- Schema owner has rights to create indexes, constraints, PL/pgSQL function and constraint triggers.
- Existing migration application history. The repository contains no migration ledger/runner, and date names do not prove execution order/state.

### Read-only preflight examples

Run these manually in Neon SQL editor only as read-only queries (not part of the migration scripts):

```sql
SELECT table_name FROM information_schema.tables
WHERE table_schema='public' ORDER BY table_name;

SELECT table_name,column_name,data_type,udt_name,is_nullable,column_default
FROM information_schema.columns WHERE table_schema='public'
AND table_name IN ('users','trip','traveller','itinerary','sos_alerts',
 'trip_itinerary','trip_expense','expense_share','trip_settlement','expense_audit',
 'trip_chat_message','trip_gallery_photo','sos_status_events')
ORDER BY table_name,ordinal_position;

SELECT c.conrelid::regclass AS table_name,c.conname,pg_get_constraintdef(c.oid) AS definition
FROM pg_constraint c WHERE c.connamespace='public'::regnamespace
AND c.conrelid::regclass::text IN ('trip','users','traveller','itinerary','sos_alerts',
 'trip_itinerary','trip_expense','expense_share','trip_settlement','expense_audit',
 'trip_chat_message','trip_gallery_photo','sos_status_events') ORDER BY 1,2;

SELECT schemaname,tablename,indexname,indexdef FROM pg_indexes
WHERE schemaname='public' ORDER BY tablename,indexname;

SELECT pg_get_serial_sequence('public.users','id') AS users_id_sequence,
       max(id) AS current_max_id FROM public.users;

SELECT trip_id,user_id,count(*) FROM public.traveller
GROUP BY trip_id,user_id HAVING count(*)>1;

SELECT trip_id,count(*) FROM public.trip_itinerary
GROUP BY trip_id HAVING count(*)>1;

SELECT status,count(*) FROM public.trip GROUP BY status ORDER BY status;
```

The final two queries that reference feature tables should be run only if those tables already exist; otherwise skip them. For SOS key ranges, first verify the column types/existence, then query min/max non-null responder IDs. Do not run the package scripts merely to discover schema.

## Preservation and rollback considerations

- Scripts do not drop, truncate, or recreate existing tables and do not delete user/trip/itinerary rows. Script 002 adds parent rows for trips with existing itinerary content and updates only null itinerary parent references; this is a data backfill and should be reviewed with a backup and row-count plan.
- Script 001 replaces only the named trip status constraint after exact-definition validation. It takes a table lock; schedule for a maintenance window and monitor lock duration.
- Script 003 changes responder key columns from BIGINT to INTEGER only after range checks. It preserves numeric values but can fail when existing FKs/dependencies prevent the type change. Transaction rollback should restore the pre-script state, but rehearse on staging.
- Script 004 creates a deferred trigger enforcing `SUM(expense_share.amount) = trip_expense.amount` at transaction commit. Test insert/update/delete and expense deletion behavior on a disposable PostgreSQL staging clone before production.
- Script 005 uses `ON DELETE RESTRICT` for chat/gallery/SOS references to preserve history. This can block existing trip/user/alert deletion operations; reconcile with application deletion flows before release.
- Scripts 004 and 005 use `CREATE TABLE IF NOT EXISTS`; that prevents duplicate table creation but does **not** make them safe over incompatible/partially created objects. The same caveat applies to existing same-named indexes. Inspect exact definitions before execution.
- `CREATE OR REPLACE FUNCTION` in script 004 can replace a same-signature function; confirm no unrelated function of that name exists. The trigger block avoids duplicate trigger names but does not validate a same-named trigger's definition.
- Apply with a fresh backup and staging rehearsal. Record exact script checksum/version. On failure, capture error and inspect transaction state. Do not blindly rerun; reconcile partial objects first. Rollback should generally be a forward corrective migration, not dropping populated tables/triggers or undoing backfilled data. No automatic rollback script is supplied because data/schema state is unknown.

## Existing migration review / relationship to this package

The historical files under `database/migrations` were not altered:

- `20261216_allow_inactive_trip_status.sql` has a strict old-constraint precondition and is one-shot after success. Package script 001 is a guarded proposal for that change.
- `20261217_sos_lifecycle.sql` is repeat-safe for column/index existence but uses BIGINT for `acknowledged_by_id` and `resolved_by_id`, conflicting with Java `User.id int`. Package script 003 is the proposed correction; do not run historical 20261217 then 003 without checking constraints/columns. The corrective script is designed to retain values and range-check before cast.
- `20261218_trip_itinerary_model.sql` creates/backfills itinerary parents; package script 002 is a guarded proposed equivalent. Do not apply both blindly.
- `20261219_trip_expenses_and_settlements.sql` creates tables/function/triggers without `IF NOT EXISTS`; package script 004 is a guarded proposed alternative. Do not apply both.
- `20261220_chat_gallery_sos_audit.sql` uses unguarded table/index creation; package script 005 is a guarded proposed alternative. Do not apply both.

Do not edit old migrations in place if they may have run. Maintain one authoritative migration ledger/checksum list outside the application until a migration tool is formally adopted.

## Recommended controlled execution procedure

1. Obtain a read-only Neon schema export and migration history from the database owner.
2. Compare all prerequisites and object definitions above. Determine whether any historical or proposed script already ran.
3. Take a verified backup and rehearse only needed scripts on a staging Neon clone with representative existing data and version-matched PostgreSQL.
4. Inspect row counts, constraints, indexes, triggers, FK delete rules, sequence state, and application behavior after rehearsal.
5. Obtain database-owner approval. Apply scripts one at a time in numbered order, with exact checksums and recorded success; stop on any precondition error.
6. Re-run verification queries and compare preserved IDs/row counts. Then set production Hibernate to non-mutating mode and deploy separately under the release process.

No script in this package has been executed. This package remains a proposal until Neon-specific preconditions are verified and reviewed.
