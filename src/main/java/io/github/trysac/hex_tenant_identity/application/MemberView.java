package io.github.trysac.hex_tenant_identity.application;

/**
 * Read model of a member.
 *
 * @param memberId the member identifier
 * @param email the member address
 * @param role the member role
 */
public record MemberView(String memberId, String email, String role) {}
