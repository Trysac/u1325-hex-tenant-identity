package io.github.trysac.hex_tenant_identity.domain;

/** Role of a {@link Member} inside a {@link Tenant}. */
public enum Role {
  /** Full control of the tenant, including destructive actions. */
  OWNER,
  /** Day-to-day administration; everything except deleting members. */
  ADMIN,
  /** Regular participant; may read and create content but not administer. */
  MEMBER,
  /** Read-only access. */
  VIEWER
}
