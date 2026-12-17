package io.github.trysac.hex_tenant_identity.application;

import io.github.trysac.hex_tenant_identity.domain.IdentityException;

/**
 * Thrown when an actor may not perform an action, including requests that cross tenant boundaries
 * and tokens for tenants that do not exist.
 */
public class AccessDeniedException extends IdentityException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param message the human-readable message
   */
  public AccessDeniedException(String message) {
    super("ACCESS_DENIED", message);
  }
}
