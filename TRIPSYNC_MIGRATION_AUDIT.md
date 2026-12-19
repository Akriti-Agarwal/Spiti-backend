# TripSync PostgreSQL Migration Audit

**Project:** Spiti_valley  
**Audit date:** 2026-12-19  
**Mode:** Read-only source audit. No database connection was made; no SQL was executed; no existing source, property, or SQL files were changed.

## Executive summary

Five SQL files exist under `database/migrations`. No Flyway/Liquibase dependency, migration runner, schema-version table, or recorded applied-version list was found. The application therefore has no code-managed migration order/state; SQL must currently be applied manually and tracked externally.

Entity mappings confirm expected Java-side key types: `Trip.id` is `Long` (expected PostgreSQL BIGINT), `User.id` is `int` (expected INTEGER), most new entity IDs are `Long`, and `Traveller.id` is `int`. This confirms the SOS responder column type mismatch in `20261217_sos_lifecycle.sql`. It does **not** establish actual Neon types, defaults, constraints, applied migrations, or data state. No Neon connection/schema export was used.

**Execution safety:** Migration 20261216 is deliberately one-shot and locks `trip`; 20261217 is mostly repeat-safe; 20261218 is substantially guarded/idempotent; 20261219 creates tables/functions/triggers without existence guards and is not rerunnable; 20261220 also uses unguarded `CREATE TABLE` and `CREATE INDEX` and is not rerunnable. Additive does not mean safe to execute blindly: each requires inspection of current schema and migration history first.

## Schema-management configuration

- `src/main/resources/application.properties`: `spring.jpa.hibernate.ddl-auto=${SPRING_JPA_HIBERNATE_DDL_AUTO:update}`. Local/default mode can create/alter schema automatically.
- `src/main/resources/application-prod.properties`: production profile defaults to `none`; production behavior depends on selecting `SPRING_PROFILES_ACTIVE=prod` and any override. This file was inspected as currently present.
- No Flyway/Liquibase dependency or migration version tracking was found in `pom.xml`, resources, Java source, or migration directory.
- `database/migrations` naming is date-like (`20261216` through `20261220`), suggesting an intended order, but there is no authoritative applied ledger in the repository.
- `DataLoader` seeds initial trip/itinerary data conditionally, and `PlatformAdminBootstrap` provisions a platform admin. These are application startup initializers, not schema migrations. Their execution/predicates should be separately checked for production duplicate or accidental-seed risk.

## Migration-by-migration review

### 1. `20261216_allow_inactive_trip_status.sql`

**Objects changed:** existing `trip.status` check constraint named `trip_status_check`.

- Runs inside explicit `BEGIN`/`COMMIT` and obtains `ACCESS EXCLUSIVE` lock on `trip`.
- A `DO` block reads the existing check definition and refuses to proceed unless the extracted values equal exactly `ACTIVE`, `COMPLETED`, and `UPCOMING`.
- Drops `trip_status_check` and adds the replacement check permitting NULL or `UPCOMING`, `ACTIVE`, `COMPLETED`, `INACTIVE`; the new check is added `NOT VALID` and then validated.
- No tables/columns/indexes/keys are created. No data is updated/deleted.

**Dependencies:** requires existing `trip` table and the exact named/defined constraint. Earlier base schema is not present in these migration files.

**Rerun safety:** not rerunnable after success; the old constraint definition will no longer match, and the named constraint will not have the original permitted values. It intentionally fails closed if schema differs. Lock can block trip writes while executing.

**Entity compatibility:** `Trip.status` is an enum stored as string. `TripStatus` currently includes values that must match this check (audit must compare enum source; check target deployment enum/status versions before applying). The SQL includes NULL as allowed while mapping does not visibly declare status non-null.

### 2. `20261217_sos_lifecycle.sql`

**Objects changed:** existing `sos_alerts` table.

- Adds `status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'` if missing.
- Adds `acknowledged_by_id BIGINT`, `acknowledged_at TIMESTAMP`, `resolved_by_id BIGINT`, `resolved_at TIMESTAMP` if missing.
- Adds index `idx_sos_alerts_trip_created` on `(trip_id, created_at)` if missing.
- No primary key/table creation and no FK/check constraints added for responder columns.

**Dependencies:** requires existing `sos_alerts` table with compatible `trip_id` and `created_at` columns. It does not depend explicitly on 20261216; the likely SOS base table is not created by any listed migration.

