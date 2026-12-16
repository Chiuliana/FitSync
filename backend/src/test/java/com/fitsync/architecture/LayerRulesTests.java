package com.fitsync.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.PublicEvent;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Verifies the layers inside each module (specification, sections 4 and 6; NFR-07).
 * <p>
 * These rules work together with {@link ModularityTests}: here we say "domain may only use domain
 * classes", and Spring Modulith adds "and only those of its own module", because another module's
 * domain package is internal to that module.
 * <p>
 * {@code SHARED_KERNEL} is the shared kernel's base package only: domain and application may use its
 * interfaces, never its Spring-based {@code infrastructure}.
 * <p>
 * {@code allowEmptyShould(true)} and {@code withOptionalLayers(true)} let the rules pass while
 * a module has no classes in a layer yet; the rules apply as soon as the first class appears.
 */
@AnalyzeClasses(packages = "com.fitsync", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerRulesTests {

    private static final String DOMAIN = "com.fitsync.*.domain..";
    private static final String APPLICATION = "com.fitsync.*.application..";
    private static final String INFRASTRUCTURE = "com.fitsync.*.infrastructure..";
    private static final String WEB = "com.fitsync.*.web..";
    /** The framework-free part of the shared kernel (its base package, without {@code infrastructure}). */
    private static final String SHARED_KERNEL = "com.fitsync.sharedkernel";

    /** The shared kernel's own API must stay framework-free, because every domain layer depends on it. */
    @ArchTest
    static final ArchRule sharedKernelIsFrameworkFree = classes()
            .that().resideInAPackage(SHARED_KERNEL)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", SHARED_KERNEL)
            .because("domain layers depend on the shared kernel, so Spring must not leak in through it "
                    + "(specification, section 5); only sharedkernel.infrastructure may use Spring");

    /** Events other modules may observe are delivered after the commit, which the router recognises by their type. */
    @ArchTest
    static final ArchRule eventsInContractsArePublic = classes()
            .that().resideInAPackage("com.fitsync.*.contracts..").and().implement(DomainEvent.class)
            .should().implement(PublicEvent.class)
            .andShould().beRecords()
            .because("another module's reaction must not run in the publisher's transaction (ADR 0004)");

    /** Rule 1: the domain imports only the JDK, sharedkernel and domain classes. */
    @ArchTest
    static final ArchRule domainIsFrameworkFree = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", SHARED_KERNEL, DOMAIN)
            .because("the domain must be testable without Spring, JPA or Jackson (specification, section 6, rule 1)")
            .allowEmptyShould(true);

    /** Rule 2: the application layer depends only on the domain and sharedkernel (plus Bean Validation). */
    @ArchTest
    static final ArchRule applicationDependsOnlyOnDomain = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "jakarta.validation..", SHARED_KERNEL, DOMAIN, APPLICATION)
            .because("use cases must not depend on frameworks or adapters (specification, section 6, rule 2)")
            .allowEmptyShould(true);

    /** The direction of the arrows between layers: web → application → domain ← infrastructure. */
    @ArchTest
    static final ArchRule layersPointInwards = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("Domain").definedBy(DOMAIN)
            .layer("Application").definedBy(APPLICATION)
            .layer("Infrastructure").definedBy(INFRASTRUCTURE)
            .layer("Web").definedBy(WEB)
            .whereLayer("Web").mayNotBeAccessedByAnyLayer()
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Web", "Infrastructure")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure");
}
