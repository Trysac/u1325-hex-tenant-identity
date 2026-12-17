package io.github.trysac.hex_tenant_identity.domain;

/** Action a {@link Role} may or may not perform on a {@link Tenant}. */
public enum Action {
  /** Reading tenant data. */
  READ("read"),
  /** Creating content in the tenant. */
  CREATE("create"),
  /** Updating existing content. */
  UPDATE("update"),
  /** Deleting content. */
  DELETE("delete"),
  /** Inviting new members. */
  INVITE("invite");

  private final String wireName;

  Action(String wireName) {
    this.wireName = wireName;
  }

  /**
   * Returns the lowercase wire name of this action.
   *
   * @return the wire name, such as {@code read}
   */
  public String wireName() {
    return wireName;
  }

  /**
   * Parses an action from its lowercase wire name.
   *
   * @param name the wire name, such as {@code read}
   * @return the action
   * @throws IdentityException when the name is not a known action
   */
  public static Action fromName(String name) {
    for (Action action : values()) {
      if (action.wireName.equals(name)) {
        return action;
      }
    }
    throw new IdentityException("INVALID_ACTION", "unknown action");
  }
}
