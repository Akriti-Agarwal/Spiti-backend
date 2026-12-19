# TripSync 2.0 Backend Production Deployment Audit

**Audit type:** read-only source/configuration audit  
**Date:** 2026-12-19  
**Target:** Render service `https://spiti-backend.onrender.com`, Neon PostgreSQL (source code only; neither endpoint was contacted)  
**Build:** `mvnw.cmd -DskipTests package` — **BUILD SUCCESS**. Tests were skipped. The app was not started, SQL was not run, and no database schema was queried.

## Executive assessment

**Production readiness: NOT READY until high/critical items below are resolved and verified against Neon.** Source builds into a Spring Boot executable JAR. However, schema control is unsafe by default (`ddl-auto` defaults to `update`), configuration retains local-development fallbacks, the filesystem upload design is not durable on standard ephemeral hosting, and the actual Neon schema is unavailable for comparison. There are also security and migration consistency concerns requiring review before deployment.

This is a source-level audit, not a live production penetration test or Neon schema certification. The only new artifact created by this audit is this report.

## Findings by severity

### Critical

1. **Hibernate can mutate production schema at startup.** [application.properties](src/main/resources/application.properties) sets `spring.jpa.hibernate.ddl-auto=${SPRING_JPA_HIBERNATE_DDL_AUTO:update}`. If Render omits the variable or configures it as `update`, entity drift can issue DDL against Neon on startup. This conflicts with reviewed migration-only operations and can fail on existing data or produce unreviewed schema changes. Require an explicitly controlled production value such as `validate` (after reviewed migrations) or `none`, and do not rely on the default.
2. **Neon schema status is unknown.** There is no schema dump, migration history table, or connectivity/schema-inspection evidence in the repository. Do not infer that all entity-backed tables/columns exist in Neon. Capture a read-only schema export from the Neon console/authorized DBA and compare before release.

### High

1. **Deployment may lose uploaded files.** [FileStorageService.java](src/main/java/org/project/spiti_valley/auth/service/FileStorageService.java), [ProfileService.java](src/main/java/org/project/spiti_valley/auth/service/ProfileService.java), and `GalleryService` use local filesystem paths (`uploads`, `gallery-uploads` by default). Standard Render service filesystems are ephemeral unless a persistent disk is attached. With multiple instances, local disks are not shared. Attach persistent storage and ensure path, permissions, backup, and instance topology are configured, or adopt a managed object store after separate approval.
2. **Public upload path.** `/uploads/**` is `permitAll` and [WebConfig.java](src/main/java/org/project/spiti_valley/auth/config/WebConfig.java) serves files publicly. This is consistent with public profile images, but must not be used for private gallery objects. Current gallery uses authenticated controller access; verify the deployed artifact contains that code and do not remap gallery storage under public `uploads`.
3. **CORS configuration can disagree with environment.** [CorsConfig.java](src/main/java/org/project/spiti_valley/auth/config/CorsConfig.java) injects `FRONTEND_URL` but the bean uses a fixed three-origin list; changing the environment variable does not update REST CORS. WebSocket origin configuration separately reads the variable. Align both against the actual production frontend origin and test preflight/SockJS in deployment.
4. **Existing database migration has user-ID type inconsistency.** `User.id` is Java `int`, so PostgreSQL should be `INTEGER`; [20261217_sos_lifecycle.sql](database/migrations/20261217_sos_lifecycle.sql) defines `acknowledged_by_id` and `resolved_by_id` as `BIGINT`, while JPA `ManyToOne<User>` targets the integer user key. PostgreSQL may allow FK coercion depending on operator compatibility, but the types are not a sound schema match. Inspect Neon and plan a safe reviewed correction only if constraints/data permit; do not alter an applied migration in place.
5. **No migration runner/history is present.** Migration files are standalone SQL. There is no Flyway/Liquibase dependency or recorded applied-version mechanism. Operationally track checksums and execution in a DBA-controlled release process; ensure migrations are applied once and in order before app startup.

