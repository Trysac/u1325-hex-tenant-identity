package io.github.trysac.hex_tenant_identity.domain;

/**
 * Domain events raised by the aggregates of this bounded context.
 *
 * <p>A sealed interface of immutable records, so consumers can enumerate every event type with
 * pattern matching.
 */
public sealed interface DomainEvent {

  /**
   * A member was invited into a tenant.
   *
   * @param tenantId the tenant
   * @param memberId the invited member
   * @param email the invited address
   * @param role the granted role
   */
  record MemberInvited(TenantId tenantId, MemberId memberId, Email email, Role role)
      implements DomainEvent {}

  /**
   * A member's role changed.
   *
   * @param tenantId the tenant
   * @param memberId the member
   * @param from the previous role
   * @param to the new role
   */
  record MemberRoleChanged(TenantId tenantId, MemberId memberId, Role from, Role to)
      implements DomainEvent {}
}
