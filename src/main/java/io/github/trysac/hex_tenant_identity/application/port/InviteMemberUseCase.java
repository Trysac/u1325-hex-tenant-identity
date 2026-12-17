package io.github.trysac.hex_tenant_identity.application.port;

import io.github.trysac.hex_tenant_identity.application.AccessDeniedException;
import io.github.trysac.hex_tenant_identity.domain.Email;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.TenantId;

/** Inbound port: invite a new member into a tenant. */
public interface InviteMemberUseCase {

  /**
   * Invites a member.
   *
   * @param tenantId the tenant
   * @param actorId the acting member
   * @param email the invitee address
   * @param role the granted role
   * @return the invited member
   * @throws AccessDeniedException when the tenant does not exist or the actor may not invite
   */
  Member invite(TenantId tenantId, MemberId actorId, Email email, Role role);
}
