# Single Maven module with top-level layer packages

Status: accepted (generated, pending human review)

## Context

The build is fixed to one Maven module, but the project mandates a hexagonal architecture: a framework-free domain, an application layer of use cases and ports, adapters, and bootstrap wiring. Dependencies must always point inward.

## Decision

Render the four layers as top-level packages under io.github.trysac.hex_tenant_identity: domain (pure Java 21, JDK imports only), application (use cases and the inbound/outbound ports as interfaces, importing only domain), adapters (inbound Spring Security and REST adapters plus the outbound in-memory repository) and bootstrap (wiring, run-time RSA key generation and demo seeding). ArchUnit tests in make ci enforce the layer rules.

## Consequences

One deployable artifact with cheap navigation and enforced dependency direction; the domain stays free of Spring and can be reused with other adapters; adding a real persistence or messaging adapter means implementing the existing TenantRepository port without touching domain or application code.