**Rerun safety:** repeat-safe for columns and index due to `IF NOT EXISTS`, but `IF NOT EXISTS` does not verify an existing same-named column/index has the expected type/definition.

**Entity conflict:** confirmed mismatch: `SosAlert.acknowledgedBy` and `resolvedBy` are `ManyToOne<User>` and `User.id` is Java `int`, expected PostgreSQL `INTEGER`; this script declares both `_by_id` columns `BIGINT`. There is also no FK in the script, although JPA relationships expect user references. `SosAlert.tripId` is a scalar `Long`, not a `Trip` relationship, so the entity itself does not express a trip FK. Check the actual Neon columns and constraints before planning a corrective migration. Never edit this historical script if already applied; use a separately reviewed corrective script if needed.

### 3. `20261218_trip_itinerary_model.sql`

**Tables/columns created or modified:**

- Creates `trip_itinerary` if absent with `id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY`; `trip_id BIGINT NOT NULL`; `publication_status VARCHAR(16) NOT NULL DEFAULT 'DRAFT'`; `created_at`/`updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`; nullable `published_at`.
- Adds missing columns to existing `trip_itinerary` with matching publication/timestamp definitions.
- Adds FK `fk_trip_itinerary_trip` from `trip_itinerary.trip_id` to `trip(id)`, unique `uk_trip_itinerary_trip_id` on `trip_id`, and check `publication_status IN ('DRAFT','PUBLISHED')`, guarded by constraint-name checks scoped to table.
- Adds to existing `itinerary`: nullable `itinerary_id BIGINT`, `sort_order INTEGER NOT NULL DEFAULT 0`, nullable `starting_location VARCHAR(255)`, `destination VARCHAR(255)`, `activities TEXT`, and `overnight_stay VARCHAR(255)`.
- Backfills one `PUBLISHED` parent for each trip having itinerary days and populates `itinerary.itinerary_id`; transforms zero `sort_order` to `day_number`.
- Adds FK `fk_itinerary_parent` from `itinerary.itinerary_id` to `trip_itinerary.id` if absent.
- Adds indexes `idx_itinerary_parent_order(itinerary_id, sort_order, day_number)` and `idx_trip_itinerary_trip_id(trip_id)` if absent.

**Dependencies:** requires existing `trip(id)` and `itinerary` table with `trip_id` and `day_number`. Assumes both trip key columns are BIGINT-compatible. It does not require 20261216/17/19/20.

**Rerun safety:** explicitly transaction-wrapped; table/column/index/constraint/backfill creation mostly guarded. Backfill is intended to preserve existing day IDs/content. Review unique-constraint addition if duplicate itinerary parent rows exist; `ON CONFLICT(trip_id)` also depends on unique constraint availability at the time of insert. Constraint checks by name do not validate an existing same-named constraint has the expected definition.

**Entity compatibility:** aligns with `TripItinerary`: unique non-null trip relationship, publication enum string, timestamps, and `Itinerary.itinerary_id` relationship/order fields. Entity indexes show parent/order index. Note script adds `itinerary_id` nullable whereas entity `@ManyToOne` does not declare non-null, so nullable is consistent. Confirm actual `itinerary.trip_id` and `day_number` columns/types exist.

### 4. `20261219_trip_expenses_and_settlements.sql`

**Tables:** creates four tables; IDs are `BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY`.

