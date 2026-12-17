package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Objects;

/**
 * The authenticated principal of a request: the tenant its token issuer maps to and the member.
 *
 * @param tenantId the tenant the issuer maps to
 * @param memberId the acting member
 * @param issuer the token issuer
 */
public record TenantPrincipal(TenantId tenantId, MemberId memberId, String issuer) {

  /** Creates the principal. */
  public TenantPrincipal {
    Objects.requireNonNull(tenantId, "tenantId");
    Objects.requireNonNull(memberId, "memberId");
    Objects.requireNonNull(issuer, "issuer");
  }
}
