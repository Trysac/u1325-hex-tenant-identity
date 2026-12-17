package io.github.trysac.hex_tenant_identity.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate root of the tenant bounded context.
 *
 * <p>A tenant owns its members and enforces its invariants itself: addresses are unique inside the
 * tenant, the number of members is bounded, and every mutation raises a {@link DomainEvent}.
 */
public final class Tenant {

  /** Maximum number of members per tenant. */
  public static final int MAX_MEMBERS = 100;

  /** Maximum length of a display name. */
  public static final int MAX_DISPLAY_NAME_LENGTH = 100;

  private final TenantId id;
  private final String displayName;
  private final Map<MemberId, Member> members = new LinkedHashMap<>();
  private final List<DomainEvent> pendingEvents = new ArrayList<>();

  /**
   * Creates a tenant.
   *
   * @param id the tenant identifier
   * @param displayName the human-readable name
   * @throws IdentityException when the display name is blank or too long
   */
  public Tenant(TenantId id, String displayName) {
    this.id = Objects.requireNonNull(id, "id");
    String name = Objects.requireNonNull(displayName, "displayName").strip();
    if (name.isEmpty() || name.length() > MAX_DISPLAY_NAME_LENGTH) {
      throw new IdentityException(
          "INVALID_TENANT_NAME", "display name must have 1 to 100 characters");
    }
    this.displayName = name;
  }

  /**
   * Creates a tenant.
   *
   * @param id the tenant identifier
   * @param displayName the human-readable name
   * @return the new tenant
   * @throws IdentityException when the display name is blank or too long
   */
  public static Tenant create(TenantId id, String displayName) {
    return new Tenant(id, displayName);
  }

  /**
   * Returns the identifier.
   *
   * @return the tenant identifier
   */
  public TenantId id() {
    return id;
  }

  /**
   * Returns the display name.
   *
   * @return the display name
   */
  public String displayName() {
    return displayName;
  }

  /**
   * Returns an unmodifiable snapshot of the members.
   *
   * @return the members, in invitation order
   */
  public List<Member> members() {
    return List.copyOf(members.values());
  }

  /**
   * Finds a member.
   *
   * @param memberId the member identifier
   * @return the member, or empty when the tenant has no such member
   */
  public Optional<Member> member(MemberId memberId) {
    return Optional.ofNullable(members.get(Objects.requireNonNull(memberId, "memberId")));
  }

  /**
   * Invites a new member.
   *
   * @param email the invitee address; unique inside the tenant
   * @param role the granted role
   * @return the invited member
   * @throws IdentityException when the member limit is reached or the address is already a member
   */
  public Member invite(Email email, Role role) {
    Objects.requireNonNull(email, "email");
    Objects.requireNonNull(role, "role");
    if (members.size() >= MAX_MEMBERS) {
      throw new IdentityException(
          "MEMBER_LIMIT_REACHED", "tenant already has the maximum number of members");
    }
    boolean known = members.values().stream().anyMatch(current -> current.email().equals(email));
    if (known) {
      throw new IdentityException("DUPLICATE_MEMBER", "email is already a member of this tenant");
    }
    Member invited = new Member(MemberId.random(), id, email, role);
    members.put(invited.id(), invited);
    pendingEvents.add(new DomainEvent.MemberInvited(id, invited.id(), email, role));
    return invited;
  }

  /**
   * Changes the role of a member.
   *
   * @param memberId the member whose role changes
   * @param newRole the new role
   * @return the updated member
   * @throws IdentityException when the tenant has no such member
   */
  public Member changeRole(MemberId memberId, Role newRole) {
    Objects.requireNonNull(memberId, "memberId");
    Objects.requireNonNull(newRole, "newRole");
    Member current = members.get(memberId);
    if (current == null) {
      throw new IdentityException("MEMBER_NOT_FOUND", "tenant has no such member");
    }
    if (current.role() == newRole) {
      return current;
    }
    Member updated = current.withRole(newRole);
    members.put(memberId, updated);
    pendingEvents.add(new DomainEvent.MemberRoleChanged(id, memberId, current.role(), newRole));
    return updated;
  }

  /**
   * Drains the events raised since the last call.
   *
   * @return the pending domain events
   */
  public List<DomainEvent> pullEvents() {
    List<DomainEvent> drained = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return drained;
  }
}
