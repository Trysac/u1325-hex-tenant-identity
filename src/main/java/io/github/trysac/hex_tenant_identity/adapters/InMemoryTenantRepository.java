package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Outbound persistence adapter: a bounded in-memory store of tenants.
 *
 * <p>Keeps at most {@link #MAX_TENANTS} tenants and evicts the oldest entry first. Intended for
 * demos and tests; production deployments provide their own adapter for this port.
 */
public final class InMemoryTenantRepository implements TenantRepository {

  /** Maximum number of tenants kept. */
  public static final int MAX_TENANTS = 1024;

  private final Map<TenantId, Tenant> tenants = new LinkedHashMap<>();

  /** Creates an empty repository. */
  public InMemoryTenantRepository() {}

  /**
   * Finds a tenant.
   *
   * @param id the tenant identifier
   * @return the tenant, or empty when it does not exist
   */
  @Override
  public synchronized Optional<Tenant> findById(TenantId id) {
    return Optional.ofNullable(tenants.get(Objects.requireNonNull(id, "id")));
  }

  /**
   * Returns whether the tenant exists.
   *
   * @param id the tenant identifier
   * @return whether the tenant exists
   */
  @Override
  public synchronized boolean existsById(TenantId id) {
    return tenants.containsKey(Objects.requireNonNull(id, "id"));
  }

  /**
   * Saves a tenant, evicting the oldest entry when the store is full.
   *
   * @param tenant the tenant to save
   */
  @Override
  public synchronized void save(Tenant tenant) {
    Objects.requireNonNull(tenant, "tenant");
    tenants.put(tenant.id(), tenant);
    if (tenants.size() > MAX_TENANTS) {
      Iterator<TenantId> oldest = tenants.keySet().iterator();
      oldest.next();
      oldest.remove();
    }
  }
}
