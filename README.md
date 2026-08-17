# Employee Management — Modular Monolith

This is a refactor of the original two-service system
(`employee-management`: an Angular SPA → a Spring Cloud Gateway on `:8081` →
a Spring Boot backend on `:8080`) into a **single deployable Spring Boot
application**, internally organized as **Maven modules split by business
domain**. Same features, same Auth0 login, same `@PreAuthorize` checks —
one process instead of two, one Maven build with five modules instead of
two independent projects.

## Why modular monolith, and why this split

The gateway and backend were never independently scaled or independently
deployed in practice — they always shipped and ran together. Splitting them
into two network services bought a trust boundary (`gateway → backend`) that
had to be actively defended (a shared-secret header, token relay, careful
CORS) without buying the thing microservices are actually for (independent
scaling, independent failure domains, independent deploys). A **modular
monolith** keeps the useful part — clean internal boundaries between
business domains — without the network hop, the duplicated auth logic, or
the "is :8080 reachable directly" attack surface the original STRIDE review
flagged.

The module boundaries follow **business domains**, not technical layers
(there's no `controllers`/`services`/`repositories` module — each domain
module owns its full stack):

```
employee-management-modular/
├── pom.xml                 (parent — packaging=pom, declares all 5 modules)
├── common/                 (shared DTOs, exceptions, validation, logging)
├── security/                (Auth0 login, Redis sessions, CORS, rate limit)
├── department/              (Department bounded context)
├── employee/                 (Employee bounded context — depends on department)
├── app/                      (composition root — the ONE executable module)
└── frontend/                (Angular SPA — now points at a single origin)
```

## Module dependency graph

```
        common
       /   |   \
      /    |    \
 security  |   department
      \    |    /   ^
       \   |   /    |
        \  |  /   employee
         \ | /    (depends on department)
           app
   (depends on everything; the only module with a main class)
```

- **common** depends on nothing internal. Shared `ApiResponse`, the RFC 9457
  `GlobalExceptionHandler`, `@ValidPhone`, `AppProperties`, `LoggingAspect`.
- **security** depends on `common`. Owns the Auth0 OAuth2 login flow, the
  Redis-backed session, CORS, rate limiting, and the correlation-id filter.
- **department** depends on `common` only — **not** on `employee**.
- **employee** depends on `common` and `department` (one-way).
- **app** depends on all four and is the only module with a
  `@SpringBootApplication` class, an `application.properties`, and the
  `spring-boot-maven-plugin` bound to `repackage`.

### Breaking the department ↔ employee cycle

The original `Department` entity had a bidirectional
`@OneToMany List<Employee> employees` field. Keeping that in a modular build
would force a circular Maven dependency: `department` would need
`employee`'s `Employee` class to compile its own entity, while `employee`
*already* needs `department`'s `Department` class for its `@ManyToOne`.
Maven does not allow module cycles.

The fix: `Department` no longer has any reference to `Employee`. `Employee`
still owns the foreign key (`Employee.department`, one-way) — that's normal
JPA/DDD practice at a bounded-context boundary. Where `department` used to
just call `department.getEmployees().size()` for a response DTO, it now
goes through a small **Service Provider Interface** it owns itself:

```java
// department/.../spi/EmployeeCountProvider.java  (interface, owned by department)
public interface EmployeeCountProvider {
    int countByDepartmentId(Long departmentId);
}
```

```java
// employee/.../spi/EmployeeCountProviderImpl.java  (implementation, owned by employee)
@Component
public class EmployeeCountProviderImpl implements EmployeeCountProvider {
    ...
}
```

`DepartmentService` injects `ObjectProvider<EmployeeCountProvider>` (not the
interface directly) so it **degrades gracefully** — reporting
`employeeCount = 0` — if the `employee` module is ever removed from the
build entirely, rather than failing to start. `department` never has a
compile-time dependency on `employee`; only the reverse.

## What changed vs. the two-service version

| Concern | Before (gateway + backend) | Now (modular monolith) |
|---|---|---|
| Processes | 2 (gateway `:8081`, backend `:8080`) | 1 (`:8080`) |
| Auth0 login | Gateway ran `oauth2Login` | `app`'s `security` module runs it |
| Session storage | Redis, via the gateway | Redis, same store, now in-process |
| Token relay to backend | `TokenRelay=` gateway filter | Gone — no second hop to relay to |
| `X-Gateway-Token` shared secret | Enforced the `:8080` boundary | Gone — there's no second port to protect |
| Independent backend JWT validation | Backend validated the relayed token | `security` module still validates a *directly presented* Bearer JWT (for non-browser API callers), in addition to the session path |
| `@PreAuthorize` checks | On backend controllers | On `department`/`employee` controllers, unchanged |
| CORS | Gateway (`spring.cloud.gateway.globalcors`) | `security`'s `WebConfig` (`WebMvcConfigurer`) |
| Rate limiting | Gateway filter, in-memory, per instance | `security`'s `RateLimitFilter`, in-memory, now also evicts stale windows |
| Correlation ID (`X-Request-Id`) | Gateway filter, never trusts the client's value | Same filter, same rule, moved into `security` |
| `X-Request-Id` handling | Server always mints its own; client's value only kept as `X-Client-Request-Id` | Unchanged |
| Frontend origin | `http://localhost:8081` | `http://localhost:8080` (only the port changed — all API paths are identical) |

