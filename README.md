# Configuration Service

A Spring Boot service for managing versioned configuration specifications with rule-based evaluation against request context, timeline-driven version promotion and tombstoning, and ETag-backed HTTP caching.

## Overview

- **Versioned configuration specs**: Each configuration spec holds immutable versions (`ConfigurationVersion`) composed of typed fields (`ConfigurationVersionField`) and conditional rules (`ConfigurationVersionRule`).
- **Rule-based evaluation**: Incoming query parameters and headers are normalized into a `RequestContext` and evaluated against rule trees to produce the resolved JSON payload.
- **Timeline-driven promotion & tombstoning**: Active versions are tracked on an append-only timeline. Promoting a version appends a new timeline entry; tombstoning appends a `NULL` version entry (soft delete) and evicts cached entries.
- **ETag caching**: Public reads compute and return an `ETag` header and honor `If-None-Match` with `304 Not Modified`, backed by a Guava cache (`maximumSize=5000,expireAfterWrite=2m`).

## Architecture

The service follows a hexagonal (ports & adapters) architecture with read/write datasource routing:

```mermaid
flowchart LR
    subgraph In["adapter.in.web"]
        PubCtrl["PublicConfigurationController<br/>/api/v1/config/{name}"]
        IntCtrl["InternalConfigurationController<br/>/api/v1/internal/**"]
        WebSupport["dto/request · dto/response<br/>security (JWT) · logging"]
    end

    subgraph App["application"]
        UseCase["usecases<br/>(commands & queries)"]
        AppModel["model · service"]
        Ports["port<br/>(write/read repo, cache, audit)"]
    end

    subgraph Dom["domain"]
        Agg["aggregates<br/>Configuration · ConfigurationVersion<br/>TimelineEntry · RequestContext"]
        Comp["comparison<br/>ContextValue · SemVer<br/>Composite · Not · Dummy"]
        Exc["exception"]
    end

    subgraph Out["adapter.out"]
        JPA["JPA Persistence<br/>R/W Datasource Routing<br/>(MySQL Writer :3307 / Reader :3306)"]
        Cache["Guava Cache<br/>(ETag & evaluated configs)"]
        Audit["SLF4J Audit Adapter"]
    end

    PubCtrl --> UseCase
    IntCtrl --> UseCase
    WebSupport -.-> IntCtrl
    WebSupport -.-> PubCtrl
    UseCase --> AppModel
    UseCase --> Dom
    UseCase --> Ports
    Ports --> JPA
    Ports --> Cache
    Ports --> Audit
```

## Domain Flows

### 1. Create Version → Promote → Public Evaluate
1. **Create**: `POST /api/v1/internal/configuration-spec` creates a new immutable version with fields and optional rules, returning its `versionId`.
2. **Promote**: `PUT /api/v1/internal/configuration-spec/{name}/current` appends a timeline entry pointing to `versionId` as the active version.
3. **Evaluate**: `GET /api/v1/config/{name}` builds a `RequestContext` from query parameters and headers, evaluates the currently promoted version, and returns the JSON payload with an `ETag`. Subsequent requests sending `If-None-Match` with the matching ETag receive `304 Not Modified`.

### 2. Update Path Value
- `PATCH /api/v1/internal/configuration-spec/{name}` clones the currently promoted version, patches the target `path` with the new `value` for the given `siteCode`, persists the new version, and automatically promotes it on the timeline.

### 3. Tombstone (Soft Delete)
- `DELETE /api/v1/internal/configuration-spec/{name}` appends a `NULL` version entry to the configuration's timeline (preserving full history) and evicts the configuration from the Guava cache.

### 4. Rule Comparisons
Rules evaluate against `RequestContext` using composable comparison nodes:
- `ContextValue` — compares a request context key against an expected value.
- `SemVer` — semantic version comparisons (e.g., client app version constraints).
- `Composite` — logical `AND` / `OR` combinators over child comparisons.
- `Not` — logical negation of a child comparison.
- `Dummy` — always-matching / no-op comparison node.

## API Reference

> **Authentication**: Public endpoints under `/api/v1/config/**` are open. All internal endpoints under `/api/v1/internal/**` require a valid `Authorization: Bearer <token>` JWT. Actor identity fields (`promoter`, `actor`, `creator`) are derived from the authenticated JWT claim configured by `app.security.jwt.principal-claim` (default: `sub`), rather than client-supplied request fields.

