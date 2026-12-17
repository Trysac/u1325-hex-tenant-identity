package io.github.trysac.hex_tenant_identity.application.port;

import io.github.trysac.hex_tenant_identity.application.AccessDeniedException;
import io.github.trysac.hex_tenant_identity.application.MemberView;
import io.github.trysac.hex_tenant_identity.application.TenantView;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.List;

/** Inbound port: read models of a tenant, gated by the {@code read} action. */
public interface TenantQueryUseCase {

  /**
   * Returns the read model of a tenant.
   *
   * @param tenantId the tenant
   * @param actorId the acting member
   * @return the tenant read model
   * @throws AccessDeniedException when the actor may not read the tenant
   */
  TenantView view(TenantId tenantId, MemberId actorId);

  /**
   * Returns the members of a tenant.
   *
   * @param tenantId the tenant
   * @param actorId the acting member
   * @return the member read models
   * @throws AccessDeniedException when the actor may not read the tenant
   */
  List<MemberView> members(TenantId tenantId, MemberId actorId);
}