Nothing about the **authorization model** changed: the same Auth0 RBAC
`permissions` claim still maps to `PERM_*` Spring Security authorities, and
every endpoint still has the same `@PreAuthorize("hasAuthority('PERM_...')")`
check it had before.

## Authentication, still Auth0 — now single-hop

`security`'s `SecurityConfig` accepts callers two ways, both resolving to
the same `PERM_*` authorities:

1. **Browser session** — `oauth2Login` runs the Authorization Code flow
   directly against Auth0. On success, a session is created and stored in
   Redis; the browser only ever holds an `HttpOnly`, `SameSite=Lax` session
   cookie (`SESSION`) — never a token. `CustomOidcUserService` decodes the
   access token issued alongside login (requested with an explicit
   `audience` so it's a JWT, not opaque) purely to read Auth0's custom
   `permissions` claim, and folds it into the session's authorities.
2. **Direct Bearer JWT** — `oauth2ResourceServer().jwt(...)` independently
   validates a directly-presented `Authorization: Bearer <token>` against
   the same issuer/JWKS/audience, for non-browser callers (Postman, another
   service, a mobile client). This is the same "independently validate the
   token" defense-in-depth the two-service version added to the backend —
   it just no longer needs to be defense-in-depth against a *relayed*
   token, since there's no relay anymore; it's simply a second, equally
   valid way in.

### Login flow (browser)

1. Angular SPA (`:4200` in dev) calls `GET http://localhost:8080/me`.
2. No session cookie yet → `{"authenticated": false}`.
3. SPA redirects the whole page to
   `http://localhost:8080/oauth2/authorization/auth0`.
4. Spring Security redirects to Auth0's hosted login page (with `audience`
   set so the returned access token is a JWT).
5. User logs in at Auth0 → redirected back to
   `http://localhost:8080/login/oauth2/code/auth0`.
6. Spring Security exchanges the code, creates a session (stored in Redis),
   sets the `SESSION` cookie, and redirects to the frontend
   (`app.frontend-url`, e.g. `http://localhost:4200`).
7. Every subsequent API call from the SPA includes the `SESSION` cookie
   (`withCredentials: true`); `@PreAuthorize` checks run against the
   `PERM_*` authorities resolved at login.

## Environment variables required

