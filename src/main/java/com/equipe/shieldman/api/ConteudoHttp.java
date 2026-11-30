package com.equipe.shieldman.api;

import com.equipe.shieldman.application.InfogramaDados;
import com.equipe.shieldman.domain.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** Contratos HTTP. As classes de domínio não são serializadas diretamente. */
public final class ConteudoHttp {
    private ConteudoHttp() { }

    @Schema(name = "InfogramaPedido", description = "DOCUMENTO: texto. TABELA: colunas e linhas. TABELA_ROLAVEL: também chances. BANCO_NOMES: nomes e sobrenomes. Envie somente os campos do tipo escolhido.")
    public record InfogramaPedido(@NotNull TipoInfograma tipo,
            @NotBlank @Size(max = 150) String titulo, @Size(max = 30000) String texto,
            @Size(max = 10) List<@NotBlank @Size(max = 1000) String> colunas,
            @Size(max = 100) List<@NotNull @Size(max = 10) List<@NotNull @Size(max = 3000) String>> linhas,
            @Size(max = 100) List<@NotNull @Valid ChancePedido> chances,
            @Size(max = 1000) List<@NotBlank @Size(max = 150) String> nomes,
            @Size(max = 1000) List<@NotBlank @Size(max = 150) String> sobrenomes) {
        InfogramaDados comando() {
            return new InfogramaDados(tipo, titulo, texto, colunas, linhas, chances == null ? null : chances.stream()
                    .map(c -> new InfogramaDados.Chance(c.linha(), c.minimo(), c.maximo())).toList(), nomes, sobrenomes);
        }
    }
    @Schema(name = "ChancePedido", description = "Índice da linha começa em zero; limites inclusivos.")
    public record ChancePedido(@NotNull @Min(0) Integer linha, @NotNull @Min(1) Integer minimo,
            @NotNull @Min(1) Integer maximo) { }

    @Schema(name = "ContainerPedido")
    public record ContainerPedido(@NotBlank @Pattern(regexp = EntradaHttp.UUID_REGEX)
            @Schema(format = "uuid") String infogramaId,
            @NotNull @DecimalMin("0") Double x, @NotNull @DecimalMin("0") Double y,
            @NotNull @DecimalMin(value = "0", inclusive = false) Double largura,
            @NotNull @DecimalMin(value = "0", inclusive = false) Double altura) { }

    @Schema(name = "ContainerLayoutPedido", description = "Move e redimensiona o bloco, preservando a informação vinculada.")
    public record LayoutPedido(@NotNull @DecimalMin("0") Double x, @NotNull @DecimalMin("0") Double y,
            @NotNull @DecimalMin(value = "0", inclusive = false) Double largura,
            @NotNull @DecimalMin(value = "0", inclusive = false) Double altura) { }

    public record ColunaResposta(UUID id, String titulo, int ordem) { }
    public record CampoResposta(UUID colunaId, String campo) { }
    public record LinhaResposta(UUID id, int ordem, List<CampoResposta> campos) { }
    public record ChanceResposta(UUID linhaId, int minimo, int maximo) { }
    @Schema(name = "InfogramaResposta")
    public record InfogramaResposta(UUID id, TipoInfograma tipo, String titulo, String texto,
            List<ColunaResposta> colunas, List<LinhaResposta> linhas, List<ChanceResposta> chances,
            List<String> nomes, List<String> sobrenomes) { }
    @Schema(name = "ContainerResposta")
    public record ContainerResposta(UUID id, UUID painelId, UUID infogramaId, double x, double y,
            double largura, double altura, InfogramaResposta infograma) { }
    @Schema(name = "PainelResposta")
    public record PainelResposta(UUID id, UUID escudoId, List<ContainerResposta> containers) { }
    @Schema(name = "NavInfoResposta")
    public record NavInfoResposta(UUID escudoId, List<InfogramaResposta> infogramas) { }
    @Schema(name = "EscudoConteudoResposta")
    public record EscudoConteudoResposta(UUID id, UUID mestreId, String nome, NavInfoResposta navInfo, PainelResposta painel) { }
    public record ResultadoResposta(String resultado) { }

    public static InfogramaResposta resposta(Infograma info) {
        Tabela t = info instanceof Tabela tabela ? tabela : null;
        return new InfogramaResposta(info.getId(), TipoInfograma.de(info), info.getTitulo(),
                info instanceof Documento d ? d.getTexto() : null,
                t == null ? List.of() : t.getColunas().stream().map(c -> new ColunaResposta(c.getId(), c.getTitulo(), c.getOrdem())).toList(),
                t == null ? List.of() : t.getLinhas().stream().map(l -> new LinhaResposta(l.getId(), l.getOrdem(),
                        l.getCampos().stream().map(c -> new CampoResposta(c.getColunaId(), c.getCampo())).toList())).toList(),
                info instanceof TabelaRolavel r ? r.getChances().stream().map(c -> new ChanceResposta(c.getLinhaId(), c.getValorMinimo(), c.getValorMaximo())).toList() : List.of(),
                info instanceof BancoNomes b ? b.getNomes() : List.of(), info instanceof BancoNomes b ? b.getSobrenomes() : List.of());
    }
    public static ContainerResposta resposta(Container c) {
        return new ContainerResposta(c.getId(), c.getPainelId(), c.getInfograma().getId(), c.getX(), c.getY(),
                c.getLargura(), c.getAltura(), resposta(c.getInfograma()));
    }
    public static PainelResposta painel(Escudo e) {
        return new PainelResposta(e.getPainel().getId(), e.getId(), e.getPainel().getContainers().stream().map(ConteudoHttp::resposta).toList());
    }
    public static EscudoConteudoResposta conteudo(Escudo e) {
        return new EscudoConteudoResposta(e.getId(), e.getMestreId(), e.getNome(),
                new NavInfoResposta(e.getId(), e.getNavInfo().listarInfogramas().stream().map(ConteudoHttp::resposta).toList()), painel(e));
    }
}
