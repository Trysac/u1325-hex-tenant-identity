package io.github.trysac.hex_tenant_identity.application;

import io.github.trysac.hex_tenant_identity.application.port.CheckAccessUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Objects;

/** Application service implementing {@link CheckAccessUseCase}. */
public final class CheckAccessService implements CheckAccessUseCase {

  private final TenantRepository tenants;

  /**
   * Creates the service.
   *
   * @param tenants the tenant repository port
   */
  public CheckAccessService(TenantRepository tenants) {
    this.tenants = Objects.requireNonNull(tenants, "tenants");
  }

  @Override
  public void check(TenantId tenantId, MemberId actorId, Action action) {
    Tenant tenant =
        tenants.findById(tenantId).orElseThrow(() -> new AccessDeniedException("access denied"));
    Member actor =
        tenant.member(actorId).orElseThrow(() -> new AccessDeniedException("access denied"));
    if (!actor.canPerform(action)) {
      throw new AccessDeniedException("access denied");
    }
  }
}