### Medium

1. **Local database fallbacks.** [application.properties](src/main/resources/application.properties) falls back to `jdbc:postgresql://localhost:5432/tripSync_dev`, user `postgres`, empty DB password, and driver default. Missing Render vars can result in confusing connection failures or unintended local fallback. Make all production database settings explicit in Render and validate them at release time.
2. **JWT secret requirements.** `jwt.secret=${JWT_SECRET}` has no default, which is good for avoiding an embedded secret, but startup requires the variable. [JwtService.java](src/main/java/org/project/spiti_valley/auth/security/JwtService.java) uses an HMAC key and will fail for an insufficient key length. Set a long random secret in Render secret storage, never commit it, and plan coordinated rotation (existing JWTs will be invalidated).
3. **`FRONTEND_URL` default is localhost for WebSocket.** [WebSocketConfig.java](src/main/java/org/project/spiti_valley/websocket/WebSocketConfig.java) defaults to `http://localhost:5173`. Set production value(s), comma-separated, matching real browser origins. The CORS bean currently ignores this variable.
4. **`BACKEND_URL` default is localhost.** Profile/file storage returns URLs based on `BACKEND_URL`; set it to the HTTPS production base URL or clients may receive localhost links.
5. **Management and socket paths.** `/ws` is HTTP permitAll by design because STOMP CONNECT validates the JWT. Production must support WebSocket upgrade and SockJS fallback through proxy settings. Do not treat the initial unauthenticated HTTP handshake as authenticated; application destinations/subscriptions must continue enforcing STOMP auth and trip membership.
6. **Password/profile upload validation is uneven.** Profile upload enforces size and checks declared content type, but does not verify file signatures. Existing `FileStorageService` uses original filename material and has no format/size validation. Review traversal and content handling before exposing generic file upload. Set Spring multipart request/file limits as a second layer.
7. **Logging.** Hibernate SQL and schema logger levels default to INFO, SQL display is false, security is INFO. Avoid enabling SQL bind parameter logging in production because values can contain personal data. Add structured operational metrics, health checks and log retention at Render without logging secrets or JWTs.
8. **JWT error handling.** JWT HTTP filter catches common JWT/argument/user-not-found exceptions. Ensure malformed token parse exceptions are always covered by the library's `JwtException`; add rate limiting and account lock/abuse controls at the edge if not supplied elsewhere.
9. **`User` primary key uses `GenerationType.AUTO`.** Hibernate may choose a sequence strategy for PostgreSQL. Confirm the existing `users.id` default/sequence and ownership match the deployed schema; do not reset sequences on existing data.
10. **Trip membership has no source-level database unique constraint shown.** `Traveller` maps the trip/user relation, but no entity uniqueness for `(trip_id,user_id)` is visible. Duplicate memberships could make lookups non-deterministic unless Neon already has a unique constraint. Verify and add a safe unique constraint only after duplicate detection.

### Low

1. [Dockerfile](Dockerfile) uses Maven/TEMURIN 17 and builds with `-DskipTests`; this is a valid compile/package path but does not gate releases on tests. CI should run tests in an isolated environment before building the production image.
2. Project uses Spring Boot `4.1.0`, PostgreSQL driver at runtime, JJWT `0.12.6`, and Java 17. Review dependency vulnerability reports and support lifecycle before production release. No dependency audit was run in this source audit.
3. `server.port=${PORT:8080}` is Render-compatible; retain Render's injected `PORT` and do not hardcode a different listener port.

## Application configuration observed

Relevant current values and environment mappings from `src/main/resources/application.properties` (no secret values reproduced):

