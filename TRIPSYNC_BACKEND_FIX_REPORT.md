# TripSync Backend Production Fix Report

Date: 2026-12-19  
Scope: source/configuration fixes and deployment preparation only. No Neon connection, SQL execution, push, or deployment was performed.

## Completed changes

1. `src/main/resources/application.properties`
   - Preserved existing variable names and local PostgreSQL defaults.
   - Added configurable profile and gallery storage paths (`TRIPSYNC_PROFILE_UPLOAD_DIRECTORY`, `TRIPSYNC_GALLERY_UPLOAD_DIRECTORY`) and multipart request limits of 10 MB.
   - Existing default Hibernate mode remains `update` for local development as requested.
2. `src/main/resources/application-prod.properties` (new)
   - Added a production profile with required `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `DB_PASSWORD`; driver and timezone keep defaults.
   - Production Hibernate defaults to `none`, preventing startup schema mutation. `SPRING_JPA_HIBERNATE_DDL_AUTO` remains an explicit override.
   - **Render must set `SPRING_PROFILES_ACTIVE=prod`** for this file to apply. This does not switch to `validate`; use `none` until migrations are applied and verified.
3. `src/main/java/org/project/spiti_valley/auth/config/CorsConfig.java`
   - REST CORS now uses the comma-separated `FRONTEND_URL` origins instead of a hard-coded list. Wildcard origins are not enabled.
4. `src/main/java/org/project/spiti_valley/auth/service/ProfileService.java` and `src/main/java/org/project/spiti_valley/auth/config/WebConfig.java`
   - Made the existing profile upload directory configurable while preserving `/uploads/**` media URL paths.

No existing API routes, JWT flow, role checks, entity relationships, or table data were intentionally removed.

## Build verification

Command: `mvnw.cmd -DskipTests package`  
Result: **BUILD SUCCESS**. Java compilation and Spring Boot JAR packaging completed. Tests were skipped. The application was not started, so database connectivity, Hibernate runtime mappings against Neon, Render startup, CORS preflight from the deployed frontend, and SockJS through Render were not tested.

## Required Render environment

Set these in Render; never place secret values in source or logs:

- `SPRING_PROFILES_ACTIVE=prod` — required to select production-safe config.
- `SPRING_DATASOURCE_URL` — Neon JDBC URL with provider-required TLS options.
- `SPRING_DATASOURCE_USERNAME`.
- `DB_PASSWORD` — current application variable name; `SPRING_DATASOURCE_PASSWORD` is not currently consumed.
- `SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.postgresql.Driver` (optional default exists).
- `SPRING_JPA_HIBERNATE_DDL_AUTO=none` until schema changes are applied and checked; later use `validate` only after explicit schema verification.
- `JWT_SECRET` — strong random HMAC key of sufficient length.
- `FRONTEND_URL` — exact origin(s), comma-separated. Used by REST CORS and WebSocket endpoint.
- `APP_TIME_ZONE=Asia/Kolkata` if appropriate for business rules.
- `BACKEND_URL=https://spiti-backend.onrender.com` for generated profile image links.
- `TRIPSYNC_PROFILE_UPLOAD_DIRECTORY` and `TRIPSYNC_GALLERY_UPLOAD_DIRECTORY` — paths on a mounted persistent disk if retaining local storage.
- Render provides `PORT`; the app uses `${PORT:8080}`.

The production profile fails fast when the required DB variables are missing. This is intentionally different from local defaults.

## Security, CORS and WebSocket

REST CORS now follows exact configured origins. Keep the Vercel production origin and any required preview origin explicitly listed; do not use `*` with credentials. The existing authentication setup remains stateless JWT with register/login permitted, other API routes authenticated, platform admin route rules retained, and trip authorization in services.

The existing WebSocket endpoint remains `/ws` with SockJS and STOMP. `WebSocketConfig` continues using `FRONTEND_URL` for allowed origins and checks JWT on STOMP CONNECT. Existing GPS/SOS destinations and trip subscription authorization were not changed in this task. Render must support WebSocket upgrade and SockJS fallback. Browser validation remains a deployment smoke-test item.

## Database and migration status

No actual Neon schema was available or queried. Therefore this work cannot safely claim which tables or columns are missing. Existing additive SQL files remain under `database/migrations`; no SQL was executed and no migration was generated here because the target schema and applied-version ledger are unknown. Specifically:

- `20261216_allow_inactive_trip_status.sql`
- `20261217_sos_lifecycle.sql`
- `20261218_trip_itinerary_model.sql`
- `20261219_trip_expenses_and_settlements.sql`
- `20261220_chat_gallery_sos_audit.sql`

Before applying anything, obtain a read-only Neon schema export and applied-migration record. Compare every table, column, type, default, FK, index, check, and unique constraint. Review the older SOS lifecycle migration: its responder ID fields are BIGINT but `User.id` is Java `int` (expected PostgreSQL INTEGER). Do not edit an already-applied migration in place; prepare a new guarded correction only after catalog inspection confirms it is needed and safe. Verify `users.id` sequence/default and `traveller` trip/user uniqueness too.

Manual migration sequence: backup/export first; test scripts against a staging clone containing representative data; record version/checksum and execution; apply approved scripts one at a time through the DBA/release process; inspect schema and sequence state; start production with `ddl-auto=none`; only consider `validate` after full comparison. No migration runner was added.

## File storage and Render

Existing profile URLs remain `/uploads/{filename}` and publicly readable. Profile storage now supports a configurable directory but still depends on local disk. Gallery content uses its private authenticated image endpoint and its own directory; do not expose it through the public static handler. Render's normal filesystem is ephemeral unless persistent storage is provisioned. Configure a persistent disk and paths above, retain a single instance unless storage is shared, and establish backups. If moving to object storage, approve that design separately; no paid dependency was added.

## Remaining blockers and manual actions

**Deployment blockers:** Neon schema/application compatibility remains unknown; migrations are unapplied/unverified; production profile/environment must be configured; persistent storage must be provisioned if uploads must survive restarts; deployed browser/SockJS/CORS and DB TLS/pooling have not been smoke tested. Do not deploy until these are addressed.

**Requires manual approval/operations:** Neon schema export and comparison; deciding/applying migrations; provisioning persistent disk; setting Render variables; later choosing `validate`; any correction for SOS user-ID column types; backup and rollback planning.

## Deployment checklist

- [ ] Capture Neon schema and migration ledger without modifying data.
- [ ] Review the five SQL files against Neon, including SOS key types and existing constraints.
- [ ] Test migrations on a staging clone and verify data preservation.
- [ ] Configure `SPRING_PROFILES_ACTIVE=prod` and all required Render variables/secrets.
- [ ] Provision persistent profile/gallery storage and verify mounted paths/permissions/backups.
- [ ] Confirm exact Vercel origins in `FRONTEND_URL`; test REST CORS and SockJS/WSS from browser.
- [ ] Apply approved SQL manually and verify the resulting schema.
- [ ] Keep `SPRING_JPA_HIBERNATE_DDL_AUTO=none` until schema verification; use `validate` only by explicit decision.
- [ ] Run isolated tests and production smoke tests without destructive data setup.
- [ ] Deploy through the normal approved Render release procedure; monitor application and Neon connections.

## Important limitations

The package build verifies compile/package only. It does not prove Neon connection, database schema completeness, runtime entity compatibility, file persistence, security behavior under the Render proxy, or production health. No deployment, push, database operation, or SQL migration was performed.
