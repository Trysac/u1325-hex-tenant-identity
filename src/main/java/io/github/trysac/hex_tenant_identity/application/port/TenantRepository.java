package io.github.trysac.hex_tenant_identity.application.port;

import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Optional;

/**
 * Outbound port: persistence of {@link Tenant} aggregates.
 *
 * <p>Implementations live in the adapters layer; the application only sees this interface.
 */
public interface TenantRepository {

  /**
   * Finds a tenant by identifier.
   *
   * @param id the tenant identifier
   * @return the tenant, or empty when it does not exist
   */
  Optional<Tenant> findById(TenantId id);

  /**
   * Returns whether a tenant exists.
   *
   * @param id the tenant identifier
   * @return whether the tenant exists
   */
  boolean existsById(TenantId id);

  /**
   * Saves a tenant.
   *
   * @param tenant the tenant to save
   */
  void save(Tenant tenant);
}