| Property | Current source behavior | Production action |
|---|---|---|
| `server.port` | `${PORT:8080}` | Render supplies `PORT`; no extra variable normally needed. |
| `spring.datasource.url` | `${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/tripSync_dev}` | Set `SPRING_DATASOURCE_URL` to Neon pooled/direct JDBC URL as selected. Include SSL parameters required by Neon. |
| `spring.datasource.username` | `${SPRING_DATASOURCE_USERNAME:postgres}` | Set explicitly to Neon role/user. |
| `spring.datasource.password` | `${DB_PASSWORD:}` | `DB_PASSWORD` is the actual variable name. Store it as a Render secret. |
| `spring.datasource.driver-class-name` | `${SPRING_DATASOURCE_DRIVER_CLASS_NAME:org.postgresql.Driver}` | Optional with driver on classpath; set to required checklist value if desired. |
| `spring.jpa.hibernate.ddl-auto` | `${SPRING_JPA_HIBERNATE_DDL_AUTO:update}` | **Must be explicitly overridden** to a reviewed non-mutating mode after migrations. |
| `jwt.secret` | `${JWT_SECRET}` | Required; strong random secret in Render secret store. |
| `jwt.expiration` | fixed `86400000` ms | One day; consider configurable only through reviewed change. |
| `tripsync.application-time-zone` | `${APP_TIME_ZONE:Asia/Kolkata}` | Set `APP_TIME_ZONE=Asia/Kolkata` if this is the intended business zone. |
| `FRONTEND_URL` | WebSocket origin, defaults localhost; CORS bean does not use injected value | Set exact frontend origin(s); fix/configure CORS list separately in a later authorized change. |
| `BACKEND_URL` | file/profile URL default localhost | Set `https://spiti-backend.onrender.com` for profile URLs. |
| `tripsync.gallery.directory` | `gallery-uploads` default | Set to mounted persistent disk path if local gallery storage remains. |
| `tripsync.bootstrap-admin-email` | configured email value in properties | Confirm this account is intended and verified before bootstrap behavior is enabled. |

Checklist requested by operator:

- [ ] `SPRING_DATASOURCE_URL`
- [ ] `SPRING_DATASOURCE_USERNAME`
- [ ] `DB_PASSWORD` (code does **not** read `SPRING_DATASOURCE_PASSWORD`)
- [ ] `SPRING_DATASOURCE_DRIVER_CLASS_NAME`
- [ ] `SPRING_JPA_HIBERNATE_DDL_AUTO` (set explicitly; do not leave `update` default)
- [ ] `JWT_SECRET`
- [ ] `FRONTEND_URL`
- [ ] `APP_TIME_ZONE`
- [ ] `BACKEND_URL`
- [ ] `tripsync.gallery.directory` if gallery is deployed
- [ ] `PORT` is platform-supplied; `tripsync.bootstrap-admin-email` is currently property-configured, not environment-bound.

No active password or secret values are included in this report. Current datasource configuration uses environment placeholders and local fallbacks; production must not rely on those fallbacks.

## Entity-derived expected schema

This section describes what JPA mappings imply, **not what is confirmed to exist in Neon**. Existing base tables must be compared with an authorized Neon schema export. JPA defaults and existing migrations may affect exact SQL types/names.

