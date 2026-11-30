package br.ucs.dante.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

class ArquiteturaTest {
    private final JavaClasses classes = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("br.ucs.dante");

    @Test
    void modelosNaoDevemDependerDaInterfaceOuPersistencia() {
        noClasses().that().resideInAPackage("..model..")
            .should().dependOnClassesThat().resideInAnyPackage("javafx..", "java.sql..",
                "..controller..", "..repository..", "..service..", "..ui..")
            .check(classes);
    }

    @Test
    void repositoriosNaoDevemDependerDaInterfaceOuServicos() {
        noClasses().that().resideInAPackage("..repository..")
            .should().dependOnClassesThat().resideInAnyPackage("javafx..", "..controller..", "..ui..", "..service..")
            .check(classes);
    }

    @Test
    void servicosNaoDevemDependerDaInterface() {
        noClasses().that().resideInAPackage("..service..")
            .should().dependOnClassesThat().resideInAnyPackage("javafx..", "..controller..", "..ui..")
            .check(classes);
    }

    @Test
    void codigoDeProducaoNaoDeveDefinirMetodosEstaticos() {
        // javac pode gerar métodos sintéticos estáticos para lambdas.
        noMethods().that().haveNameNotMatching("lambda\\$.*")
            .should().beStatic().check(classes);
    }
}
