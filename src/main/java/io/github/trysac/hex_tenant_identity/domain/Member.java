package io.github.trysac.hex_tenant_identity.domain;

import java.util.Objects;

/**
 * A member of a {@link Tenant}, immutable and value-semantic.
 *
 * @param id the member identifier
 * @param tenantId the owning tenant
 * @param email the member address
 * @param role the member role
 */
public record Member(MemberId id, TenantId tenantId, Email email, Role role) {

  /** Creates the value object. */
  public Member {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tenantId, "tenantId");
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(role, "role");
  }

  /**
   * Returns a copy of this member with another role.
   *
   * @param newRole the new role
   * @return the updated member
   */
  public Member withRole(Role newRole) {
    return new Member(id, tenantId, email, Objects.requireNonNull(newRole, "newRole"));
  }

  /**
   * Returns whether this member may perform the action.
   *
   * @param action the action
   * @return whether the member's role allows the action
   */
  public boolean canPerform(Action action) {
    return PermissionMatrix.can(role, Objects.requireNonNull(action, "action"));
  }
}