| Entity / expected table | Key columns and relationships | Constraints/indexes visible in source |
|---|---|---|
| `User` / `users` | `id` integer; profile/auth fields; `global_role` enum string | Email unique at property getter; verify deployed uniqueness and sequence. |
| `Trip` / `trip` | `id` BIGINT; title/destination/date/description/cover/status | Status enum string; existing status migration has check constraint. |
| `Traveller` / `traveller` | integer ID; many-to-one trip and user; joined time, trip role, membership status, location presence fields | No mapped unique constraint for trip/user shown. Verify physical FKs, nullability, and uniqueness. |
| `SosAlert` / `sos_alerts` | BIGINT ID; user relation; trip ID scalar BIGINT; coordinates, location, timestamps/status; acknowledging/resolving user relations | Source has no explicit trip relation FK; lifecycle migration adds columns and trip/date index. |
| `SosStatusEvent` / `sos_status_events` | BIGINT ID; alert FK; prior/new status; actor user FK; event time | alert/time index. Added by `20261220_chat_gallery_sos_audit.sql`. |
| `TripItinerary` / `trip_itinerary` | BIGINT ID; unique non-null trip FK; publication state and timestamps | Unique trip constraint; created/updated timestamps. |
| `Itinerary` / `itinerary` | BIGINT ID; itinerary parent relation; day/order/content fields | Parent/order index and additive columns/FK in itinerary migration. |
| `LocationUpdate` / `location` | BIGINT ID; nullable many-to-one trip/user and coordinate/speed/location/timestamps | Verify physical indexes/FKs; repository provides recent/latest trip queries. |
| `Location` / `location_old` | BIGINT ID; nullable trip/user relations and legacy location fields | Legacy parallel model remains mapped; determine if table is still required before any cleanup. |
| `ExpeditionStatus` / entity default table name | Trip/expedition status relation and fields as mapped in source | Inspect exact mapping file and Neon schema; no base DDL snapshot is present. |
| `Expense` / `trip_expense` | BIGINT ID; trip FK; created_by/paid_by user FKs; amount/category/date/description/receipt/split/timestamps | Trip/date index; shares cascade from expense in JPA. Migration script supplies checks. |
| `ExpenseShare` / `expense_share` | BIGINT ID; expense/user FKs; amount/ratio | Unique expense/user and user index. Migration has FK and checks. |
| `Settlement` / `trip_settlement` | BIGINT ID; trip, sender, receiver FKs; amount/date/method/note/status/timestamps | Trip/status index. Migration has positivity, enum and distinct-party checks. |
| `ExpenseAudit` / `expense_audit` | BIGINT ID; trip/actor FKs; scalar expense ID (no expense FK), action, snapshot, time | Trip/time index; scalar expense key allows audit after expense deletion. |
| `ChatMessage` / `trip_chat_message` | BIGINT ID; trip/sender FKs; content/time | Trip/time index; SQL checks content length. |
| `GalleryPhoto` / `trip_gallery_photo` | BIGINT ID; trip/uploader FKs; unique file key, MIME, size, upload time | Trip/upload index; SQL enforces MIME/size. |

`GlobalRole`, `TripRole`, `MembershipStatus`, status/category/split/payment enums are Java enums, not entities/tables. `DataLoader` and `PlatformAdminBootstrap` can create or seed records at startup; see initialization review below.

## Neon schema comparison status

No Neon credentials were used and no database connection was attempted. Repository contents include additive migration scripts but no canonical schema dump. Consequently, the following remain **unverified**: whether base tables exist; actual column types/defaults/nullability; all deployed FKs/checks/indexes; applied migration versions; user sequence ownership/current sequence value; existing duplicate memberships; old `location_old` usage; and whether SOS lifecycle columns are already applied.

Entity-derived ID assumptions: `Trip.id`, `SosAlert.id`, chat/gallery/expense IDs are `BIGINT`; `User.id` and `Traveller.id` are Java `int` and expected PostgreSQL `INTEGER`. The newer `20261220` migration uses these user/trip/alert types consistently. The older `20261217_sos_lifecycle.sql` uses BIGINT acknowledgement/resolution user columns, inconsistent with `User.id` INTEGER. The existing trip/lifecycle schema may differ due to previously applied migrations; inspect catalog output before changes.

## Database initialization and safe migration plan

