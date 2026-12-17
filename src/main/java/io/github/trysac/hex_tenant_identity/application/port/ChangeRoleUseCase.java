package io.github.trysac.hex_tenant_identity.application.port;

import io.github.trysac.hex_tenant_identity.application.AccessDeniedException;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.TenantId;

/** Inbound port: change the role of a member. */
public interface ChangeRoleUseCase {

  /**
   * Changes the role of a member.
   *
   * @param tenantId the tenant
   * @param actorId the acting member
   * @param targetId the member whose role changes
   * @param newRole the new role
   * @return the updated member
   * @throws AccessDeniedException when the tenant does not exist or the actor may not update
   */
  Member changeRole(TenantId tenantId, MemberId actorId, MemberId targetId, Role newRole);
}
