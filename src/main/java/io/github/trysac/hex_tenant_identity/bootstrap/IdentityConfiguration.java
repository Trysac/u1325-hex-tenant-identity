package io.github.trysac.hex_tenant_identity.bootstrap;

import io.github.trysac.hex_tenant_identity.adapters.InMemoryTenantRepository;
import io.github.trysac.hex_tenant_identity.adapters.IssuerTenantMapper;
import io.github.trysac.hex_tenant_identity.application.ChangeRoleService;
import io.github.trysac.hex_tenant_identity.application.CheckAccessService;
import io.github.trysac.hex_tenant_identity.application.InviteMemberService;
import io.github.trysac.hex_tenant_identity.application.TenantQueryService;
import io.github.trysac.hex_tenant_identity.application.port.ChangeRoleUseCase;
import io.github.trysac.hex_tenant_identity.application.port.CheckAccessUseCase;
import io.github.trysac.hex_tenant_identity.application.port.InviteMemberUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantQueryUseCase;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.domain.Email;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Wiring of the hexagonal application: adapters, use cases and the run-time RSA key.
 *
 * <p>The RSA key pair is generated at start-up and never stored; tokens are signed with it at run
 * time.
 */
@Configuration
public class IdentityConfiguration {

  /** Creates the wiring; Spring processes its {@code @Bean} methods. */
  public IdentityConfiguration() {}

  /** Token issuer of the demo tenant {@code acme}. */
  public static final String ACME_ISSUER = "https://acme.example.com";

  /** Token issuer of the demo tenant {@code globex}. */
  public static final String GLOBEX_ISSUER = "https://globex.example.com";

  /** Token issuer registered for a tenant that does not exist. */
  public static final String INITECH_ISSUER = "https://initech.example.com";

  /** Provides the bounded in-memory repository, seeded with the demo tenants. */
  @Bean
  TenantRepository tenantRepository() {
    InMemoryTenantRepository repository = new InMemoryTenantRepository();
    Tenant acme = Tenant.create(TenantId.of("acme"), "Acme Corp");
    acme.invite(new Email("owner@acme.example.com"), Role.OWNER);
    acme.invite(new Email("admin@acme.example.com"), Role.ADMIN);
    acme.invite(new Email("member@acme.example.com"), Role.MEMBER);
    acme.invite(new Email("viewer@acme.example.com"), Role.VIEWER);
    repository.save(acme);
    Tenant globex = Tenant.create(TenantId.of("globex"), "Globex Corporation");
    globex.invite(new Email("owner@globex.example.com"), Role.OWNER);
    repository.save(globex);
    return repository;
  }

  /** Registers the known issuers. */
  @Bean
  IssuerTenantMapper issuerTenantMapper() {
    IssuerTenantMapper mapper = new IssuerTenantMapper();
    mapper.register(ACME_ISSUER, TenantId.of("acme"));
    mapper.register(GLOBEX_ISSUER, TenantId.of("globex"));
    mapper.register(INITECH_ISSUER, TenantId.of("initech"));
    return mapper;
  }

  /** Wires the access-check use case. */
  @Bean
  CheckAccessUseCase checkAccessUseCase(TenantRepository tenants) {
    return new CheckAccessService(tenants);
  }

  /** Wires the invite use case. */
  @Bean
  InviteMemberUseCase inviteMemberUseCase(TenantRepository tenants) {
    return new InviteMemberService(tenants);
  }

  /** Wires the role-change use case. */
  @Bean
  ChangeRoleUseCase changeRoleUseCase(TenantRepository tenants) {
    return new ChangeRoleService(tenants);
  }

  /** Wires the tenant read use case. */
  @Bean
  TenantQueryUseCase tenantQueryUseCase(CheckAccessUseCase checkAccess, TenantRepository tenants) {
    return new TenantQueryService(checkAccess, tenants);
  }

  /** Generates the RSA key pair at run time; it is never stored. */
  @Bean
  KeyPair rsaKeyPair() throws NoSuchAlgorithmException {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    return generator.generateKeyPair();
  }

  /** Validates bearer tokens against the run-time RSA public key. */
  @Bean
  JwtDecoder jwtDecoder(KeyPair keyPair) {
    return NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic()).build();
  }
}
