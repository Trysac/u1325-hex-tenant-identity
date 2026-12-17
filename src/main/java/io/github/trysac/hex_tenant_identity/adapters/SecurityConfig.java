package io.github.trysac.hex_tenant_identity.adapters;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Spring Security configuration: a stateless JWT resource server mapped to tenants. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  /** Creates the configuration; Spring processes its {@code @Bean} methods. */
  public SecurityConfig() {}

  /**
   * Configures the filter chain: every request needs a bearer token from a known issuer.
   *
   * @param http the security builder
   * @param jwtDecoder the decoder validating token signatures against the run-time RSA key
   * @param converter the JWT-to-tenant converter
   * @return the filter chain
   * @throws Exception when Spring Security rejects the configuration
   */
  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, JwtDecoder jwtDecoder, TenantJwtAuthenticationConverter converter)
      throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .oauth2ResourceServer(
            oauth ->
                oauth.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(converter)));
    return http.build();
  }

  /**
   * Creates the JWT-to-tenant converter bean.
   *
   * @param mapper the issuer registry
   * @return the converter
   */
  @Bean
  public TenantJwtAuthenticationConverter tenantJwtAuthenticationConverter(
      IssuerTenantMapper mapper) {
    return new TenantJwtAuthenticationConverter(mapper);
  }
}
