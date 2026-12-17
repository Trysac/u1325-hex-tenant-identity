package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.domain.IdentityException;
import io.github.trysac.hex_tenant_identity.domain.MemberId;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.util.List;
import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;

/** Converts a validated JWT into a {@link TenantPrincipal} authentication. */
public final class TenantJwtAuthenticationConverter
    implements Converter<Jwt, AbstractAuthenticationToken> {

  private final IssuerTenantMapper issuers;

  /**
   * Creates the converter.
   *
   * @param issuers the issuer-to-tenant registry
   */
  public TenantJwtAuthenticationConverter(IssuerTenantMapper issuers) {
    this.issuers = Objects.requireNonNull(issuers, "issuers");
  }

  /**
   * Maps the token issuer to a tenant; tokens from unknown issuers are rejected.
   *
   * @param jwt the validated token
   * @return the authentication carrying the tenant principal
   * @throws OAuth2AuthenticationException when the issuer is unknown or the subject is missing
   */
  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {
    // The issuer is read as a string claim so the mapper always receives the plain "iss" value.
    String issuer = jwt.getClaimAsString("iss");
    TenantId tenantId =
        issuers.tenantOfIssuer(issuer).orElseThrow(TenantJwtAuthenticationConverter::unknownIssuer);
    String subject = jwt.getSubject();
    if (subject == null || subject.isBlank()) {
      throw new OAuth2AuthenticationException(
          new OAuth2Error("invalid_token", "token has no subject", null), "token has no subject");
    }
    MemberId memberId;
    try {
      memberId = MemberId.of(subject);
    } catch (IdentityException e) {
      throw new OAuth2AuthenticationException(
          new OAuth2Error("invalid_token", "token subject is not a member id", null),
          "token subject is not a member id");
    }
    return new UsernamePasswordAuthenticationToken(
        new TenantPrincipal(tenantId, memberId, issuer), jwt, List.of());
  }

  private static OAuth2AuthenticationException unknownIssuer() {
    return new OAuth2AuthenticationException(
        new OAuth2Error("invalid_token", "unknown token issuer", null), "unknown token issuer");
  }
}