- `ddl-auto` defaults to `update`, so Hibernate can create/alter entity tables and columns at startup. This is the most important control to resolve before production.
- No Flyway/Liquibase dependency or automated migration runner is present. SQL scripts are under `database/migrations`; app startup does not execute those files directly.
- Existing migration files: `20261216_allow_inactive_trip_status.sql`, `20261217_sos_lifecycle.sql`, `20261218_trip_itinerary_model.sql`, `20261219_trip_expenses_and_settlements.sql`, `20261220_chat_gallery_sos_audit.sql`.
- `20261216` drops/replaces a named check constraint on `trip`; although tracked as migration, review target constraint existence and data before execution.
- `20261217` uses `ADD COLUMN IF NOT EXISTS` and index-if-not-exists, but its acknowledgement/resolution ID types should be compared with user ID type.
- `20261218` adds itinerary structure/columns and includes guarded FK/unique/check creation; review the whole script against current Neon before applying.
- `20261219` creates expense, share, settlement, audit tables and deferred share-total triggers. `expense_share` uses `ON DELETE CASCADE`; this is an intentional child relationship but audit/history policy should be checked against business rules.
- `20261220` creates chat/gallery/SOS audit tables with restrictive FKs and checks.
- `DataLoader` seeds a trip and itinerary when it determines initial data is absent. `PlatformAdminBootstrap` can ensure a platform admin. These are idempotency-sensitive startup paths; validate predicates, production bootstrap identity, and concurrent startup behavior. Avoid broad seeders on each deploy without a clear one-time/guarded design.

Recommended controlled process: obtain read-only `information_schema`/`pg_catalog` export and backup; compare migration preconditions; run scripts in staging against a Neon-compatible clone; review row counts and constraints; apply one version at a time through DBA/release automation with recorded checksums; validate schema; deploy app with Hibernate `validate` or `none`; monitor startup and application; never reset sequences or recreate tables. This report did not run SQL.

## Security and endpoint review

- [AuthConfiguration.java](src/main/java/org/project/spiti_valley/auth/config/AuthConfiguration.java): stateless sessions, CSRF disabled for token API, register/login and uploads/WebSocket handshake permitAll; `/api/admin/**` and `/api/auth/get` require platform-admin authority; remaining HTTP routes authenticated. Trip-level access is enforced in services for scoped endpoints.
- [JwtService.java](src/main/java/org/project/spiti_valley/auth/security/JwtService.java): signed subject=email token, configured expiry and HMAC key. Require strong secret length/entropy and secret-manager storage.
- [JwtAuthenticationFilter.java](src/main/java/org/project/spiti_valley/auth/security/JwtAuthenticationFilter.java): bearer validation, rejects invalid common JWT errors; no refresh/revocation mechanism is visible in this implementation.
- [CorsConfig.java](src/main/java/org/project/spiti_valley/auth/config/CorsConfig.java): hard-coded localhost and one production origin list; injected `FRONTEND_URL` is not actually used to construct it. Origin drift can break production frontend or leave unwanted origins if this list is edited carelessly.
- [WebSocketConfig.java](src/main/java/org/project/spiti_valley/websocket/WebSocketConfig.java): `/ws` SockJS, STOMP simple broker `/topic`, app prefix `/app`; JWT checked on STOMP CONNECT, approved trip member checked for location/SOS/chat subscriptions and chat SEND. Render/proxy should allow upgrade/fallback and configured origin. Test actual TLS/WSS path from deployed browser.
- `/uploads/**` is publicly readable. Treat profile images as public. Gallery uses authenticated `/api/gallery/photos/{id}/image`; never expose gallery root via static resources.
- SOS trigger requires approved membership and validates coordinate ranges; SOS history/status actions are trip-access scoped. TripAccessService permits platform admin as well as approved membership for approved-member guard; confirm this is intended for all resource reads.

## File storage and Render

Profile storage writes to relative `uploads`; gallery storage defaults to relative `gallery-uploads`. Relative paths resolve under process working directory. On ephemeral Render instances, files can disappear on restart/redeploy; horizontally scaled processes will not share files. If using Render persistent disk, mount it and set `tripsync.gallery.directory` to the mount path; existing profile uploader path is currently hardcoded and would need a separately authorized configurable-path change. Keep gallery files outside public static `uploads`; protect disk access and backups. Profile upload checks declared MIME and size but not signature. Generic `FileStorageService` is less restrictive and includes original filename in generated path; audit callers before use.

## Build and dependency results

