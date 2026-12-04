package com.alza36;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Code is laid out by layer first (api / service / model), then by feature (catalog, learning, …).
 * This test keeps that layout intact; our safety net before splitting into microservices.
 */
class ArchitectureTests {

    private static final String BASE = "com.alza36";
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE);

    /** api → service → model; no dependency in the other direction, controllers go to services, not repositories. */
    @Test
    void layersDependOnlyDownwards() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("api").definedBy(BASE + ".api..")
                .layer("service").definedBy(BASE + ".service..")
                .layer("model").definedBy(BASE + ".model..")
                .whereLayer("api").mayNotBeAccessedByAnyLayer()
                .whereLayer("service").mayOnlyBeAccessedByLayers("api")
                .whereLayer("model").mayOnlyBeAccessedByLayers("api", "service")
                .check(CLASSES);
    }

    /** Only a feature's own services access its internal package (repositories, LLM details, config). */
    @Test
    void internalPackagesStayInsideTheirFeature() {
        var features = CLASSES.getPackage(BASE + ".service").getSubpackages().stream()
                .map(JavaPackage::getName)
                .toList();
        assertThat(features).isNotEmpty();
        for (String feature : features) {
            classes().that().resideInAPackage(feature + ".internal..")
                    .should().onlyBeAccessed().byClassesThat().resideInAPackage(feature + "..")
                    .allowEmptyShould(true)
                    .check(CLASSES);
        }
    }

    /** Features (across layers) have no cyclic dependencies. */
    @Test
    void featuresAreFreeOfCycles() {
        slices().matching(BASE + ".(api|service|model).(*)..").namingSlices("$2")
                .should().beFreeOfCycles()
                .check(CLASSES);
    }

    /** SQL only in repositories: services reach data through repositories. */
    @Test
    void onlyRepositoriesTalkToTheDatabase() {
        noClasses().that().areNotAnnotatedWith(Repository.class)
                .should().dependOnClassesThat().belongToAnyOf(JdbcClient.class, JdbcTemplate.class)
                .check(CLASSES);
    }

    /** shared is only technical common code; it knows no layer or feature. */
    @Test
    void sharedKnowsNoFeature() {
        noClasses().that().resideInAPackage(BASE + ".shared..")
                .should().dependOnClassesThat().resideInAnyPackage(BASE + ".api..", BASE + ".service..", BASE + ".model..")
                .check(CLASSES);
    }
}
