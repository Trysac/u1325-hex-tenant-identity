package io.github.trysac.hex_tenant_identity.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the demo application; the library itself needs no runtime. */
@SpringBootApplication(scanBasePackages = "io.github.trysac.hex_tenant_identity")
public class IdentityApplication {

  /** Creates the application bootstrap. */
  public IdentityApplication() {}

  /**
   * Starts the demo application.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(IdentityApplication.class, args);
  }
}
