package io.github.trysac.hex_tenant_identity.adapters;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.github.trysac.hex_tenant_identity.application.port.TenantRepository;
import io.github.trysac.hex_tenant_identity.bootstrap.IdentityApplication;
import io.github.trysac.hex_tenant_identity.bootstrap.IdentityConfiguration;
import io.github.trysac.hex_tenant_identity.domain.Role;
import io.github.trysac.hex_tenant_identity.domain.Tenant;
import io.github.trysac.hex_tenant_identity.domain.TenantId;
import java.security.KeyPair;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests of the HTTP adapter. Test tokens are signed at run time with the generated RSA
 * key and never stored; every test runs offline.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@SpringBootTest(classes = IdentityApplication.class)
@AutoConfigureMockMvc
class WebApiIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private KeyPair keyPair;
  @Autowired private TenantRepository tenants;

  @Test
  void memberOfAcmeGets403OnEveryResourceOfGlobex() throws Exception {
    String globexOwner = memberIdOf("globex", "owner@globex.example.com");
    for (Role role : Role.values()) {
      String bearer = bearer(IdentityConfiguration.ACME_ISSUER, memberIdOf("acme", emailOf(role)));
      mockMvc
          .perform(get("/tenants/globex").header("Authorization", bearer))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(get("/tenants/globex/members").header("Authorization", bearer))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(
              post("/tenants/globex/members")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"email\":\"new@globex.example.com\",\"role\":\"MEMBER\"}")
                  .header("Authorization", bearer))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(
              put("/tenants/globex/members/" + globexOwner + "/role")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"role\":\"ADMIN\"}")
                  .header("Authorization", bearer))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void ownerReadsTenantAndMembers() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tenantId").value("acme"))
        .andExpect(jsonPath("$.displayName").value("Acme Corp"))
        .andExpect(jsonPath("$.memberCount").value(4));
    mockMvc
        .perform(get("/tenants/acme/members").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(4)));
  }

  @Test
  void viewerCanRead() throws Exception {
    String bearer = acmeBearer("viewer@acme.example.com");
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.memberCount").value(4));
  }

  @Test
  void ownerInvitesMember() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(
            post("/tenants/acme/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"new@acme.example.com\",\"role\":\"MEMBER\"}")
                .header("Authorization", bearer))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("MEMBER"))
        .andExpect(jsonPath("$.email").value("new@acme.example.com"));
  }

  @Test
  void viewerCannotInvite() throws Exception {
    String bearer = acmeBearer("viewer@acme.example.com");
    mockMvc
        .perform(
            post("/tenants/acme/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"new@acme.example.com\",\"role\":\"MEMBER\"}")
                .header("Authorization", bearer))
        .andExpect(status().isForbidden());
  }

  @Test
  void memberCannotChangeRoles() throws Exception {
    String bearer = acmeBearer("member@acme.example.com");
    String target = memberIdOf("acme", "viewer@acme.example.com");
    mockMvc
        .perform(
            put("/tenants/acme/members/" + target + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}")
                .header("Authorization", bearer))
        .andExpect(status().isForbidden());
  }

  @Test
  void ownerChangesRole() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    String target = memberIdOf("acme", "viewer@acme.example.com");
    mockMvc
        .perform(
            put("/tenants/acme/members/" + target + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"MEMBER\"}")
                .header("Authorization", bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("MEMBER"));
  }

  @Test
  void unknownIssuerIsRejectedWith401() throws Exception {
    String bearer =
        bearer("https://unknown.example.com", memberIdOf("acme", "owner@acme.example.com"));
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", bearer))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void missingSubjectIsRejectedWith401() throws Exception {
    String bearer = bearerWithoutSubject(IdentityConfiguration.ACME_ISSUER);
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", bearer))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void requestWithoutTokenIsRejectedWith401() throws Exception {
    mockMvc.perform(get("/tenants/acme")).andExpect(status().isUnauthorized());
  }

  @Test
  void garbageTokenIsRejectedWith401() throws Exception {
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", "Bearer garbage"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void expiredTokenIsRejectedWith401() throws Exception {
    String bearer =
        bearer(
            IdentityConfiguration.ACME_ISSUER,
            memberIdOf("acme", "owner@acme.example.com"),
            Instant.parse("2020-01-01T00:00:00Z"));
    mockMvc
        .perform(get("/tenants/acme").header("Authorization", bearer))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void validTokenForMissingTenantIsForbidden() throws Exception {
    String bearer =
        bearer(IdentityConfiguration.INITECH_ISSUER, "00000000-0000-4000-8000-000000000001");
    mockMvc
        .perform(get("/tenants/initech").header("Authorization", bearer))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidTenantIdIsRejected() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(get("/tenants/Acme").header("Authorization", bearer))
        .andExpect(status().isBadRequest());
  }

  @Test
  void unknownButWellFormedTenantsAreForbidden() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(get("/tenants/acme-").header("Authorization", bearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/tenants/1acme").header("Authorization", bearer))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidInviteBodyIsRejected() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(
            post("/tenants/acme/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"new@acme.example.com\",\"role\":\"CHIEF\"}")
                .header("Authorization", bearer))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/tenants/acme/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}")
                .header("Authorization", bearer))
        .andExpect(status().isBadRequest());
  }

  @Test
  void duplicateInviteIsRejected() throws Exception {
    String bearer = acmeBearer("owner@acme.example.com");
    mockMvc
        .perform(
            post("/tenants/acme/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"owner@acme.example.com\",\"role\":\"MEMBER\"}")
                .header("Authorization", bearer))
        .andExpect(status().isBadRequest());
  }

  @Test
  void issuerMapperRegistersLooksUpAndIsBounded() {
    IssuerTenantMapper mapper = new IssuerTenantMapper();
    mapper.register("https://acme.example.com", TenantId.of("acme"));
    assertTrue(mapper.tenantOfIssuer("https://acme.example.com").isPresent());
    assertTrue(mapper.tenantOfIssuer("https://globex.example.com").isEmpty());
    assertTrue(mapper.tenantOfIssuer(null).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> mapper.register("   ", TenantId.of("acme")));
    for (int i = 0; i < IssuerTenantMapper.MAX_ISSUERS - 1; i++) {
      mapper.register("https://issuer" + i + ".example.com", TenantId.of("tenant" + i));
    }
    assertThrows(
        IllegalStateException.class,
        () -> mapper.register("https://one-too-many.example.com", TenantId.of("overflow")));
    mapper.register("https://acme.example.com", TenantId.of("acme2"));
    assertThrows(NullPointerException.class, () -> mapper.register(null, TenantId.of("acme")));
    assertThrows(NullPointerException.class, () -> mapper.register("https://x.example.com", null));
  }

  @Test
  void inMemoryRepositoryEvictsOldestWhenFull() {
    InMemoryTenantRepository repository = new InMemoryTenantRepository();
    for (int i = 0; i <= InMemoryTenantRepository.MAX_TENANTS; i++) {
      repository.save(Tenant.create(TenantId.of("tenant" + i), "Tenant " + i));
    }
    assertTrue(repository.findById(TenantId.of("tenant0")).isEmpty());
    assertFalse(repository.existsById(TenantId.of("tenant0")));
    String newest = "tenant" + InMemoryTenantRepository.MAX_TENANTS;
    assertTrue(repository.findById(TenantId.of(newest)).isPresent());
    assertTrue(repository.existsById(TenantId.of(newest)));
    assertThrows(NullPointerException.class, () -> repository.findById(null));
    assertThrows(NullPointerException.class, () -> repository.existsById(null));
    assertThrows(NullPointerException.class, () -> repository.save(null));
  }

  private String acmeBearer(String email) {
    return bearer(IdentityConfiguration.ACME_ISSUER, memberIdOf("acme", email));
  }

  private String bearer(String issuer, String subject) {
    return bearer(issuer, subject, Instant.parse("2030-01-01T00:00:00Z"));
  }

  private String bearer(String issuer, String subject, Instant expiration) {
    try {
      SignedJWT token =
          new SignedJWT(
              new JWSHeader.Builder(JWSAlgorithm.RS256).build(),
              new JWTClaimsSet.Builder()
                  .issuer(issuer)
                  .subject(subject)
                  .issueTime(Date.from(Instant.parse("2024-01-01T00:00:00Z")))
                  .expirationTime(Date.from(expiration))
                  .build());
      token.sign(new RSASSASigner(keyPair.getPrivate()));
      return "Bearer " + token.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException("could not sign the test token", e);
    }
  }

  private String bearerWithoutSubject(String issuer) {
    try {
      SignedJWT token =
          new SignedJWT(
              new JWSHeader.Builder(JWSAlgorithm.RS256).build(),
              new JWTClaimsSet.Builder()
                  .issuer(issuer)
                  .expirationTime(Date.from(Instant.parse("2030-01-01T00:00:00Z")))
                  .build());
      token.sign(new RSASSASigner(keyPair.getPrivate()));
      return "Bearer " + token.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException("could not sign the test token", e);
    }
  }

  private String memberIdOf(String tenantId, String email) {
    return tenants.findById(TenantId.of(tenantId)).orElseThrow().members().stream()
        .filter(current -> current.email().value().equals(email))
        .map(current -> current.id().value().toString())
        .findFirst()
        .orElseThrow();
  }

  private static String emailOf(Role role) {
    return switch (role) {
      case OWNER -> "owner@acme.example.com";
      case ADMIN -> "admin@acme.example.com";
      case MEMBER -> "member@acme.example.com";
      case VIEWER -> "viewer@acme.example.com";
    };
  }
}
