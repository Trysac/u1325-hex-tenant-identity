package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry that maps token issuers to tenants, the only place Spring Security touches tenant
 * identity.
 *
 * <p>Bounded to {@link #MAX_ISSUERS} entries so untrusted configuration cannot grow it without
 * limit.
 */
public final class IssuerTenantMapper {

  /** Maximum number of registered issuers. */
  public static final int MAX_ISSUERS = 64;

  private final Map<String, TenantId> issuers = new HashMap<>();

  /** Creates an empty registry. */
  public IssuerTenantMapper() {}

  /**
   * Registers an issuer.
   *
   * @param issuer the issuer URL
   * @param tenantId the tenant the issuer maps to
   * @throws IllegalArgumentException when the issuer is blank
   * @throws IllegalStateException when the registry is full and the issuer is new
   */
  public synchronized void register(String issuer, TenantId tenantId) {
    Objects.requireNonNull(issuer, "issuer");
    Objects.requireNonNull(tenantId, "tenantId");
    String key = issuer.strip();
    if (key.isEmpty()) {
      throw new IllegalArgumentException("issuer must not be blank");
    }
    if (issuers.size() >= MAX_ISSUERS && !issuers.containsKey(key)) {
      throw new IllegalStateException("issuer registry is full");
    }
    issuers.put(key, tenantId);
  }

  /**
   * Looks up the tenant of an issuer.
   *
   * @param issuer the issuer URL, may be null
   * @return the tenant, or empty when the issuer is not registered
   */
  public synchronized Optional<TenantId> tenantOfIssuer(String issuer) {
    if (issuer == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(issuers.get(issuer.strip()));
  }
}
