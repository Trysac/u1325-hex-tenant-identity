package io.github.trysac.hex_tenant_identity.application;

/**
 * Read model of a tenant.
 *
 * @param tenantId the tenant identifier
 * @param displayName the display name
 * @param memberCount the number of members
 */
public record TenantView(String tenantId, String displayName, int memberCount) {}