### Public API

| Method | Path | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/config/{name}` | Open | Evaluate active configuration for request context; supports `ETag` / `If-None-Match` (`200` / `304`) |

### Internal API

| Method | Path | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/internal/configuration-specs` | Bearer JWT | List configuration specs (paginated: `page`, `size`, `sortBy`) |
| `GET` | `/api/v1/internal/configuration-spec/{name}` | Bearer JWT | Get spec overview including current version metadata |
| `GET` | `/api/v1/internal/configuration-spec/{name}/timeline` | Bearer JWT | Get promotion/tombstone timeline (paginated) |
| `GET` | `/api/v1/internal/configuration-spec/{name}/versions` | Bearer JWT | List versions for a spec (paginated) |
| `GET` | `/api/v1/internal/configuration-spec/{name}/version/{versionId}` | Bearer JWT | Get full details of a specific version |
| `GET` | `/api/v1/internal/configuration-spec/{name}/version/{versionId}/evaluation` | Bearer JWT | Dry-run evaluate a specific version against request params/headers |
| `POST` | `/api/v1/internal/configuration-spec` | Bearer JWT | Create a new configuration version (`201 Created`) |
| `PUT` | `/api/v1/internal/configuration-spec/{name}/current` | Bearer JWT | Promote a version to current (`204 No Content`) |
| `PATCH` | `/api/v1/internal/configuration-spec/{name}` | Bearer JWT | Clone current version, update a path value for `siteCode`, and auto-promote (`200 OK`) |
| `DELETE` | `/api/v1/internal/configuration-spec/{name}` | Bearer JWT | Tombstone (soft-delete) a configuration spec and evict cache (`204 No Content`) |

OpenAPI / Swagger UI is available via `springdoc-openapi` when the application is running (default: `http://localhost:8080/swagger-ui.html`).

## Local Development & Configuration

### Prerequisites
- **Java 21**
- **Docker** & **Docker Compose** (for local MySQL writer/reader replication)

### Environment Variables

| Variable | Default | Description |
| :--- | :--- | :--- |
| `DB_WRITE_URL` | `jdbc:mysql://localhost:3307/config?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL writer JDBC URL |
| `DB_WRITE_USERNAME` | `app_user` | MySQL writer username |
| `DB_WRITE_PASSWORD` | `secret` | MySQL writer password |
| `DB_READ_URL` | `jdbc:mysql://localhost:3306/config?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | MySQL reader JDBC URL |
| `DB_READ_USERNAME` | `app_user` | MySQL reader username |
| `DB_READ_PASSWORD` | `secret` | MySQL reader password |
| `JWT_SECRET` | *(required in non-local)* | HS256 signing secret for internal API Bearer JWTs |
| `JWT_PRINCIPAL_CLAIM` | `sub` | JWT claim used to resolve `creator` / `promoter` / `actor` (`app.security.jwt.principal-claim`) |

### Common `make` Targets

Run `make` (or `make help`) to see all targets:

```bash
make db-up        # Start MySQL writer (:3307) and reader (:3306) via Docker Compose
make run-local    # Run the service with the 'local' Spring profile
make test         # Run unit tests
make verify       # Run full Maven verification lifecycle
make build        # Clean and compile
make package      # Build JAR (skipping tests)
make db-logs      # Tail database container logs
make db-down      # Stop and remove database containers
```

### Minting a Local HS256 JWT

To call `/api/v1/internal/**` locally, mint an HS256 JWT signed with your `JWT_SECRET`:

```bash
export JWT_SECRET="your-local-dev-secret-at-least-32-bytes"

TOKEN=$(python3 - <<'PY'
import base64, hashlib, hmac, json, os, time

def b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode()

header = b64url(json.dumps({"alg": "HS256", "typ": "JWT"}, separators=(",", ":")).encode())
payload = b64url(json.dumps({
    "sub": "local-dev@example.com",
    "iat": int(time.time()),
    "exp": int(time.time()) + 3600,
}, separators=(",", ":")).encode())

sig = b64url(hmac.new(
    os.environ["JWT_SECRET"].encode(),
    f"{header}.{payload}".encode(),
    hashlib.sha256,
).digest())

print(f"{header}.{payload}.{sig}")
PY
)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/internal/configuration-specs
```
