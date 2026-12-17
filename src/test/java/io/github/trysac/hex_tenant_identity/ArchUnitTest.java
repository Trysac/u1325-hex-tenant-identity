package io.github.trysac.hex_tenant_identity;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Layer rules of the hexagonal architecture; they run in the local gate and in make ci. */
@AnalyzeClasses(
    packages = "io.github.trysac.hex_tenant_identity",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchUnitTest {

  @ArchTest
  static final ArchRule domainIsFrameworkFree =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..application..",
              "..adapters..",
              "..bootstrap..",
              "org.springframework..",
              "jakarta..",
              "com.fasterxml..");

  @ArchTest
  static final ArchRule applicationOnlyDependsOnDomain =
      classes()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveNameNotMatching(".*Test.*")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("..application..", "..domain..", "java..");

  @ArchTest
  static final ArchRule portsAreInterfaces =
      classes().that().resideInAPackage("..application.port..").should().beInterfaces();

  @ArchTest
  static final ArchRule adaptersAreNeverCalledInward =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..", "..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..adapters..");

  @ArchTest
  static final ArchRule bootstrapIsTheOnlyLayerWiringAdapters =
      classes()
          .that()
          .resideInAPackage("..bootstrap..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(
              "..domain..",
              "..application..",
              "..adapters..",
              "..bootstrap..",
              "java..",
              "org.springframework..");
}
