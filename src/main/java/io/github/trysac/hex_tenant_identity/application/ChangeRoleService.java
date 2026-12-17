package io.github.trysac.hex_tenant_identity.application;

import io.github.trysac.hex_tenant_identity.application.port.ChangeRoleUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Objects;

/** Application service implementing {@link ChangeRoleUseCase}. */
public final class ChangeRoleService implements ChangeRoleUseCase {

  private final TenantRepository tenants;

  /**
   * Creates the service.
   *
   * @param tenants the tenant repository port
   */
  public ChangeRoleService(TenantRepository tenants) {
    this.tenants = Objects.requireNonNull(tenants, "tenants");
  }

  @Override
  public Member changeRole(TenantId tenantId, MemberId actorId, MemberId targetId, Role newRole) {
    Tenant tenant = requireTenant(tenantId);
    Member actor = requireMember(tenant, actorId);
    if (!actor.canPerform(Action.UPDATE)) {
      throw new AccessDeniedException("access denied");
    }
    if (actorId.equals(targetId)) {
      throw new AccessDeniedException("members cannot change their own role");
    }
    Member updated = tenant.changeRole(targetId, newRole);
    tenants.save(tenant);
    return updated;
  }

  private Tenant requireTenant(TenantId tenantId) {
    return tenants.findById(tenantId).orElseThrow(() -> new AccessDeniedException("access denied"));
  }

  private Member requireMember(Tenant tenant, MemberId actorId) {
    return tenant.member(actorId).orElseThrow(() -> new AccessDeniedException("access denied"));
  }
}