Command: `mvnw.cmd -DskipTests package`  
Result: **BUILD SUCCESS**, Spring Boot executable JAR produced at `target/Spiti_valley-0.0.1-SNAPSHOT.jar`. This verifies compilation and packaging only; tests were explicitly skipped and the application was not started. No dependency vulnerability scan or Render deployment simulation was performed.

Dependencies observed: Spring Boot 4.1.0, Java 17, Spring Security, Spring WebMVC, WebSocket, Data JPA, Validation, PostgreSQL JDBC runtime, JJWT 0.12.6, Lombok. H2 is test scope. Dockerfile uses Maven 3.9.9 / Temurin 17 builder and Temurin 17 JRE runtime, runs package with tests skipped, exposes 8080. This is compatible at a basic Java level; confirm Render uses the Dockerfile and supports chosen WebSocket behavior.

## Render environment checklist

Set in Render dashboard; secret values belong in secret configuration, not this report or Git:

- `SPRING_DATASOURCE_URL` — Neon JDBC URL. Consider Neon pooled vs direct endpoint based on workload; ensure `sslmode=require` or provider-recommended SSL options.
- `SPRING_DATASOURCE_USERNAME` — least-privilege application role.
- `DB_PASSWORD` — application property consumes this name. **`SPRING_DATASOURCE_PASSWORD` is not currently consumed.**
- `SPRING_DATASOURCE_DRIVER_CLASS_NAME` — `org.postgresql.Driver` (optional but supported).
- `SPRING_JPA_HIBERNATE_DDL_AUTO` — mandatory explicit non-mutating production mode after schema migration (`validate` or `none` per release policy); code fallback is unsafe `update`.
- `JWT_SECRET` — strong random HMAC key, suitable byte length; no value displayed.
- `FRONTEND_URL` — exact production origin(s), comma-separated for WebSocket. REST CORS currently uses a fixed list, so this variable alone does not configure REST CORS.
- `APP_TIME_ZONE` — normally `Asia/Kolkata` if that is business policy.
- `BACKEND_URL` — `https://spiti-backend.onrender.com` for generated profile URLs.
- `PORT` — Render-provided; app already binds `${PORT:8080}`.
- `tripsync.gallery.directory` — persistent disk mount path when using local gallery file storage.
- `tripsync.bootstrap-admin-email` — currently a source property, not environment-bound; verify or plan an approved configuration change.

Do not print secrets in build logs. Validate startup logs redact JDBC credentials. Do not expose Neon connection strings or JWT signing keys in health/diagnostic endpoints.

## Recommended deployment sequence

1. Freeze changes and obtain an authorized read-only Neon schema/catalog export plus current migration ledger/backups. Do not deploy until schema comparison is complete.
2. Review each unapplied SQL script against that export. In particular inspect legacy SOS user-key types, trip check-constraint state, itinerary preconditions, expense trigger behavior, and generated ID sequences.
3. Test migrations and application on a staging Neon clone with representative existing data and backup/restore rehearsal. Confirm no tests or seeders point at production.
4. Provision Render persistent disk (or approve an object-storage design) and configure private gallery path; configure profile path separately if persistence is required.
5. Set all required environment variables in Render. Explicitly disable Hibernate schema mutation before deploying once schema is migrated. Resolve REST CORS origin mismatch in an authorized code change before production frontend validation.
6. Apply approved migration versions via controlled database operations, recording exact version/checksum and result. This audit did not execute any.
7. Deploy only after staging checks. Verify health, login/JWT, REST CORS, WSS/SockJS, GPS and SOS topics, trip authorization, gallery authenticated access, persistent files, and database pool behavior.
8. Monitor Render logs/metrics and Neon connections. Have rollback plan for application artifact and forward-fix/restore plan for additive schema changes; do not use destructive rollback against populated tables.

## Audit limits

No files other than this report were intentionally edited by the audit. `mvnw package` generated build artifacts under `target`. No production URL, Neon endpoint, SQL, credentials, or deployment operation was contacted or used. Actual Neon table presence/schema compatibility remains unknown until an authorized schema export is provided.
