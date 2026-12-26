# hex-tenant-identity

Multi-tenant identity with DDD (`Tenant`, `Member`, `Role`) and a Spring Security adapter for
several OIDC issuers.

SaaS access checks scattered in controllers leak data between tenants. Here the access rules
live in the domain — a 4x5 role matrix of `OWNER`, `ADMIN`, `MEMBER`, `VIEWER` over `read`,
`create`, `update`, `delete`, `invite` — and Spring Security only maps tokens to members.

## Why

- **Tenant isolation in the domain.** A member of tenant `acme` gets `403` on every resource of
  tenant `globex`, whatever their role, because the check compares the token's tenant with the
  requested tenant before any data is returned.
- **Hexagonal and DDD.** A framework-free domain, use cases behind ports, adapters that contain
  no business rules, and ArchUnit rules that keep it that way.
- **No stored keys.** The RSA key pair is generated at run time; test tokens are signed with it
  and never persisted.

## Install

The artifact is not on Maven Central yet. Build it from the source (Java 21, Maven 3.9):

```bash
git clone https://github.com/Trysac/u1325-hex-tenant-identity
cd u1325-hex-tenant-identity
mvn install -DskipTests
```

```xml
<dependency>
  <groupId>io.github.trysac</groupId>
  <artifactId>hex-tenant-identity</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Usage

```java
Tenant acme = Tenant.create(TenantId.of("acme"), "Acme Corp");
Member owner = acme.invite(new Email("owner@acme.example.com"), Role.OWNER);
Member viewer = acme.invite(new Email("viewer@acme.example.com"), Role.VIEWER);
if (viewer.canPerform(Action.DELETE)) {
  throw new IllegalStateException("VIEWER must not delete");
}
acme.changeRole(viewer.id(), Role.MEMBER);
System.out.println(acme.pullEvents().size());
```

The Spring adapters expose `GET/POST /tenants/{tenantId}`, `GET /tenants/{tenantId}/members` and
`PUT /tenants/{tenantId}/members/{memberId}/role` behind bearer tokens whose issuer maps to a
tenant.

## How to verify

```bash
mvn test                 # domain, application, property, ArchUnit and web-integration tests
java scripts/Check.java  # the full quality gate (format, lint, tests, coverage, docs, scans)
```

Everything runs offline: no test calls a live identity provider, model or remote service,
persistence is in-memory, and tokens are signed at run time with the generated RSA key.

## Documentation

- `docs/dominio.md` — ubiquitous language, aggregates with their invariants, the role matrix and
  the context map
- `docs/ARCHITECTURE.md`, `docs/TESTING.md`, `docs/SECURITY.md`, `docs/decisions/`

## License

MIT.
