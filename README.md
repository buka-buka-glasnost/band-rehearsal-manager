# Band Rehearsal Manager

A web app for groups that rehearse: bands, folk ensembles, choirs and orchestras. The leader schedules rehearsals and records who showed up; the members see everything in one place.

The project is a Spring Boot REST API secured with JWT plus a Next.js front end, organised as one repository with two parts:

```
band-rehearsal-manager/
├── backend/     Spring Boot 4 REST API (Java 21, Spring Security, JPA, MySQL)
├── frontend/    Next.js 16 / React 19 client
├── docs/        Postman collection and screenshots
└── docker-compose.yml
```

Built as the final project for the *Internet Software Architectures* course at Singidunum University.

![The home page shows the next rehearsal as a gig flyer](docs/screenshots/home.png)

## Features

- **Private groups**: anyone can create a group and becomes its leader. Only its members can see it, and one person can be in several groups.
- **Invite links**: the leader sends one link to everyone. People pick their name from the list or add themselves. A link works for 7 days and can be replaced or turned off.
- **Members without an account**: attendance can be recorded for people who never sign up, and they can claim their name later. The history of former members is kept.
- **Next rehearsal on the home page**, across all of your groups.
- **JWT authentication** with short-lived access tokens and long-lived refresh tokens.
- **Automatic token refresh**: when the access token expires, the client renews it in the background and repeats the failed request, so the user is never interrupted.
- **Rights per group**: members can read, leaders can also change. The API enforces the rules and the UI hides what a member cannot do. A group always keeps at least one leader.
- **Refresh token rotation with reuse detection**: every refresh token works once. Presenting a used token again revokes all of that user's sessions.
- **Consistent errors**: every error is an [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) *problem details* JSON with the right status (400, 401, 403, 404, 409), including per-field validation messages.
- **Integration tests** for the auth flow, group privacy, invites and the database migrations, running against an in-memory H2 database.
- **A risograph-zine look**: two inks printed slightly out of register, notes in marker, the next rehearsal set like a gig flyer. Works on phones and in dark mode.

| Leader | Member | Phone, dark mode |
|---|---|---|
| ![The members page with the invite link, as a leader](docs/screenshots/members-leader.png) | ![The rehearsals of the same group, as a member](docs/screenshots/rehearsals-member.png) | ![The home page on a phone in dark mode](docs/screenshots/home-mobile-dark.png) |

## Tech stack

| Layer | Technology |
|---|---|
| API | Java 21, Spring Boot 4.1 (Web MVC, Data JPA, Validation, Security), jjwt 0.12 |
| Database | MySQL / MariaDB (H2 in tests) |
| Client | Next.js 16 (App Router), React 19, Axios |
| Tooling | Gradle, Flyway, GitHub Actions, npm, Docker Compose, Postman |

## Architecture

The API is layered: **Controller → Service → Repository**.

- **Controllers** map HTTP requests, validate bodies with `@Valid` and choose status codes (`201 Created`, `204 No Content`).
- **Services** hold the business rules and return finished DTOs. Every method of a group starts with `GroupAccess.requireMember` or `requireLeader`, and every record is looked up by its id *and* its group, so an id from another group is simply not found.
- **Repositories** are Spring Data JPA interfaces.
- **`GlobalExceptionHandler`** turns exceptions into problem-details responses. The security layer writes 401 in the same format.

### Data model

```mermaid
erDiagram
    MUSIC_GROUPS ||--o{ GROUP_MEMBERS : "has"
    MUSIC_GROUPS ||--o{ GROUP_ROOMS : "has"
    MUSIC_GROUPS ||--o{ GROUP_REHEARSALS : "has"
    MUSIC_GROUPS ||--o| GROUP_INVITES : "has"
    GROUP_ROOMS ||--o{ GROUP_REHEARSALS : "hosts"
    GROUP_REHEARSALS ||--o{ GROUP_ATTENDANCES : "records"
    GROUP_MEMBERS ||--o{ GROUP_ATTENDANCES : "has"
    USERS |o--o{ GROUP_MEMBERS : "is"
    USERS ||--o{ REFRESH_TOKENS : "owns"
```

