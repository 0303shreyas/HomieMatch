# System Design — HomieMatch AI

## Overall architecture

A Spring Boot REST + WebSocket backend (Java 17, PostgreSQL, stateless JWT
auth) serves a dependency-free HTML/CSS/vanilla-JS frontend. The two are
fully decoupled over HTTP/WS, so either can be redeployed independently. The
backend is organized by module (config, security, entity, repository, dto,
service, controller, websocket, exception) rather than by feature-flat
folders, so each of the assignment's 12 modules maps to a predictable set of
files. Cross-cutting concerns — JWT auth, global exception handling, CORS,
async execution for email/logging — are centralized in `config/` and
`exception/` so no controller has to reimplement them.

## Database design

PostgreSQL via Spring Data JPA, schema auto-managed by Hibernate. The design
favors a few small, clearly-owned tables over a few large flexible ones: role
data lives on `users`, tenant/owner specifics split into their own profile
tables (only tenants have budgets/move-in dates; only owners+tenants share
`users`). `compatibility_scores` is a cache keyed on `(tenant_id, listing_id)`
holding the score, explanation, category, which engine produced it, and
*version snapshots* of the tenant profile and listing at scoring time — this
is what lets us skip recomputation until something actually changes. Chat
messages hang off `interests` directly rather than a separate conversation
table, since an accepted `Interest` already *is* the tenant/owner/listing
relationship that defines who may talk to whom. Full breakdown and an ER
diagram are in `docs/DATABASE_SCHEMA.md`.

## Authentication flow

Registration hashes passwords with BCrypt (cost 12) and enforces a
uppercase/lowercase/digit/8-char policy at the DTO layer before it ever
reaches the service. Login issues a short-lived signed JWT access token (15
min default) plus an opaque, randomly-generated refresh token whose SHA-256
hash — never the raw value — is persisted in `refresh_tokens` with an
expiry and a revoked flag. `JwtAuthFilter` validates the access token on
every request and rejects disabled/deleted accounts even with a
still-valid token. When an access token expires, the frontend's `api.js`
transparently calls `/auth/refresh`, retries the original request once, and
only forces a re-login if the refresh token itself is invalid or revoked.

## AI compatibility engine, Gemini integration, and fallback strategy

`CompatibilityService` is the single entry point: given a tenant and a
listing, it checks the cache for freshness (via the version snapshots
above), and only if stale or missing does it build the assignment-specified
prompt and call `GeminiClient`. That client asks Gemini for
`responseMimeType: application/json` and validates the result strictly —
score must be an int 0–100, explanation must be non-blank — retrying once on
failure. If Gemini isn't configured, times out, or returns anything that
doesn't pass validation, `CompatibilityService` transparently calls
`RuleBasedScoringEngine` instead: budget match (≤40 pts, tapering as rent
exceeds the tenant's max), location match (≤40, area-level > city-level >
none), and move-in date proximity (≤20, tapering with days apart). Either
path writes to the same `compatibility_scores` row with an `engineUsed` tag,
so the frontend's compatibility meter can show which engine produced a given
score, and every fallback trigger is logged to the activity feed
(`GEMINI_FAILURE` → `RULE_BASED_FALLBACK_TRIGGERED`) for admin visibility.
Full prompt text and worked examples are in `docs/LLM_PROMPT_EXAMPLES.md`.

## WebSocket chat implementation

Chat uses Spring's raw `WebSocketHandler` (no STOMP/SockJS), so the browser
talks to it with the native `WebSocket` API — one dependency, no extra
frontend library. A handshake interceptor authenticates the JWT passed as a
`?token=` query parameter (browsers can't set custom headers during the WS
handshake) and stashes the user's id on the session. Every inbound message
is persisted to `chat_messages` *before* being broadcast, and is rejected if
the underlying interest isn't `ACCEPTED` or the sender isn't a participant —
so chat access is enforced identically whether it's reached over WebSocket
or (in principle) any other transport. A small in-memory session registry
maps user id → live sessions so a message reaches every open tab/device for
both participants; REST endpoints back the conversation list and history for
initial page load and reconnects.

## Notification flow & deployment architecture

Every state change that matters to a user (new interest, accept/reject,
listing filled, new message) writes an in-app `Notification` row
synchronously, then fires an `@Async` email via `EmailService` for the two
cases the assignment calls out: owners get emailed only when the interested
tenant's score exceeds `HIGH_COMPATIBILITY_THRESHOLD` (80 by default);
tenants get emailed on accept/reject. Email failures are caught, logged to
`email_logs`, and never bubble up to fail the triggering request. For
deployment: the backend is a single Spring Boot jar, deployable to
Render/Railway with a managed Postgres add-on and the env vars in
`.env.example`; the frontend is static and deployable to any static host
(Netlify/Vercel/GitHub Pages) pointed at the backend via `HOMIEMATCH_API_BASE`
and `HOMIEMATCH_WS_BASE` globals set in a small inline script per page.
