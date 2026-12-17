package io.github.trysac.hex_tenant_identity.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Domain tests: the role matrix, the aggregates and their value objects. */
class DomainTest {

  /**
   * The role matrix of 4 roles by 5 actions, tested action by action: 20 cases.
   *
   * @param role the role under test
   * @param action the action under test
   * @param allowed whether the matrix allows it
   */
  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "OWNER|read|true",
        "OWNER|create|true",
        "OWNER|update|true",
        "OWNER|delete|true",
        "OWNER|invite|true",
        "ADMIN|read|true",
        "ADMIN|create|true",
        "ADMIN|update|true",
        "ADMIN|delete|false",
        "ADMIN|invite|true",
        "MEMBER|read|true",
        "MEMBER|create|true",
        "MEMBER|update|false",
        "MEMBER|delete|false",
        "MEMBER|invite|false",
        "VIEWER|read|true",
        "VIEWER|create|false",
        "VIEWER|update|false",
        "VIEWER|delete|false",
        "VIEWER|invite|false"
      })
  void roleMatrix(String role, String action, boolean allowed) {
    assertEquals(allowed, PermissionMatrix.can(Role.valueOf(role), Action.fromName(action)));
  }

  @Test
  void wireNamesMatchTheSpec() {
    assertEquals("read", Action.READ.wireName());
    assertEquals("create", Action.CREATE.wireName());
    assertEquals("update", Action.UPDATE.wireName());
    assertEquals("delete", Action.DELETE.wireName());
    assertEquals("invite", Action.INVITE.wireName());
  }

  @Test
  void unknownActionIsRejected() {
    IdentityException error =
        assertThrows(IdentityException.class, () -> Action.fromName("destroy"));
    assertEquals("INVALID_ACTION", error.getCode());
  }

  @Test
  void matrixRejectsNull() {
    assertThrows(NullPointerException.class, () -> PermissionMatrix.can(null, Action.READ));
    assertThrows(NullPointerException.class, () -> PermissionMatrix.can(Role.OWNER, null));
  }

  @Property
  void matrixIsStable(@ForAll Role role, @ForAll Action action) {
    boolean allowed = PermissionMatrix.can(role, action);
    assertEquals(allowed, PermissionMatrix.can(role, action));
    if (role == Role.OWNER) {
      assertTrue(allowed);
    }
    if (role == Role.VIEWER) {
      assertEquals(action == Action.READ, allowed);
    }
    if (action == Action.READ) {
      assertTrue(allowed);
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"Owner@ACME.example.com", "MEMBER@Globex.EXAMPLE", "a@b.example"})
  void emailsAreLowerCased(String raw) {
    assertEquals(raw.toLowerCase(Locale.ROOT), new Email(raw).value());
  }

  @Test
  void invitesMemberAndRaisesEvent() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    Member member = tenant.invite(new Email(" Owner@ACME.example.com "), Role.OWNER);
    assertEquals(Role.OWNER, member.role());
    assertEquals("owner@acme.example.com", member.email().value());
    assertEquals(tenant.id(), member.tenantId());
    List<DomainEvent> events = tenant.pullEvents();
    assertEquals(1, events.size());
    assertTrue(
        events.get(0) instanceof DomainEvent.MemberInvited invited
            && invited.memberId().equals(member.id())
            && invited.role().equals(Role.OWNER));
    assertTrue(tenant.pullEvents().isEmpty());
  }

  @Test
  void rejectsDuplicateEmail() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    tenant.invite(new Email("owner@acme.example.com"), Role.OWNER);
    IdentityException error =
        assertThrows(
            IdentityException.class,
            () -> tenant.invite(new Email("owner@acme.example.com"), Role.MEMBER));
    assertEquals("DUPLICATE_MEMBER", error.getCode());
  }

  @Test
  void enforcesMemberLimit() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    for (int i = 0; i < Tenant.MAX_MEMBERS; i++) {
      tenant.invite(new Email("m" + i + "@acme.example.com"), Role.MEMBER);
    }
    IdentityException error =
        assertThrows(
            IdentityException.class,
            () -> tenant.invite(new Email("overflow@acme.example.com"), Role.MEMBER));
    assertEquals("MEMBER_LIMIT_REACHED", error.getCode());
  }

  @Test
  void changesRoleAndRaisesEvent() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    Member owner = tenant.invite(new Email("owner@acme.example.com"), Role.OWNER);
    Member viewer = tenant.invite(new Email("viewer@acme.example.com"), Role.VIEWER);
    Member updated = tenant.changeRole(viewer.id(), Role.ADMIN);
    assertEquals(Role.ADMIN, updated.role());
    assertEquals(Role.ADMIN, tenant.member(viewer.id()).orElseThrow().role());
    List<DomainEvent> events = tenant.pullEvents();
    assertEquals(3, events.size());
    assertTrue(
        events.get(2) instanceof DomainEvent.MemberRoleChanged changed
            && changed.from().equals(Role.VIEWER)
            && changed.to().equals(Role.ADMIN)
            && changed.memberId().equals(viewer.id()));
    assertEquals(owner, tenant.changeRole(owner.id(), Role.OWNER));
    assertTrue(tenant.pullEvents().isEmpty());
  }

  @Test
  void changeRoleOfUnknownMemberFails() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    IdentityException error =
        assertThrows(
            IdentityException.class, () -> tenant.changeRole(MemberId.random(), Role.ADMIN));
    assertEquals("MEMBER_NOT_FOUND", error.getCode());
  }

  @Test
  void rejectsInvalidDisplayName() {
    assertThrows(IdentityException.class, () -> Tenant.create(TenantId.of("acme"), "   "));
    assertThrows(
        IdentityException.class, () -> Tenant.create(TenantId.of("acme"), "x".repeat(101)));
  }

  @Test
  void rejectsInvalidTenantId() {
    assertEquals("acme", TenantId.of("acme").value());
    assertEquals("acme-", TenantId.of("acme-").value());
    assertThrows(IdentityException.class, () -> TenantId.of(""));
    assertThrows(IdentityException.class, () -> TenantId.of("Acme"));
    assertThrows(IdentityException.class, () -> TenantId.of("acme_"));
    assertThrows(IdentityException.class, () -> TenantId.of("a".repeat(65)));
    assertThrows(NullPointerException.class, () -> TenantId.of(null));
  }

  @Test
  void parsesMemberIds() {
    MemberId id = MemberId.of("00000000-0000-4000-8000-000000000001");
    assertEquals("00000000-0000-4000-8000-000000000001", id.value().toString());
    IdentityException error =
        assertThrows(IdentityException.class, () -> MemberId.of("not-a-uuid"));
    assertEquals("INVALID_MEMBER_ID", error.getCode());
    assertThrows(NullPointerException.class, () -> MemberId.of(null));
    assertEquals(MemberId.random().value().toString().length(), 36);
  }

  @Test
  void rejectsInvalidEmails() {
    IdentityException error =
        assertThrows(IdentityException.class, () -> new Email("plainaddress"));
    assertEquals("INVALID_EMAIL", error.getCode());
    assertThrows(IdentityException.class, () -> new Email(""));
    assertThrows(IdentityException.class, () -> new Email("a@b@c.example"));
    assertThrows(IdentityException.class, () -> new Email("a @b.example"));
    assertThrows(IdentityException.class, () -> new Email("@b.example"));
    assertThrows(IdentityException.class, () -> new Email("a@"));
    assertThrows(IdentityException.class, () -> new Email("a".repeat(250) + "@b.example"));
    assertThrows(NullPointerException.class, () -> new Email(null));
  }

  @Test
  void membersAreValueObjects() {
    Member member =
        new Member(
            MemberId.of("00000000-0000-4000-8000-000000000001"),
            TenantId.of("acme"),
            new Email("viewer@acme.example.com"),
            Role.VIEWER);
    assertFalse(member.canPerform(Action.DELETE));
    assertTrue(member.canPerform(Action.READ));
    assertEquals(Role.OWNER, member.withRole(Role.OWNER).role());
    assertThrows(NullPointerException.class, () -> member.withRole(null));
    assertThrows(NullPointerException.class, () -> member.canPerform(null));
    assertThrows(
        NullPointerException.class,
        () ->
            new Member(
                MemberId.random(), TenantId.of("acme"), new Email("v@acme.example.com"), null));
  }

  @Test
  void tenantRejectsNullArguments() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    assertThrows(NullPointerException.class, () -> tenant.member(null));
    assertThrows(NullPointerException.class, () -> tenant.invite(null, Role.OWNER));
    assertThrows(
        NullPointerException.class, () -> tenant.invite(new Email("a@acme.example.com"), null));
    assertThrows(NullPointerException.class, () -> tenant.changeRole(null, Role.OWNER));
    assertThrows(NullPointerException.class, () -> tenant.changeRole(MemberId.random(), null));
    assertThrows(NullPointerException.class, () -> Tenant.create(null, "Acme Corp"));
    assertThrows(NullPointerException.class, () -> Tenant.create(TenantId.of("acme"), null));
  }

  @Test
  void memberSnapshotIsUnmodifiable() {
    Tenant tenant = Tenant.create(TenantId.of("acme"), "Acme Corp");
    tenant.invite(new Email("owner@acme.example.com"), Role.OWNER);
    assertTrue(tenant.member(MemberId.random()).isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> tenant.members().clear());
  }
}
