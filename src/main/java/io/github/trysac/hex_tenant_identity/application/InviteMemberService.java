package io.github.trysac.hex_tenant_identity.application;

import io.github.trysac.hex_tenant_identity.application.port.InviteMemberUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.Email;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Objects;

/** Application service implementing {@link InviteMemberUseCase}. */
public final class InviteMemberService implements InviteMemberUseCase {

  private final TenantRepository tenants;

  /**
   * Creates the service.
   *
   * @param tenants the tenant repository port
   */
  public InviteMemberService(TenantRepository tenants) {
    this.tenants = Objects.requireNonNull(tenants, "tenants");
  }

  @Override
  public Member invite(TenantId tenantId, MemberId actorId, Email email, Role role) {
    Tenant tenant = requireTenant(tenantId);
    Member actor = requireMember(tenant, actorId);
    if (!actor.canPerform(Action.INVITE)) {
      throw new AccessDeniedException("access denied");
    }
    Member invited = tenant.invite(email, role);
    tenants.save(tenant);
    return invited;
  }

  private Tenant requireTenant(TenantId tenantId) {
    return tenants.findById(tenantId).orElseThrow(() -> new AccessDeniedException("access denied"));
  }

  private Member requireMember(Tenant tenant, MemberId actorId) {
    return tenant.member(actorId).orElseThrow(() -> new AccessDeniedException("access denied"));
  }
}
