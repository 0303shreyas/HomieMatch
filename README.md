# HomieMatch AI — Rent & Flatmate Finder

An AI-scored room/flatmate matching platform: owners list rooms, tenants
build a preference profile, and every tenant-listing pair gets a 0–100
compatibility score (Google Gemini, with an automatic rule-based fallback).
Once an owner accepts a tenant's interest request, real-time chat unlocks
over WebSocket, and email notifications fire on the key events.

Built for the "Rent & Flatmate Finder" assignment — see `SYSTEM_DESIGN.md`
for the architecture write-up and `docs/` for detailed reference docs.

## Tech stack

| Layer | Choice | Why |
|---|---|---|
| Backend | Java 17, Spring Boot 3.3 (Web, Security, Data JPA, WebSocket, Mail, Validation) | One framework covers auth, REST, WebSocket and persistence with minimal extra dependencies |
| Database | PostgreSQL | Relational data (users, listings, interests, chat) with strong constraints |
| Auth | JWT (access + opaque refresh token), BCrypt | Stateless, standard, no session store needed |
| AI | Google Gemini REST API via plain `RestClient` | No SDK dependency; falls back to a deterministic rule engine automatically |
| Real-time | Raw Spring `WebSocketHandler` (no STOMP/SockJS) | Browser talks to it with the native `WebSocket` API — zero frontend dependencies |
| Email | `spring-boot-starter-mail` (JavaMailSender) | Works with any free-tier SMTP (e.g. Gmail + App Password) |
| API docs | springdoc-openapi (Swagger UI) | Interactive docs generated from the code, always in sync |
| Frontend | Vanilla HTML / CSS / JavaScript | No build step, no node_modules — matches the "minimal dependencies" submission guideline and is trivial to host anywhere static |

## Folder structure

```
homiematch-ai/
├── README.md                    <- you are here
├── SYSTEM_DESIGN.md              <- architecture write-up (deliverable #4)
├── .gitignore
├── docs/
│   ├── API_DOCUMENTATION.md
│   ├── DATABASE_SCHEMA.md         (ER diagram)
│   └── LLM_PROMPT_EXAMPLES.md
├── backend/
│   ├── pom.xml
│   ├── .env.example
│   └── src/main/
│       ├── java/com/homiematch/
│       │   ├── HomieMatchApplication.java
│       │   ├── config/           <- security, websocket, async, swagger, admin seeder
│       │   ├── security/         <- JWT service/filter, user principal
│       │   ├── entity/           <- 13 JPA entities
│       │   ├── enums/
│       │   ├── repository/       <- Spring Data JPA repositories
│       │   ├── dto/              <- request/response records, grouped by module
│       │   ├── controller/       <- 9 REST controllers
│       │   ├── websocket/        <- chat handler, handshake auth, session registry
│       │   ├── service/          <- business logic, one service per module
│       │   └── exception/        <- custom exceptions + global handler
│       └── resources/application.yml
└── frontend/
    ├── index.html, login.html, register.html
    ├── listings.html, listing-detail.html, post-listing.html
    ├── tenant-dashboard.html, owner-dashboard.html, admin-dashboard.html
    ├── chat.html, profile.html
    ├── css/  (tokens.css, base.css, components.css, pages.css)
    └── js/   (config.js, api.js, utils.js, theme-toggle.js, auth-guard.js,
               + one file per page)
```

## Setup guide

### Prerequisites
- JDK 17+
- Maven 3.9+ (or use your IDE's bundled Maven)
- PostgreSQL 14+ running locally (or a connection string to a hosted instance)
- A modern browser. No Node.js/npm needed for the frontend.

### 1. Database
```sql
CREATE DATABASE homiematch;
```
Tables are created automatically on first run (`ddl-auto=update`) — no
migration scripts to run.

### 2. Backend
```bash
cd backend
cp .env.example .env      # then edit values (see below)
```
Set at least `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET`. Leave
`GEMINI_API_KEY` blank to run entirely on the rule-based scoring engine, or
add a key from Google AI Studio to enable real AI scoring. Leave
`MAIL_ENABLED=false` to skip real email sending (emails are still logged to
the `email_logs` table); set it to `true` with real SMTP credentials to send
for real.

Export the `.env` values as real environment variables (or use an IDE run
configuration / `export $(cat .env | xargs)` on Linux/macOS), then:
```bash
mvn spring-boot:run
```
The API starts on `http://localhost:8080`. Swagger UI:
`http://localhost:8080/swagger-ui.html`.

Setting `ADMIN_EMAIL` and `ADMIN_PASSWORD` seeds one ADMIN account on first
startup (admin accounts can't be created via public registration).

### 3. Frontend
No build step. Serve the `frontend/` folder with any static file server, e.g.:
```bash
cd frontend
python3 -m http.server 5500
# or: npx serve .
```
Open `http://localhost:5500`. If your backend runs somewhere other than
`localhost:8080`, edit the two lines in `frontend/js/config.js` — that's the
only file that needs to change.

Make sure the backend's `ALLOWED_ORIGINS` env var includes whatever origin
you're serving the frontend from (defaults already include
`http://localhost:5500`).

## API docs, DB schema, LLM prompt

- Live interactive API docs: `/swagger-ui.html` on the running backend.
- Static API reference: `docs/API_DOCUMENTATION.md`.
- Database schema + ER diagram: `docs/DATABASE_SCHEMA.md`.
- Exact LLM prompt + worked examples (success and fallback): `docs/LLM_PROMPT_EXAMPLES.md`.

## Deployment guide

**Backend (Render / Railway, or any Java host):**
1. Push this repo; point the platform at the `backend/` folder.
2. Build command: `mvn clean package -DskipTests`; run command:
   `java -jar target/homiematch-backend.jar`.
3. Add a managed PostgreSQL instance and set `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`
   from its connection details, plus the other vars from `.env.example`
   as platform environment variables/secrets.
4. Set `ALLOWED_ORIGINS` to your deployed frontend's URL.

**Frontend (Netlify / Vercel / GitHub Pages, or any static host):**
1. Deploy the `frontend/` folder as a static site (no build command needed).
2. Edit `frontend/js/config.js` to point at your deployed backend's
   `https://.../api` and `wss://.../ws` before deploying (or template it via
   your host's environment substitution if it supports one).

## A note on the interface

The UI follows an architectural-blueprint concept end to end — dimension-line
style compatibility meters, drafting-stencil typography, perforated
"property tag" listing cards, and a Blueprint/Paper theme toggle in place of
a generic dark/light switch — rather than a default admin-template look.
