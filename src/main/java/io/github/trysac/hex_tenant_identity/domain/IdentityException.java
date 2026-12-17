package io.github.trysac.hex_tenant_identity.domain;

import java.util.Objects;

/**
 * Base error of this library.
 *
 * <p>Every error carries a stable, machine-readable {@link #getCode() code} so callers can react
 * without parsing messages. Messages never contain secrets and quote at most a short prefix of the
 * offending input.
 */
public class IdentityException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates an exception.
   *
   * @param code the stable machine-readable error code
   * @param message the human-readable message
   */
  public IdentityException(String code, String message) {
    super(message);
    this.code = Objects.requireNonNull(code, "code");
  }

  /**
   * Returns the stable machine-readable error code.
   *
   * @return the error code
   */
  public String getCode() {
    return code;
  }
}
