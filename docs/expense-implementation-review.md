# TripSync Expense Backend — Implementation Review

Date: 2026-12-19

## Scope

This review covers the newly added trip expense, expense share, audit, and settlement backend. It was implemented within the existing Spring Boot/JPA application using the existing `Trip`, `User`, `Traveller`, JWT authentication, and `TripAccessService` authorization model. No migration was applied and no production configuration was changed.

## Changes

- Added `Expense`, `ExpenseShare`, `Settlement`, and `ExpenseAudit` entities with repositories.
- Added the six predefined expense categories and equal, ratio, and custom split methods.
- Added trip-scoped endpoints for categories, approved split members, expenses, analytics, personal summaries, balances, suggestions, and settlement history/decisions.
- Added approved membership checks for trip access, payers, split participants, and settlement participants. Expense edits and deletions are creator-only. Settlement decisions are receiver-only.
- Added integer-paise split calculations using `BigDecimal`, deterministic rounding, a review-only additive SQL migration, API documentation, and split calculator tests.

## Verification

- `mvnw.cmd -DskipTests compile`: passed.
- `mvnw.cmd test`: passed; 31 tests, 0 failures, 0 errors.
- The tests exercised equal split rounding, ratio allocation, custom split equality, invalid totals, and duplicate participants. Existing project tests also passed.
- The SQL migration was not run. Database changes require manual review and application.

## Review notes and limitations

1. **Add service-level tests.** The new tests cover the pure split calculator. Add tests for trip membership, creator-only edits/deletes, settlement receiver authorization, settlement state transitions, pending settlement reservations, balance calculations, and cross-trip access.
2. **Expense audit snapshot format.** Audit snapshots are currently compact text, not structured JSON, and omit some optional fields such as description and receipt URL. Consider a versioned structured snapshot if audit data will be used for formal reconciliation.
3. **Expense deletion and settlement safeguards are trip-wide.** Any pending/confirmed settlement blocks deletion of any expense in the trip, and any confirmed settlement blocks editing any expense in the trip. This is intentionally conservative; a future workflow could associate settlements with specific balance snapshots or add an explicit adjustment/reversal process.
4. **Notifications are not included.** Inspection found no reusable notification subsystem in the project.
5. **Receipt handling.** The API stores an optional receipt URL; it does not add an upload endpoint or file validation/storage flow.
6. **Schema compatibility.** Review the migration's references to existing `trip(id)` and `users(id)` types/names against the target database before applying. The migration adds a deferred database constraint requiring shares to equal the expense total.
7. **Category expansion.** Categories are fixed enum values in this first iteration. Adding categories requires coordinated application and database constraint changes.

## Frontend contract

Use [expense-api.md](expense-api.md) as the exact contract for paths, authorization expectations, request payloads, response shapes, category IDs, split inputs, sign conventions, and expected error statuses.

## Local commands

After manually reviewing and applying `database/migrations/20261219_trip_expenses_and_settlements.sql` to a local development database, set the existing `JWT_SECRET` environment variable and run:

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```