- `trip_expense`: `trip_id BIGINT NOT NULL` FK to `trip`; `title VARCHAR(160) NOT NULL`; `amount NUMERIC(12,2) NOT NULL CHECK(amount>0)`; `category VARCHAR(40) NOT NULL` restricted to six enum identifiers; `created_by`, `paid_by INTEGER NOT NULL` FKs to `users`; `expense_date DATE NOT NULL`; nullable `description VARCHAR(2000)`, `receipt_url VARCHAR(1000)`; `split_method VARCHAR(12) NOT NULL` restricted to `EQUAL`, `RATIO`, `CUSTOM`; created/updated timestamps non-null default current timestamp. Index `(trip_id, expense_date)`.
- `expense_share`: `expense_id BIGINT NOT NULL` FK to `trip_expense` with `ON DELETE CASCADE`; `user_id INTEGER NOT NULL` FK to `users`; `amount NUMERIC(12,2) NOT NULL CHECK(amount>=0)`; nullable `ratio NUMERIC(16,6) CHECK(ratio IS NULL OR ratio>0)`; unique `(expense_id,user_id)` and index on user.
- `trip_settlement`: `trip_id BIGINT`, `sender_id INTEGER`, `receiver_id INTEGER` non-null FKs to trip/users; `amount NUMERIC(12,2)>0`; payment date; method enum string; nullable reference note; status defaults to `PENDING` and restricted to three statuses; timestamps default current timestamp; check sender and receiver differ. Index `(trip_id,status)`.
- `expense_audit`: trip and actor FKs; scalar `expense_id BIGINT` with **no expense FK**, preserving audit after expense deletion; action constrained to `UPDATED`/`DELETED`; non-null text snapshot and timestamp. Index `(trip_id, changed_at)`.
- Creates `check_expense_share_total()` trigger function and deferred constraint triggers on expense insert/update and share insert/update/delete. At commit, sum of share amounts must equal expense total.

**Dependencies:** requires `trip(id)` BIGINT and `users(id)` INTEGER-compatible. Does not depend on other numbered feature migrations. Existing base `trip`/`users` tables are assumed.

**Rerun safety:** not rerunnable. `CREATE TABLE`, indexes, function, and triggers lack `IF NOT EXISTS`/replace guards. Partial execution can leave a state where a rerun fails. Do not apply without checking all objects first and running inside an operator-controlled transaction (the script itself does not wrap the entire migration in `BEGIN/COMMIT`).

**Entity compatibility:** table and principal column names align with `Expense`, `ExpenseShare`, `Settlement`, and `ExpenseAudit`; scale/lengths and enums appear aligned. JPA `ExpenseShare` cascades/orphan-removes from expense and the DB has cascade delete. Application enforces share membership and exact sums; SQL trigger enforces total sum. Potential caveats: ratio entity precision is `(16,6)` while request accepts up to 6 decimal places; trigger behavior should be tested for DELETE and expense deletion on target PostgreSQL; audit snapshot format is text. Check operator permissions for creating PL/pgSQL function/triggers.

### 5. `20261220_chat_gallery_sos_audit.sql`

**Tables:** three tables, each with BIGINT identity primary key.

- `trip_chat_message`: non-null trip BIGINT FK (`ON DELETE RESTRICT`), sender INTEGER FK to users (`RESTRICT`), content `VARCHAR(2000)` with trimmed length check 1–2000, timestamp default current timestamp. Index `(trip_id, created_at DESC)`.
- `trip_gallery_photo`: non-null trip/user FKs (`RESTRICT`), `file_key VARCHAR(80) NOT NULL UNIQUE`, `content_type VARCHAR(40)` restricted to JPEG/PNG/WebP, `file_size BIGINT` restricted 1–10,485,760, upload timestamp default current timestamp. Index `(trip_id, uploaded_at DESC)`.
- `sos_status_events`: non-null alert BIGINT FK to `sos_alerts` (`RESTRICT`), nullable prior status, required new status restricted to SOS enum values, actor INTEGER FK to users (`RESTRICT`), timestamp default current timestamp. Index `(alert_id, created_at)`.

**Dependencies:** `trip(id)`, `users(id)`, and **pre-existing** `sos_alerts(id)` are required. The SQL does not create the SOS base table or add lifecycle columns. Thus applying it before the SOS base schema exists fails. It is logically downstream of the application's SOS base schema and normally after 20261217 if status lifecycle is to be present, but no SQL dependency on 20261217's columns exists in this script.

**Rerun safety:** not rerunnable: plain `CREATE TABLE` and `CREATE INDEX` statements. Partial failure also needs object-by-object reconciliation before recovery.

**Entity compatibility:** `ChatMessage`, `GalleryPhoto`, `SosStatusEvent` names, column names, key types, and indexes align substantially. The Java gallery entity does not declare DB MIME/size checks, but application validates. The SOS status event maps alert/user relations; column names `alert_id` and `actor_id` align. FKs are restrictive, appropriate for retaining history, but trip deletion may now be blocked by these records; ensure deletion service handles the new entities.

## Cross-migration order and assumptions

There is no explicit dependency metadata or runner. A reasonable order **after verifying base schema and applied history** is:

