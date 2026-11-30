package com.equipe.shieldman.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Analisa bytecode de produção: imports usados em campos, métodos e anotações. */
class ArquiteturaTest {
    private static final String DOMINIO = "com.equipe.shieldman.domain..";
    private static final String APLICACAO = "com.equipe.shieldman.application..";
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.equipe.shieldman.domain", "com.equipe.shieldman.application");

    @Test
    void dominioDependeSomenteDeJavaEDoProprioDominio() {
        ArchRule pacotes = classes().that().resideInAPackage(DOMINIO).should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", DOMINIO)
                .because("o domínio deve permanecer independente de framework, adaptadores e gRPC");
        CompositeArchRule.of(pacotes).and(proibirBancoEHttp(DOMINIO)).check(CLASSES);
    }

    @Test
    void casosDeUsoDependemSomenteDeJavaDominioEAplicacao() {
        ArchRule pacotes = classes().that().resideInAPackage(APLICACAO).should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", DOMINIO, APLICACAO)
                .because("casos de uso acessam infraestrutura por interfaces");
        CompositeArchRule.of(pacotes).and(proibirBancoEHttp(APLICACAO)).check(CLASSES);
    }

    private static ArchRule proibirBancoEHttp(String pacote) {
        return noClasses().that().resideInAPackage(pacote).should().dependOnClassesThat()
                .resideInAnyPackage("java.sql..", "javax.sql..", "java.net.http..")
                .because("JDBC e clientes HTTP são responsabilidades dos adaptadores");
    }
}
