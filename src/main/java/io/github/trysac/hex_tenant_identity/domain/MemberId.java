package io.github.trysac.hex_tenant_identity.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable identifier of a {@link Member}.
 *
 * @param value the underlying UUID
 */
public record MemberId(UUID value) {

  /** Creates the value object. */
  public MemberId {
    Objects.requireNonNull(value, "value");
  }

  /**
   * Generates a fresh random identifier.
   *
   * @return a new identifier
   */
  public static MemberId random() {
    return new MemberId(UUID.randomUUID());
  }

  /**
   * Parses a member identifier from its text form.
   *
   * @param value the UUID text
   * @return the identifier
   * @throws IdentityException when the text is not a UUID
   */
  public static MemberId of(String value) {
    Objects.requireNonNull(value, "value");
    try {
      return new MemberId(UUID.fromString(value.strip()));
    } catch (IllegalArgumentException e) {
      throw new IdentityException("INVALID_MEMBER_ID", "member id must be a UUID");
    }
  }
}