A **member** is a person in one group. The link to a `users` account is optional, and the role (`LEADER` or `MEMBER`) belongs to the membership, not to the account.

## Authentication and authorization

```mermaid
sequenceDiagram
    participant C as Client (axios)
    participant A as API
    C->>A: POST /auth/login {username, password}
    A-->>C: 200 {accessToken (JWT, 15 min), refreshToken (7 days)}
    C->>A: GET /groups + Authorization: Bearer <access token>
    A-->>C: 200 [...]
    Note over C,A: 15 minutes later
    C->>A: GET /groups (expired token)
    A-->>C: 401 "Access token has expired"
    C->>A: POST /auth/refresh {refreshToken}
    A-->>C: 200 new access + refresh token (the old refresh token is revoked)
    C->>A: GET /groups (new token, repeated automatically)
    A-->>C: 200 [...]
```

**Access token**: a JWT signed with HMAC-SHA512. It carries the username (`sub`) and the issue and expiry times. `JwtAuthenticationFilter` checks the signature and expiry on every request and loads the user. The token holds no rights: those are read from the database for every request, so removing someone from a group takes effect immediately. It also turns off the group's invite link.

**Refresh token**: 256 random bits, not a JWT. The database stores only its SHA-256 hash with an expiry date and a `revoked` flag. `/auth/refresh` revokes the token it receives and returns a new pair. If a revoked token is used again, it was probably copied, so all of that user's refresh tokens are revoked.

**Rights**:

| Request | Who |
|---|---|
| `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` | everyone |
| creating a group, opening an invite link | any logged-in user |
| reading anything in a group, leaving it | its members |
| changing anything in a group, its invite link | its leaders |

Someone who is not a member gets 404 for the whole group, the same as for a group that does not exist. A member who tries to change something gets 403.

On first start the app creates two demo accounts and a demo group if there are no groups yet: **admin / admin123** leads the group and **user / user123** is a member of it. There are no global administrators.

**Client side** (`frontend/src/lib/api.js`): one Axios instance adds the access token to every request. On a 401 it calls `/auth/refresh` once and repeats the request. Requests that fail at the same time wait for that one refresh call instead of each starting their own. If the refresh token is rejected, the session ends and the login page explains why.

## API

| Method | Path | Who | Success |
|---|---|---|---|
| GET, POST | `/groups` | any user | 200 own groups, 201 |
| GET | `/groups/{g}` | member | 200 |
| PUT, DELETE | `/groups/{g}` | leader | 200, or 204 (409 while it has rehearsals) |
| POST | `/groups/{g}/leave` | member | 204, or 409 for the last leader |
| GET | `/groups/{g}/members`, `/rooms`, `/rehearsals`, `/attendances` | member | 200 |
| POST | the same lists | leader | 201 |
| PUT, DELETE | the same lists + `/{id}` | leader | 200, or 204 (409 if still in use) |
| PUT | `/groups/{g}/members/{id}/role` | leader | 200 |
| POST | `/groups/{g}/members/{id}/unlink`, `/restore` | leader | 200 |
| GET, POST, DELETE | `/groups/{g}/invite` | leader | 200, or 204 when there is no link |
| GET | `/invites/{token}` | any user | 200, or 404 when it no longer works |
| POST | `/invites/{token}/join` | any user | 200, or 409 if the name is already claimed |
| GET | `/my/upcoming-rehearsals?from=YYYY-MM-DD` | any user | 200 |

| Method | Path | Body | Success |
|---|---|---|---|
| POST | `/auth/register` | `{username, password}` | 201 + tokens |
| POST | `/auth/login` | `{username, password}` | 200 + tokens |
| POST | `/auth/refresh` | `{refreshToken}` | 200 + new tokens |
| POST | `/auth/logout` | `{refreshToken}` | 204 |
| GET | `/auth/me` | none | 200 `{username}` |

Related entities are sent by id only, for example:

```json
POST /groups/1/rehearsals
{ "date": "2026-11-20", "durationMinutes": 120, "roomId": 3 }
```