| Variable | Purpose | Example |
|---|---|---|
| `AUTH0_CLIENT_ID` | Auth0 application client id | `XprBJGB...` |
| `AUTH0_CLIENT_SECRET` | Auth0 application client secret | *(rotate/never commit)* |
| `AUTH0_ISSUER_URI` | Auth0 tenant issuer URL | `https://your-tenant.us.auth0.com/` |
| `AUTH0_AUDIENCE` | Identifier of the Auth0 API this app validates against (enables RBAC `permissions` on the access token) | `https://api.employee-management.com` |
| `FRONTEND_URL` | Where to redirect after login/logout | `http://localhost:4200` |
| `REDIS_HOST` / `REDIS_PORT` | Redis instance backing sessions | `localhost` / `6379` |

**On the Auth0 dashboard:** enable RBAC and "Add Permissions in the Access
Token" on the API identified by `AUTH0_AUDIENCE`, define the permissions
used below, and assign them to your test user (directly or via a role).

## `@PreAuthorize` permission map

| Endpoint | Permission required |
|---|---|
| `POST /api/employees` | `create:employees` |
| `GET /api/employees`, `GET /api/employees/{id}`, `GET /api/employees/search`, `GET /api/employees/department/{id}` | `read:employees` |
| `PUT /api/employees/{id}`, `PATCH /api/employees/{id}/status` | `update:employees` |
| `DELETE /api/employees/{id}` | `delete:employees` |
| `POST /api/departments` | `create:departments` |
| `GET /api/departments`, `GET /api/departments/{id}` | `read:departments` |
| `PUT /api/departments/{id}` | `update:departments` |
| `DELETE /api/departments/{id}` | `delete:departments` |

## Running it locally

```bash
# 1. Redis (session store)
docker run -p 6379:6379 redis:7

# 2. Set env vars (see table above), then build + run the single app
cd employee-management-modular
mvn clean install                # builds all 5 backend modules in dependency order
mvn spring-boot:run -pl app       # runs the ONE executable jar, on :8080

# 3. Frontend (separate terminal)
cd frontend
npm install
npm start                         # ng serve, on :4200
```

Open `http://localhost:4200`. `GET http://localhost:8080/swagger-ui.html`
and `http://localhost:8080/h2-console` are available in dev (both are
`permitAll` — same as before, still not meant for production).

## Try the API directly

Since there's only one origin now, hitting the backend directly *is* hitting
the real app — there's no bypassable second port to worry about anymore.
A request still needs either the session cookie (from a logged-in browser)
or a valid Bearer token:

```bash
curl http://localhost:8080/api/employees \
  -H "Authorization: Bearer <access-token-from-auth0>"
```

## Verification performed

- **Structural check**: every `.java` file has balanced braces/parens and a
  `package` declaration; every module `pom.xml` is well-formed XML with a
  matching `<project>`/`</project>` pair (39 files checked, 0 problems).
- **`mvn validate`**: attempted from this build environment. It correctly
  parses every POM and resolves the module graph; it fails only at the
  network step (this sandbox cannot reach Maven Central — a sandbox
  restriction, not a project defect). Run `mvn clean install` from a normal
  developer machine or CI runner with internet access to get a full compile.
- **No circular module dependency**: `department`'s `pom.xml` has no
  dependency on `employee`; only `employee` → `department` (confirmed by
  reading both POMs).

## What was intentionally dropped

- The gateway module itself (Spring Cloud Gateway, `TokenRelay=`, gateway
  routes/globalcors config) — there's nothing left to route to.
- `X-Gateway-Token` shared-secret filter and the `gateway.backend.*`
  properties — there's no second port to protect.
- Two separate `application.yml`/`application.properties` files — merged
  into one `app/src/main/resources/application.properties`.

Everything else — the STRIDE-driven hardening (Auth0 login, independent JWT
validation, `@PreAuthorize` on every endpoint, untrusted-`X-Request-Id`
handling, Redis-backed sessions, rate limiting) — carried forward unchanged,
just relocated into the module that now owns it.
