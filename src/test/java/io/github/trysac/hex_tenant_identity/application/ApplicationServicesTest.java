package io.github.trysac.hex_tenant_identity.application;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.Email;
import io.github.trysac.hex_tenant_identity.domain.IdentityException;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Application-layer tests with a hand-written fake of the outbound port. */
class ApplicationServicesTest {

  private static final class FakeTenantRepository implements TenantRepository {
    private final Map<TenantId, Tenant> tenants = new HashMap<>();

    @Override
    public Optional<Tenant> findById(TenantId id) {
      return Optional.ofNullable(tenants.get(id));
    }

    @Override
    public boolean existsById(TenantId id) {
      return tenants.containsKey(id);
    }

    @Override
    public void save(Tenant tenant) {
      tenants.put(tenant.id(), tenant);
    }
  }

  private FakeTenantRepository tenants;
  private CheckAccessService checkAccess;
  private InviteMemberService inviteMember;
  private ChangeRoleService changeRole;
  private TenantQueryService tenantQuery;
  private Member owner;
  private Member viewer;
  private Member member;

  @BeforeEach
  void setUp() {
    tenants = new FakeTenantRepository();
    Tenant acme = Tenant.create(TenantId.of("acme"), "Acme Corp");
    owner = acme.invite(new Email("owner@acme.example.com"), Role.OWNER);
    viewer = acme.invite(new Email("viewer@acme.example.com"), Role.VIEWER);
    member = acme.invite(new Email("member@acme.example.com"), Role.MEMBER);
    tenants.save(acme);
    checkAccess = new CheckAccessService(tenants);
    inviteMember = new InviteMemberService(tenants);
    changeRole = new ChangeRoleService(tenants);
    tenantQuery = new TenantQueryService(checkAccess, tenants);
  }

  @Test
  void ownerPassesEveryCheck() {
    assertDoesNotThrow(() -> checkAccess.check(TenantId.of("acme"), owner.id(), Action.READ));
    assertDoesNotThrow(() -> checkAccess.check(TenantId.of("acme"), owner.id(), Action.DELETE));
  }

  @Test
  void viewerIsDeniedEverythingButRead() {
    assertDoesNotThrow(() -> checkAccess.check(TenantId.of("acme"), viewer.id(), Action.READ));
    assertDenied(() -> checkAccess.check(TenantId.of("acme"), viewer.id(), Action.DELETE));
    assertDenied(() -> checkAccess.check(TenantId.of("acme"), viewer.id(), Action.INVITE));
  }

  @Test
  void unknownActorIsDenied() {
    assertDenied(() -> checkAccess.check(TenantId.of("acme"), MemberId.random(), Action.READ));
  }

  @Test
  void unknownTenantIsDenied() {
    assertDenied(() -> checkAccess.check(TenantId.of("globex"), owner.id(), Action.READ));
  }

  @Test
  void ownerInvitesAndPersists() {
    Member invited =
        inviteMember.invite(
            TenantId.of("acme"), owner.id(), new Email("new@acme.example.com"), Role.ADMIN);
    assertEquals(Role.ADMIN, invited.role());
    assertEquals(4, tenants.findById(TenantId.of("acme")).orElseThrow().members().size());
  }

  @Test
  void viewerCannotInvite() {
    assertDenied(
        () ->
            inviteMember.invite(
                TenantId.of("acme"), viewer.id(), new Email("new@acme.example.com"), Role.MEMBER));
  }

  @Test
  void inviteIntoMissingTenantIsDenied() {
    assertDenied(
        () ->
            inviteMember.invite(
                TenantId.of("globex"),
                owner.id(),
                new Email("new@globex.example.com"),
                Role.MEMBER));
  }

  @Test
  void duplicateInviteSurfacesDomainError() {
    IdentityException error =
        assertThrows(
            IdentityException.class,
            () ->
                inviteMember.invite(
                    TenantId.of("acme"),
                    owner.id(),
                    new Email("owner@acme.example.com"),
                    Role.MEMBER));
    assertEquals("DUPLICATE_MEMBER", error.getCode());
  }

  @Test
  void ownerChangesRoleAndPersists() {
    Member updated =
        changeRole.changeRole(TenantId.of("acme"), owner.id(), viewer.id(), Role.MEMBER);
    assertEquals(Role.MEMBER, updated.role());
    assertEquals(
        Role.MEMBER,
        tenants
            .findById(TenantId.of("acme"))
            .orElseThrow()
            .member(viewer.id())
            .orElseThrow()
            .role());
  }

  @Test
  void memberCannotChangeRoles() {
    assertDenied(
        () -> changeRole.changeRole(TenantId.of("acme"), member.id(), viewer.id(), Role.ADMIN));
  }

  @Test
  void actorsCannotChangeTheirOwnRole() {
    assertDenied(
        () -> changeRole.changeRole(TenantId.of("acme"), owner.id(), owner.id(), Role.MEMBER));
  }

  @Test
  void changingAnUnknownMemberSurfacesDomainError() {
    IdentityException error =
        assertThrows(
            IdentityException.class,
            () ->
                changeRole.changeRole(
                    TenantId.of("acme"), owner.id(), MemberId.random(), Role.ADMIN));
    assertEquals("MEMBER_NOT_FOUND", error.getCode());
  }

  @Test
  void queryReturnsReadModels() {
    TenantView view = tenantQuery.view(TenantId.of("acme"), viewer.id());
    assertEquals("acme", view.tenantId());
    assertEquals("Acme Corp", view.displayName());
    assertEquals(3, view.memberCount());
    assertEquals(3, tenantQuery.members(TenantId.of("acme"), viewer.id()).size());
  }

  @Test
  void queryOfMissingTenantIsDenied() {
    assertDenied(() -> tenantQuery.view(TenantId.of("globex"), owner.id()));
    assertDenied(() -> tenantQuery.members(TenantId.of("globex"), owner.id()));
  }

  private static void assertDenied(Runnable action) {
    AccessDeniedException error = assertThrows(AccessDeniedException.class, action::run);
    assertEquals("ACCESS_DENIED", error.getCode());
  }
}
