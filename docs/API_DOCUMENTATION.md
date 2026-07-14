# API Documentation

Interactive, always-up-to-date docs are served by springdoc at
**`/swagger-ui.html`** once the backend is running (e.g.
`http://localhost:8080/swagger-ui.html`), with the raw OpenAPI spec at
`/v3/api-docs`. This file is a quick static reference alongside that.

All endpoints are under `http://localhost:8080/api` (or your deployed host).
Authenticated endpoints expect `Authorization: Bearer <accessToken>`.

## Auth (module 1) — public

| Method | Path | Body | Notes |
|---|---|---|---|
| POST | `/auth/register` | `{ fullName, email, password, role, phoneNumber }` | `role` is `TENANT` or `OWNER` only |
| POST | `/auth/login` | `{ email, password }` | Returns access + refresh token |
| POST | `/auth/refresh` | `{ refreshToken }` | Rotates the refresh token |
| POST | `/auth/logout` | `{ refreshToken }` | Revokes the refresh token |

## Profile (module 2) — authenticated

| Method | Path | Notes |
|---|---|---|
| GET | `/profile/me` | Current user's full profile |
| GET | `/profile/{userId}` | Public view of any profile |
| PUT | `/profile/tenant` | Upsert tenant profile fields |
| PUT | `/profile/owner` | Upsert owner profile fields |
| POST | `/profile/photo` | `multipart/form-data`, field `file` |

## Listings (module 3) — OWNER for mutations

| Method | Path | Notes |
|---|---|---|
| POST | `/listings` | Create listing |
| PUT | `/listings/{id}` | Update listing (must be owner) |
| DELETE | `/listings/{id}` | Hard delete (must be owner) |
| POST | `/listings/{id}/images` | `multipart/form-data`, field `files` (multiple) |
| PATCH | `/listings/{id}/status?status=ACTIVE\|FILLED\|ARCHIVED` | Marking FILLED notifies interested tenants |
| GET | `/listings/mine` | Owner's own listings |
| GET | `/listings/{id}/analytics` | Views, interest funnel, avg. compatibility |
| GET | `/listings/{id}` | Detail view; increments view count for tenant viewers |

## Search & discovery (module 4)

| Method | Path | Notes |
|---|---|---|
| GET | `/search/listings` | Public. Query params: `keyword, city, minBudget, maxBudget, roomType, furnishingStatus, gender, availableFrom, sort, page, size`. `sort` is one of `HIGHEST_COMPATIBILITY, LOWEST_RENT, HIGHEST_RENT, NEWEST, OLDEST` |
| POST/DELETE | `/search/saved/{listingId}` | Save / unsave (TENANT) |
| GET | `/search/saved` | Saved listings (TENANT) |
| GET | `/search/recently-viewed` | Recently viewed (TENANT) |

## AI compatibility (module 5)

No standalone controller — scores are computed on demand (cached in
`compatibility_scores`) and returned inline wherever a listing appears to a
tenant: search results, listing detail, and interest review. See
`docs/LLM_PROMPT_EXAMPLES.md`.

## Interests (module 6)

| Method | Path | Notes |
|---|---|---|
| POST | `/interests` | `{ listingId }` — TENANT sends interest |
| POST | `/interests/{id}/withdraw` | TENANT, only while PENDING |
| POST | `/interests/{id}/accept` | OWNER |
| POST | `/interests/{id}/reject` | OWNER |
| GET | `/interests/sent` | TENANT |
| GET | `/interests/received` | OWNER |

## Chat (module 7)

| Method | Path | Notes |
|---|---|---|
| GET | `/chat/conversations` | Accepted interests you're part of |
| GET | `/chat/conversations/{interestId}/messages` | Full history, marks unread as read |
| WS | `/ws/chat?token=<accessToken>` | Native WebSocket. Send `{interestId, content}`, receive `{"type":"message", "message": {...}}` or `{"type":"error", "message": "..."}` |

## Notifications (module 8)

| Method | Path | Notes |
|---|---|---|
| GET | `/notifications` | All notifications, newest first |
| GET | `/notifications/unread-count` | `{ "count": n }` |
| POST | `/notifications/{id}/read` | Mark one read |
| POST | `/notifications/read-all` | Mark all read |

## Dashboards (module 9)

| Method | Path | Notes |
|---|---|---|
| GET | `/dashboard/tenant` | TENANT |
| GET | `/dashboard/owner` | OWNER |
| GET | `/dashboard/admin` | ADMIN |

## Admin (module 10) — ADMIN only

| Method | Path | Notes |
|---|---|---|
| GET | `/admin/users?search=&page=&size=` | Paged, searchable |
| POST | `/admin/users/{id}/disable` \| `/enable` | Toggle account status |
| DELETE | `/admin/users/{id}` | Soft delete |
| GET | `/admin/listings?search=&page=&size=` | Paged, searchable, includes removed |
| DELETE | `/admin/listings/{id}` | Soft delete (moderation) |
| POST | `/admin/listings/{id}/restore` | Restore a removed listing |

## Standard error shape

Every error response (see `GlobalExceptionHandler`) looks like:

```json
{
  "timestamp": "2026-07-13T10:15:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Password must be at least 8 characters...",
  "path": "/api/auth/register",
  "details": ["password: Password must be at least 8 characters..."]
}
```
