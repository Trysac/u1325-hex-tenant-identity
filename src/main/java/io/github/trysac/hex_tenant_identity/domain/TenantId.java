package io.github.trysac.hex_tenant_identity.domain;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable identifier of a {@link Tenant}: a lowercase slug.
 *
 * @param value the identifier text, a slug of at most 64 characters
 */
public record TenantId(String value) {

  /** Maximum length of a tenant identifier. */
  public static final int MAX_LENGTH = 64;

  private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]*");

  /** Creates the value object. */
  public TenantId {
    Objects.requireNonNull(value, "value");
    String trimmed = value.strip();
    if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH || !SLUG.matcher(trimmed).matches()) {
      throw new IdentityException(
          "INVALID_TENANT_ID", "tenant id must be a slug of at most 64 characters");
    }
    value = trimmed;
  }

  /**
   * Parses a tenant identifier.
   *
   * @param value the identifier text
   * @return the tenant identifier
   */
  public static TenantId of(String value) {
    return new TenantId(value);
  }
}
