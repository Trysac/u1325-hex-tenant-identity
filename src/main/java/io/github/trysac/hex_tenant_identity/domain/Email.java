package io.github.trysac.hex_tenant_identity.domain;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable e-mail address of a member, normalized to lower case.
 *
 * @param value the normalized address
 */
public record Email(String value) {

  /** Maximum length of an address (RFC 5321 forward-path limit). */
  public static final int MAX_LENGTH = 254;

  /** Creates the value object. */
  public Email {
    Objects.requireNonNull(value, "value");
    String normalized = value.strip().toLowerCase(Locale.ROOT);
    int at = normalized.indexOf('@');
    boolean valid =
        !normalized.isEmpty()
            && normalized.length() <= MAX_LENGTH
            && at > 0
            && at == normalized.lastIndexOf('@')
            && at < normalized.length() - 1
            && normalized.chars().noneMatch(c -> c <= ' ');
    if (!valid) {
      throw new IdentityException(
          "INVALID_EMAIL", "email must be a simple address of at most 254 characters");
    }
    value = normalized;
  }
}