1. Establish/verify base tables `users`, `trip`, `traveller`, `itinerary`, `sos_alerts`, and any referenced key types/defaults. These base-table creation scripts are not included in this directory.
2. Apply 20261216 only if `trip_status_check` currently has exactly the expected original definition. It has a strict guard and cannot be repeated after success.
3. Apply 20261217 if SOS lifecycle columns/index are missing or compatible; resolve responder type mismatch through a separate reviewed plan if necessary.
4. Apply 20261218 after confirming existing `itinerary.trip_id`/`day_number`, duplicates, and data suitability for unique trip parent rows.
5. Apply 20261219 only after confirming none/few of its objects exist; handle partial objects individually. Ensure role grants allow triggers/functions.
6. Apply 20261220 only after `sos_alerts`, trip, and users exist and after checking no objects already exist.

Dates imply order but are not proof of execution. Inspect per-environment migration records and catalog state rather than applying all files simply by filename.

## Entity and relationship cross-check summary

- `User` → `users`: integer ID with `GenerationType.AUTO`; email marked unique. Actual PostgreSQL sequence/identity/default cannot be inferred from Java alone. Find the backing sequence/default and ownership in Neon, verify its next value exceeds `MAX(id)`, and do not reset it.
- `Trip` → `trip`: BIGINT identity.
- `Traveller` → `traveller`: integer identity; many-to-one trip/user; no mapped unique constraint for `(trip_id,user_id)` is visible. Verify actual data duplicates and DB uniqueness; do not add unique constraint until duplicates are checked.
- `TripItinerary` → `trip_itinerary`: BIGINT identity, one-to-one unique trip FK, non-null publication/timestamps.
- `Itinerary` → `itinerary`: BIGINT identity, nullable parent itinerary FK, parent/order/day index.
- `ExpeditionStatus` → `expedition_status`: BIGINT identity, one-to-one trip FK, non-null trip join; table creation is not covered by listed migration scripts.
- `SosAlert` → `sos_alerts`: BIGINT identity; user, acknowledgedBy, resolvedBy user relationships; `tripId` is a scalar Long rather than mapped `Trip` FK. Base table creation is not covered here.
- `SosStatusEvent` → `sos_status_events`: BIGINT identity; alert and actor relations.
- `LocationUpdate` → `location`: BIGINT identity; nullable trip/user joins as mapped. No migration in this directory creates the base location table.
- `Location` → `location_old`: BIGINT identity; legacy mapped table with trip/user joins. Determine whether it exists/is used; no migration here creates it.
- `Expense`, `ExpenseShare`, `Settlement`, `ExpenseAudit`, `ChatMessage`, `GalleryPhoto`: listed feature migrations align with JPA tables/relationship columns as summarized above.
- Enum classes are string columns; no enum lookup tables are implied. Keep SQL check lists synchronized with Java enum values.

## Confirmed facts vs Neon-dependent assumptions

**Confirmed from repository:** exact SQL text summarized above; JPA Java key types/relationships; current config has local `update` default and production profile `none` default; no migration tool/version ledger found; migration scripts do not include base creation for several pre-existing entities.

**Requires authorized Neon schema export/catalog inspection:** whether any table/column/index/constraint exists; whether migrations have already run; actual DB column types; `users.id` sequence/default and sequence value; actual trip status constraint; duplicate `traveller` pairs; itinerary duplicates/orphans; SOS base table/column names and responder FKs; whether names collide with existing unrelated objects; grants for schema, indexes, PL/pgSQL functions/triggers; whether partial migrations were applied; whether Render uses production profile and `ddl-auto=none`.

## Recommended procedure

1. Obtain a read-only schema-only `pg_dump` or catalog export and migration ledger from the Neon owner; do not infer schema from JPA.
2. Compare names/types/constraints and exact migration preconditions; check row duplicates/orphans and identity sequence state.
3. Rehearse each needed migration on a staging clone with representative data and backups. Record row counts and verify all original IDs/data remain.
4. Prefer new corrective migrations over editing historical scripts, particularly SOS responder ID types. Make one-shot scripts explicitly ledgered; do not rerun blindly.
5. Apply approved scripts manually in a controlled transaction where supported, one version at a time, with checksums and post-run catalog validation.
6. Keep production Hibernate at `none` (or later `validate` after full verification); never rely on `update` to repair schema.

No Neon schema export was available during this audit, so this report does not claim any specific Neon table is missing or present.
