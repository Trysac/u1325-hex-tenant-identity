package io.github.trysac.hex_tenant_identity.domain;

import java.util.Objects;

/**
 * The role matrix of the bounded context: which {@link Role} may perform which {@link Action}.
 *
 * <p>OWNER may do everything, ADMIN everything except delete, MEMBER may read and create, VIEWER
 * may only read.
 */
public final class PermissionMatrix {

  private PermissionMatrix() {}

  /**
   * Returns whether the role may perform the action.
   *
   * @param role the role
   * @param action the action
   * @return whether the action is allowed
   * @throws NullPointerException when either argument is null
   */
  public static boolean can(Role role, Action action) {
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(action, "action");
    return switch (role) {
      case OWNER -> true;
      case ADMIN -> action != Action.DELETE;
      case MEMBER -> action == Action.READ || action == Action.CREATE;
      case VIEWER -> action == Action.READ;
    };
  }
}
