# SOS, chat and shared gallery frontend contract

All REST routes require `Authorization: Bearer <JWT>` from the existing login flow. Trip scoped access requires approved membership. Errors generally use `{ "message": "..." }`; expected status codes are 400 invalid input, 401 missing/invalid JWT, 403 membership or permission denied, and 404 missing trip/resource. The application exception handler can return 500 for unexpected failures.

## SOS

Existing trigger contract remains `POST /api/sos` with `{ "tripId": 8, "latitude": 38.2, "longitude": 72.1, "locationName": "Near Key" }`; successful response remains `200 "SOS Sent"`. It broadcasts the existing payload to `/topic/sos/8`.

`GET /api/sos/trip/{tripId}?status=ACTIVE|ACKNOWLEDGED|RESOLVED` returns newest first. `GET /api/sos/{id}` returns detail. `POST /api/sos/{id}/acknowledge` and `POST /api/sos/{id}/resolve` have no body and return the updated alert. `GET /api/sos/{id}/history` returns status events oldest first. Any approved member can use these endpoints.

Alert response example: `{ "id":31,"tripId":8,"status":"ACKNOWLEDGED","createdAt":"2026-12-19T10:00:00","latitude":38.2,"longitude":72.1,"locationName":"Near Key","reporter":{"userId":3,"name":"A"},"acknowledgedBy":{"userId":4,"name":"B"},"acknowledgedAt":"2026-12-19T10:03:00","resolvedBy":{},"resolvedAt":"" }`. History event: `{ "id":2,"previousStatus":"ACTIVE","status":"ACKNOWLEDGED","actor":{"userId":4,"name":"B"},"createdAt":"2026-12-19T10:03:00" }`. Resolving an alert transitions status to `RESOLVED`; acknowledging an already resolved alert returns 409.

## Trip group chat

`GET /api/trips/{tripId}/chat/messages?page=0&size=50` returns persisted history, newest-first: `{ "messages":[{"id":1,"tripId":8,"sender":{"userId":3,"name":"A"},"content":"At the campsite","createdAt":"2026-12-19T10:00:00"}],"page":0,"size":50,"totalElements":1,"totalPages":1 }`. Valid page >= 0; size 1–100. Empty or >2000 character messages return 400. The user ID is never supplied by the client.

Connect to existing SockJS endpoint `/ws` using STOMP. On STOMP CONNECT include native header `Authorization: Bearer <JWT>`. Subscribe to `/topic/chat/{tripId}`. Publish a STOMP SEND frame to `/app/chat/{tripId}/send` with JSON body `{ "content":"At the campsite" }`. Server persists before publishing; subscribers receive the same message object as above. On reconnect, call the REST history route, then resume topic subscription. Only approved trip members can subscribe or send. Client SEND to any `/topic/**` destination is denied.

## Shared gallery

`POST /api/trips/{tripId}/gallery` uses `multipart/form-data` field `file`, with JPEG, PNG, or WebP bytes, max 10 MiB. Success is 201: `{ "id":12,"tripId":8,"uploader":{"userId":3,"name":"A"},"imageUrl":"/api/gallery/photos/12/image","contentType":"image/jpeg","size":82731,"uploadedAt":"2026-12-19T10:00:00" }`.

`GET /api/trips/{tripId}/gallery?page=0&size=50` returns `{ "photos":[...same photo objects...],"page":0,"size":50,"totalElements":1 }`. Image access is authenticated: `GET /api/gallery/photos/{photoId}/image` returns image bytes with detected `Content-Type` and `Cache-Control: no-store`; use the bearer token (e.g. fetch with Authorization header), not a public `<img src>` URL unless the client can attach the token. `DELETE /api/gallery/photos/{photoId}` returns 204. Uploader or approved trip admin can delete. Files are UUID-named under `tripsync.gallery.directory` (default `gallery-uploads`); configure a persistent private directory/volume and backup policy.

## Security and runtime notes

WebSocket allowed origins use existing `FRONTEND_URL`. Existing JWT and approved-member access checks are reused. SOS, GPS and chat topics remain distinct. `BACKEND_URL` remains relevant to existing public profile upload paths; it is not used for private gallery images.

The existing `spring.jpa.hibernate.ddl-auto=update` was not changed. Adding JPA entities can cause Hibernate to issue schema updates at application startup, which bypasses the manual migration review process. To keep schema changes controlled, deployments must run with schema auto-update disabled (for example, an explicitly approved `ddl-auto=none` deployment setting) and apply the reviewed SQL migration through the normal DBA-controlled process. This was not changed here per instruction. The migration assumes existing `trip.id` is BIGINT, `users.id` is INTEGER, and `sos_alerts.id` is BIGINT; verify these in the target PostgreSQL schema before applying. Foreign keys are RESTRICT to preserve referenced history, with trip/date and alert/time indexes and image/content constraints.

## Verification caveat

Compile status is verified separately. Service-level integration behavior and gallery file handling still require the focused automated tests described in the implementation review.