Errors look like this:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/groups",
  "errors": { "name": "Name is required" }
}
```

The full collection with saved example responses is in [`docs/postman`](docs/postman). Import it into Postman: the *Log in* request stores both tokens in collection variables, and every other request uses them.

## Running it

### With Docker

```bash
docker compose up --build
```

This starts MySQL, the API on <http://localhost:8080> and the app on <http://localhost:3000>.

### Without Docker

Requirements: Java 21, Node.js 20+, and MySQL or MariaDB (XAMPP works).

1. Start the database server. The API creates the `band_manager` database, its tables and a demo group on its first start.
2. Start the API (adjust the database credentials in `backend/src/main/resources/application.properties` if needed):
   ```bash
   cd backend
   ./gradlew bootRun        # Windows: .\gradlew bootRun
   ```
3. Start the client:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
4. Open <http://localhost:3000> and log in as **admin / admin123** or **user / user123**.

### Tests

```bash
cd backend
./gradlew test             # Windows: .\gradlew test

cd ../frontend
npm test
```

The API tests use an in-memory H2 database, so MySQL does not need to be running. On every push to `main` and every pull request, [GitHub Actions](.github/workflows/ci.yml) runs them on both H2 and MySQL 8.4 and builds the client.

### Database migrations

[Flyway](https://documentation.red-gate.com/flyway) owns the schema. On startup the API applies any new script from `backend/src/main/resources/db/migration`, then Hibernate checks that the tables match the entities.

- **To change the schema**, add the next script, for example `V4__add_start_time.sql`. Never edit a script that has already run: Flyway will refuse to start.
- **An empty database** gets all its tables on the first start.
- **A database from before Flyway** is adopted automatically and keeps its data. Back it up first anyway.
- **A database from before groups** is converted by `V2`: every band becomes a group with its musicians, rooms, rehearsals and attendance, led by the former admins. The old tables stay untouched as a safety net.

### Configuration

| Setting | Environment variable | Default |
|---|---|---|
| Database URL | `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/band_manager` |
| Database user / password | `SPRING_DATASOURCE_USERNAME` / `_PASSWORD` | `root` / empty |
| JWT signing key (Base64, ≥ 32 bytes) | `APP_JWT_SECRET` | development key |
| Access token lifetime | `APP_JWT_ACCESSTOKENTTL` | `15m` |
| Refresh token lifetime | `APP_JWT_REFRESHTOKENTTL` | `7d` |
| Allowed front-end origins | `APP_CORS_ALLOWEDORIGINS` | `http://localhost:3000` |
| Create demo accounts and group | `APP_SEED_ENABLED` | `true` |
| API port | `PORT` | `8080` |
| API address used by the client | `NEXT_PUBLIC_API_URL` | `http://localhost:8080` |

To watch the automatic refresh happen, start the API with a short access token lifetime, for example `APP_JWT_ACCESSTOKENTTL=30s` (PowerShell: `$env:APP_JWT_ACCESSTOKENTTL="30s"`). Then open the browser's Network tab and wait 30 seconds between clicks.

## Deployment

The live demo runs on three free tiers:

| Part | Host | Notes |
|---|---|---|
| Database | [Aiven for MySQL](https://aiven.io/free-tier) | The API creates the tables on its first start. Connect with `?sslMode=REQUIRED`. |
| API | [Render](https://render.com) | Built from `backend/Dockerfile`. [`render.yaml`](render.yaml) describes the service and generates the JWT key. |
| Client | [Vercel](https://vercel.com) | Root directory `frontend`, with `NEXT_PUBLIC_API_URL` set to the Render address. |

Free Render services sleep after 15 minutes without traffic, so the first request after a break takes about a minute.

## Security notes

- The JWT key and the demo passwords in `application.properties` are for local development. Set `APP_JWT_SECRET` and turn off `APP_SEED_ENABLED` anywhere else.
- The client keeps both tokens in `localStorage`. That is simple, but any script running on the page could read them. A production setup would keep the refresh token in an `HttpOnly`, `Secure`, `SameSite` cookie.
- CSRF protection is disabled on purpose: the API uses no cookies or server sessions, and every request carries its token in a header.
