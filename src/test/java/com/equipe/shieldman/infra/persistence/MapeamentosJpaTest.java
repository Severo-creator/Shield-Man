package com.equipe.shieldman.infra.persistence;

import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.boot.spi.MetadataImplementor;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class MapeamentosJpaTest {
    static final List<Class<?>> ENTIDADES = List.of(MestreJpa.class, EscudoJpa.class,
            NavInfoJpa.class, PainelJpa.class, InfogramaJpa.class, ContainerJpa.class,
            DocumentoJpa.class, TabelaJpa.class, TabelaRolavelJpa.class, LinhaJpa.class,
            ColunaJpa.class, ValorCampoJpa.class, ValorChanceJpa.class, BancoNomesJpa.class,
            NomeBancoJpa.class, SobrenomeBancoJpa.class);

    static MetadataSources fontes(org.hibernate.service.ServiceRegistry registro) {
        var fontes = new MetadataSources(registro);
        ENTIDADES.forEach(fontes::addAnnotatedClass);
        return fontes;
    }

    @Test
    void todosOsRelacionamentosJpaSaoValidosSemConexaoComBanco() {
        var registro = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false).build();
        try {
            var metadados = (MetadataImplementor) fontes(registro).buildMetadata();
            metadados.validate();
            assertEquals(16, metadados.getEntityBindings().size());
        } finally {
            StandardServiceRegistryBuilder.destroy(registro);
        }
    }

    @Test
    void chavesCompostasComparamTodosOsComponentes() {
        UUID linha = UUID.randomUUID();
        UUID coluna = UUID.randomUUID();
        assertEquals(new ValorCampoId(linha, coluna), new ValorCampoId(linha, coluna));
        assertEquals(new ValorCampoId(linha, coluna).hashCode(), new ValorCampoId(linha, coluna).hashCode());
        assertNotEquals(new ValorCampoId(linha, coluna), new ValorCampoId(coluna, linha));
        assertEquals(new OrdemBancoId(linha, 0), new OrdemBancoId(linha, 0));
        assertEquals(new OrdemBancoId(linha, 0).hashCode(), new OrdemBancoId(linha, 0).hashCode());
        assertNotEquals(new OrdemBancoId(linha, 0), new OrdemBancoId(linha, 1));
        assertNotEquals(new OrdemBancoId(linha, 0), new OrdemBancoId(coluna, 0));
    }
}
