package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.application.MemberView;
import io.github.trysac.hex_tenant_identity.application.TenantView;
import io.github.trysac.hex_tenant_identity.application.port.ChangeRoleUseCase;
import io.github.trysac.hex_tenant_identity.application.port.CheckAccessUseCase;
import io.github.trysac.hex_tenant_identity.application.port.InviteMemberUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantQueryUseCase;
import io.github.trysac.hex_tenant_identity.domain.Action;
import io.github.trysac.hex_tenant_identity.domain.Email;
import io.github.trysac.hex_tenant_identity.domain.Member;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Inbound HTTP adapter exposing tenant resources under {@code /tenants/{tenantId}}. */
@RestController
public class TenantController {

  private final CheckAccessUseCase checkAccess;
  private final InviteMemberUseCase inviteMember;
  private final ChangeRoleUseCase changeRole;
  private final TenantQueryUseCase tenantQuery;

  /**
   * Creates the adapter.
   *
   * @param checkAccess the access-check use case
   * @param inviteMember the invite use case
   * @param changeRole the role-change use case
   * @param tenantQuery the tenant read use case
   */
  public TenantController(
      CheckAccessUseCase checkAccess,
      InviteMemberUseCase inviteMember,
      ChangeRoleUseCase changeRole,
      TenantQueryUseCase tenantQuery) {
    this.checkAccess = Objects.requireNonNull(checkAccess, "checkAccess");
    this.inviteMember = Objects.requireNonNull(inviteMember, "inviteMember");
    this.changeRole = Objects.requireNonNull(changeRole, "changeRole");
    this.tenantQuery = Objects.requireNonNull(tenantQuery, "tenantQuery");
  }

  /**
   * Body of an invite request.
   *
   * @param email the invitee address
   * @param role the granted role
   */
  public record InviteRequest(String email, String role) {}

  /**
   * Body of a role-change request.
   *
   * @param role the new role
   */
  public record RoleRequest(String role) {}

  /**
   * Returns the read model of one tenant.
   *
   * @param tenantId the tenant identifier from the path
   * @param principal the authenticated tenant principal
   * @return the tenant read model
   */
  @GetMapping("/tenants/{tenantId}")
  public TenantView view(
      @PathVariable("tenantId") String tenantId,
      @AuthenticationPrincipal TenantPrincipal principal) {
    TenantId id = TenantId.of(tenantId);
    checkAccess.check(id, principal.memberId(), Action.READ);
    return tenantQuery.view(id, principal.memberId());
  }

  /**
   * Returns the members of one tenant.
   *
   * @param tenantId the tenant identifier from the path
   * @param principal the authenticated tenant principal
   * @return the member read models
   */
  @GetMapping("/tenants/{tenantId}/members")
  public List<MemberView> members(
      @PathVariable("tenantId") String tenantId,
      @AuthenticationPrincipal TenantPrincipal principal) {
    TenantId id = TenantId.of(tenantId);
    checkAccess.check(id, principal.memberId(), Action.READ);
    return tenantQuery.members(id, principal.memberId());
  }

  /**
   * Invites a member.
   *
   * @param tenantId the tenant identifier from the path
   * @param request the invite body
   * @param principal the authenticated tenant principal
   * @return the invited member, with status 201
   */
  @PostMapping("/tenants/{tenantId}/members")
  public ResponseEntity<MemberView> invite(
      @PathVariable("tenantId") String tenantId,
      @RequestBody InviteRequest request,
      @AuthenticationPrincipal TenantPrincipal principal) {
    TenantId id = TenantId.of(tenantId);
    checkAccess.check(id, principal.memberId(), Action.INVITE);
    if (request.email() == null) {
      throw new IllegalArgumentException("email is required");
    }
    Member invited =
        inviteMember.invite(
            id, principal.memberId(), new Email(request.email()), parseRole(request.role()));
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            new MemberView(
                invited.id().value().toString(), invited.email().value(), invited.role().name()));
  }

  /**
   * Changes the role of a member.
   *
   * @param tenantId the tenant identifier from the path
   * @param memberId the member identifier from the path
   * @param request the role-change body
   * @param principal the authenticated tenant principal
   * @return the updated member read model
   */
  @PutMapping("/tenants/{tenantId}/members/{memberId}/role")
  public MemberView updateRole(
      @PathVariable("tenantId") String tenantId,
      @PathVariable("memberId") String memberId,
      @RequestBody RoleRequest request,
      @AuthenticationPrincipal TenantPrincipal principal) {
    TenantId id = TenantId.of(tenantId);
    checkAccess.check(id, principal.memberId(), Action.UPDATE);
    Member updated =
        changeRole.changeRole(
            id, principal.memberId(), MemberId.of(memberId), parseRole(request.role()));
    return new MemberView(
        updated.id().value().toString(), updated.email().value(), updated.role().name());
  }

  private static Role parseRole(String role) {
    if (role == null || role.isBlank()) {
      throw new IllegalArgumentException("role is required");
    }
    return Role.valueOf(role.strip().toUpperCase(Locale.ROOT));
  }
}
