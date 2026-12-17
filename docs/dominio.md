# Domain model

The domain of `hex-tenant-identity` (in English despite the file name): multi-tenant access
control with `Tenant`, `Member` and `Role`, and a Spring Security adapter that maps OIDC token
issuers to tenants.

## Ubiquitous language

| Term | Meaning |
| --- | --- |
| **Tenant** | The isolation boundary. Every member, resource and access check belongs to exactly one tenant. |
| **Member** | A person belonging to a tenant, identified by a UUID and an e-mail address. |
| **Role** | `OWNER`, `ADMIN`, `MEMBER` or `VIEWER`; the only input of the role matrix. |
| **Action** | `read`, `create`, `update`, `delete` or `invite`; what an actor wants to do. |
| **Actor** | The member whose token authenticates the request. |
| **Issuer** | The OIDC `iss` claim of a token; each issuer maps to exactly one tenant. |
| **Invite** | Adding a new member to a tenant; raises `MemberInvited`. |
| **Access check** | Asking the domain whether an actor may perform an action on a tenant. |
| **Domain event** | An immutable record of something the aggregate changed; sealed, so every type is known. |

## Aggregates and invariants

### Tenant (aggregate root)

- The identifier is a `TenantId`: a non-blank lowercase slug of at most 64 characters
  (`INVALID_TENANT_ID`).
- The display name has 1 to 100 characters after trimming (`INVALID_TENANT_NAME`).
- A tenant holds at most `MAX_MEMBERS = 100` members (`MEMBER_LIMIT_REACHED`).
- E-mail addresses are unique inside the tenant (`DUPLICATE_MEMBER`).
- `invite` and `changeRole` are the only ways in; both raise domain events
  (`MemberInvited`, `MemberRoleChanged`) that the caller drains with `pullEvents`.

### Member (aggregate)

- Immutable record of `MemberId`, `TenantId`, `Email` and `Role`; a member always belongs to one
  tenant.
- `Email` is trimmed, lower-cased, has exactly one `@`, no whitespace and at most 254 characters
  (`INVALID_EMAIL`).
- `canPerform(action)` delegates to the role matrix; the rule lives in the domain, never in a
  controller.

### Role matrix

| Role | read | create | update | delete | invite |
| --- | --- | --- | --- | --- | --- |
| `OWNER` | yes | yes | yes | yes | yes |
| `ADMIN` | yes | yes | yes | no | yes |
| `MEMBER` | yes | yes | no | no | no |
| `VIEWER` | yes | no | no | no | no |

The 20 cells are tested action by action in `DomainTest.roleMatrix`.

## Context map

```text
        OIDC issuers (acme, globex, ...)          HTTP clients
                     | iss                         | Bearer token
                     v                             v
        +-------------------------------------------------------+
        | adapters: TenantJwtAuthenticationConverter,           |
        | SecurityConfig, TenantController, InMemoryTenantRepo  |
        +-------------------------------------------------------+
                     | ports (interfaces)              ^ TenantRepository
                     v                                 |
        +-------------------------------------------------------+
        | application: InviteMember, ChangeRole, CheckAccess,    |
        | TenantQuery services; AccessDeniedException            |
        +-------------------------------------------------------+
                     |                                 ^
                     v                                 |
        +-------------------------------------------------------+
        | domain: Tenant, Member, Role, Action, PermissionMatrix, |
        | DomainEvent (sealed) - pure Java, no framework imports |
        +-------------------------------------------------------+

        bootstrap wires adapters to ports and generates the RSA key pair at run time.
```

Dependencies always point inward: the domain imports nothing outside the JDK, the application
imports only the domain, adapters implement the outbound ports, and only the bootstrap knows the
concrete adapters. ArchUnit enforces these rules in `make ci`.

## Design decisions

(The factory records the main ADR in `docs/decisions/`; the remaining decisions are listed
here.)

1. **Single-module layer packages.** The build is fixed to one Maven module, so the four layers
   are top-level packages (`domain`, `application`, `adapters`, `bootstrap`) under
   `io.github.trysac.hex_tenant_identity`; ArchUnit keeps them honest.
2. **Chosen adapters.** Inbound: Spring Security as a JWT resource server plus a REST controller
   under `/tenants/{id}`. Outbound: a bounded in-memory `TenantRepository` (1024 tenants,
   oldest-first eviction) for demos and tests; production replaces it by implementing the port.
3. **Event handling.** Aggregates collect events and callers drain them with `pullEvents()`; no
   event bus, so a failed use case never leaves half-published events behind.
4. **Issuer mapping.** `IssuerTenantMapper` is the only place that turns an `iss` claim into a
   tenant; unknown issuers are rejected with `401`, and a valid token for a tenant that does not
   exist is denied with `403` so existence is never leaked.
5. **Run-time keys.** The RSA key pair is generated at start-up and never stored; test tokens are
   signed with it at run time.
