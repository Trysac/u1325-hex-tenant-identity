package io.github.trysac.hex_tenant_identity.application.port;

import io.github.trysac.hex_tenant_identity.application.AccessDeniedException;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.TenantId;

/** Inbound port: check whether an actor may perform an action on a tenant. */
public interface CheckAccessUseCase {

  /**
   * Checks that the actor is a member of the tenant and may perform the action.
   *
   * @param tenantId the tenant
   * @param actorId the acting member
   * @param action the requested action
   * @throws AccessDeniedException when the tenant does not exist, the actor is not a member, or the
   *     actor's role denies the action
   */
  void check(TenantId tenantId, MemberId actorId, Action action);
}
