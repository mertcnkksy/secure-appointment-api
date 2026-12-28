# Secure Appointment API

[![CI](https://github.com/mertcnkksy/secure-appointment-api/actions/workflows/ci.yml/badge.svg)](https://github.com/mertcnkksy/secure-appointment-api/actions/workflows/ci.yml)

A Spring Boot appointment API built to study one question: which vulnerabilities do automated
tools detect, and which ones need hand-written tests?

**Status:** the secure version is complete. The intentionally vulnerable version and the
experiments (Semgrep, ZAP, k6) are in progress. The rules of the experiment were written first, see
the [experiment protocol](docs/deney-protokolu.md) (in Turkish).

## The experiment

```mermaid
flowchart LR
    P[Protocol<br/>written first] --> S[Secure API]
    P --> V[Vulnerable API<br/>11 planted flaws]
    S --> T{Same tools,<br/>same settings}
    V --> T
    T --> A[Semgrep<br/>reads the code]
    T --> B[ZAP<br/>attacks over HTTP]
    T --> C[Hand-written checks]
    A --> R[Detected, missed,<br/>false alarms]
    B --> R
    C --> R
```

## One flaw, two behaviours

Mehmet has a valid account and a valid token. He asks for an appointment that belongs to Ayse.

```mermaid
sequenceDiagram
    actor M as Mehmet
    participant V as Vulnerable API
    participant S as Secure API
    participant D as PostgreSQL
    M->>V: GET /api/appointments/{ayse's id}
    V->>D: where id = ?
    D-->>V: Ayse's appointment
    V-->>M: 200 and Ayse's data
    M->>S: GET /api/appointments/{ayse's id}
    S->>D: where id = ? and owner = mehmet
    D-->>S: no rows
    S-->>M: 404 Not Found
```

Both requests look normal: the token is valid and the URL is correct. This is why object level
authorization flaws are hard to find without knowing who owns what.

## How the secure version is built

```mermaid
flowchart LR
    C[Client] -->|HTTP| L[Login and<br/>registration limits]
    C -->|Bearer token| J[Token check<br/>signature, issuer, expiry]
    J --> Z[Role check<br/>for admin paths]
    Z --> O[Service<br/>owner-scoped queries]
    L --> O
    O -->|limited account<br/>no update or delete| D[(PostgreSQL)]
    F[Flyway migrations] -->|owner account| D
```

## Security controls

| Risk | Control in the secure version |
|---|---|
| API1: Broken object level authorization | Every lookup is scoped to the owner, other users get 404 |
| API2: Broken authentication | Salted PBKDF2 hashes, 15-minute signed tokens, only HS256 accepted |
| API3: Broken object property level authorization | Separate request and response types |
| API4: Unrestricted resource consumption | Page size limit, login and registration limits |
| API5: Broken function level authorization | Admin role, which the application database account cannot grant |
| SQL injection | Parameterized queries and a least-privilege database account |

Risk names follow the OWASP API Security Top 10 (2023).

## Run locally

Requirements: Java 25 and Docker.

```bash
(
  umask 077
  echo "DB_PASSWORD=$(openssl rand -hex 24)" > .env
  echo "APP_DB_PASSWORD=$(openssl rand -hex 24)" >> .env
  echo "JWT_SECRET=$(openssl rand -hex 32)" >> .env
)
docker compose up -d --wait
set -a; source .env; set +a
./mvnw -pl secure-api spring-boot:run
```

The API listens on `127.0.0.1:8080` only. In a second terminal, run the end-to-end checks:

```bash
./scripts/check-api.sh
```

## Tests

```bash
./mvnw test
```

The tests start a temporary PostgreSQL container, so Docker must be running.

## Endpoints

| Method and path | Access |
|---|---|
| `POST /api/users` | Public |
| `POST /api/auth/login` | Public |
| `POST /api/appointments` | Signed-in user |
| `GET /api/appointments?q=&page=&size=` | Signed-in user, own records only |
| `GET /api/appointments/{id}` | Owner only |
| `GET /api/admin/users?page=&size=` | Admin |

## Known limitations

- A token stays valid until it expires, there is no revocation.
- Rate limits are kept in memory and count per address, so they do not stop distributed attacks.
- Database migrations run inside the application, so its process also holds the owner password.
- Registration reveals whether a username is taken.

All data used in this project is synthetic.
