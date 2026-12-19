# Trip expense API

All routes require the existing JWT bearer token. `{tripId}` is the existing trip primary key. Every route is scoped to that trip and requires approved membership; platform admins retain the existing `TripAccessService` access model. Trip admins can read trip data but cannot act as another traveller. Currency values are JSON numbers with at most two decimal places; the server uses `BigDecimal`.

## Categories, members, expenses

`GET /api/trips/{tripId}/expense-categories` returns `{ "id": "FOOD", "name": "Food" }` entries. IDs accepted in create/update requests are `TRANSPORT_TRAVELLING`, `FOOD`, `STAY_ACCOMMODATION`, `ACTIVITIES`, `SHOPPING`, and `OTHERS_MISCELLANEOUS`.

`GET /api/trips/{tripId}/expense-members` returns approved split candidates: `[{"userId":12,"name":"Alex","role":"TRAVELLER"}]`.

`POST /api/trips/{tripId}/expenses` and `PUT /api/trips/{tripId}/expenses/{expenseId}` use this body (share participants must be explicit; creator and payer can differ):

```json
{
  "title":"Dinner at Manali", "amount":1200.00, "category":"FOOD",
  "paidByUserId":12, "expenseDate":"2026-12-19", "description":"Optional",
  "receiptUrl":null, "splitMethod":"EQUAL",
  "shares":[{"userId":12},{"userId":15}]
}
```

For `RATIO`, each share uses `{"userId":12,"ratio":2}` (all selected members need positive ratios). For `CUSTOM`, use `{"userId":12,"amount":650.00}`; amounts must sum exactly to the total. Equal shares allocate leftover paise by ascending user ID. Ratio shares use largest remainder with user ID as the tie-breaker. Successful create returns 201 and update returns 200; response shape:

```json
{
  "id":41,"tripId":7,"title":"Dinner at Manali","amount":1200.00,
  "category":"FOOD","categoryName":"Food",
  "createdBy":{"userId":10,"name":"Sam"},"paidBy":{"userId":12,"name":"Alex"},
  "expenseDate":"2026-12-19","description":"Optional","receiptUrl":"",
  "splitMethod":"EQUAL","createdAt":"2026-12-19T12:00:00","updatedAt":"2026-12-19T12:00:00",
  "shares":[{"userId":12,"name":"Alex","amount":600.00,"ratio":0},{"userId":15,"name":"Lee","amount":600.00,"ratio":0}]
}
```

`GET /api/trips/{tripId}/expenses` returns the same response objects as an array. `GET /api/trips/{tripId}/expenses/{expenseId}` returns one. `DELETE` that path returns 204. Only the creator may edit/delete. Any pending or confirmed settlement history blocks deletion; any confirmed settlement in the trip blocks edits. Edits and deletions write a before-image to `expense_audit`.

## Summary and analytics

`GET /api/trips/{tripId}/expenses/summary/me` gives the caller's contribution:

```json
{"tripId":7,"userId":12,"totalPaid":1200.00,"totalShareOwed":600.00,"netBalance":600.00,"signConvention":"positive means others owe you; negative means you owe others"}
```

`GET /api/trips/{tripId}/expenses/summary` aggregates actual expense totals (not shares):

```json
{"tripId":7,"totalSpent":1200.00,"categories":[{"categoryId":"FOOD","categoryName":"Food","totalAmount":1200.00,"percentage":100.00}]}
```

All predefined categories are returned, including zero totals. `GET /api/trips/{tripId}/balances` returns member totals and settlement history; `netBalance > 0` means the trip owes that member and `< 0` means they owe the trip. Confirmed settlements add to the sender's net and subtract from receiver's net exactly once. Suggestions are advisory only.

## Settlements

`POST /api/trips/{tripId}/settlements` records a pending transfer. Request:

```json
{"receiverUserId":12,"amount":250.00,"paymentDate":"2026-12-19","paymentMethod":"UPI","referenceNote":"Optional reference"}
```

Sender is always the authenticated traveller. Methods: `CASH`, `UPI`, `BANK_TRANSFER`, `OTHER`. A 201 response is the settlement object, including status `PENDING`. Only its receiver can decide:

* `POST /api/trips/{tripId}/settlements/{settlementId}/confirm`
* `POST /api/trips/{tripId}/settlements/{settlementId}/reject`

Decision body is optional; when supplied it is `{"note":"Optional decision note"}`. Both return the updated settlement object; rejected and pending records remain in history. `GET /api/trips/{tripId}/settlements` returns history ordered newest first.

## Errors and constraints

Errors retain the application's `{ "message": "..." }` envelope. Expected statuses: 400 invalid input, split or membership participant; 401 missing/invalid token; 403 non-member, non-creator edit/delete, or non-receiver settlement decision; 404 unknown trip/expense/settlement; 409 protected financial edit/deletion or repeated settlement decision; 500 unexpected server error. API/service validation requires positive expense/settlement totals, non-negative custom shares, an exact share total, distinct settlement parties, and approved membership for payer, sender, receiver, and each participant.

## Local run

Apply `database/migrations/20261219_trip_expenses_and_settlements.sql` manually to the local development database after reviewing it. The project uses `spring.jpa.hibernate.ddl-auto=none`; the migration is never executed by the application. Run with Java 17 and Maven, set `JWT_SECRET` as the existing JWT configuration requires, and start with `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`). The existing local database URL remains controlled by the existing `application.properties`.
