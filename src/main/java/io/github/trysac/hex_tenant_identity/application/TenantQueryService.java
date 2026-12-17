package io.github.trysac.hex_tenant_identity.application;

import io.github.trysac.hex_tenant_identity.application.port.CheckAccessUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantQueryUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.List;
import java.util.Objects;

/** Application service implementing {@link TenantQueryUseCase}. */
public final class TenantQueryService implements TenantQueryUseCase {

  private final CheckAccessUseCase checkAccess;
  private final TenantRepository tenants;

  /**
   * Creates the service.
   *
   * @param checkAccess the access-check use case
   * @param tenants the tenant repository port
   */
  public TenantQueryService(CheckAccessUseCase checkAccess, TenantRepository tenants) {
    this.checkAccess = Objects.requireNonNull(checkAccess, "checkAccess");
    this.tenants = Objects.requireNonNull(tenants, "tenants");
  }

  @Override
  public TenantView view(TenantId tenantId, MemberId actorId) {
    checkAccess.check(tenantId, actorId, Action.READ);
    Tenant tenant =
        tenants.findById(tenantId).orElseThrow(() -> new AccessDeniedException("access denied"));
    return new TenantView(tenant.id().value(), tenant.displayName(), tenant.members().size());
  }

  @Override
  public List<MemberView> members(TenantId tenantId, MemberId actorId) {
    checkAccess.check(tenantId, actorId, Action.READ);
    Tenant tenant =
        tenants.findById(tenantId).orElseThrow(() -> new AccessDeniedException("access denied"));
    return tenant.members().stream()
        .map(
            member ->
                new MemberView(
                    member.id().value().toString(), member.email().value(), member.role().name()))
        .toList();
  }
}
