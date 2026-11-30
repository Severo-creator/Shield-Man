package com.equipe.shieldman.api;

import com.equipe.shieldman.application.GerenciarConteudos;
import com.equipe.shieldman.domain.model.TipoInfograma;
import com.equipe.shieldman.api.ConteudoHttp.*;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.eclipse.microprofile.openapi.annotations.parameters.*;
import org.eclipse.microprofile.openapi.annotations.media.*;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.responses.*;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import java.util.List;

@Path("/escudos/{escudoId}")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Informações e painel", description = "Biblioteca exclusiva de cada escudo (NavInfo) e blocos que referenciam essas informações (Container).")
@APIResponses({
    @APIResponse(responseCode = "400", description = "Entrada inválida.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "404", description = "Escudo ou recurso não encontrado neste escudo.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "409", description = "Conflito: informação já no painel, troca de tipo ou sorteio sem configuração.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "415", description = "Envie um corpo application/json.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "500", description = "Falha interna inesperada.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class)))
})
public class ConteudoResource {
    private final GerenciarConteudos conteudos;
    @Inject com.equipe.shieldman.application.GerarNPC gerarNPC;
    @Inject
    public ConteudoResource(GerenciarConteudos conteudos) { this.conteudos = conteudos; }

    private static TipoInfograma tipo(String valor) {
        if (valor == null) { return null; }
        try { return TipoInfograma.valueOf(valor); }
        catch (IllegalArgumentException erro) { throw new IllegalArgumentException("tipo deve ser DOCUMENTO, TABELA, TABELA_ROLAVEL ou BANCO_NOMES."); }
    }

    @GET
    @Path("/conteudo")
    @Operation(operationId = "consultarConteudo", summary = "Consultar biblioteca e painel do escudo")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = EscudoConteudoResposta.class)))
    public EscudoConteudoResposta consultarConteudo(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId) {
        return ConteudoHttp.conteudo(conteudos.consultar(EntradaHttp.uuid(escudoId)));
    }

    @GET
    @Path("/navinfo")
    @Operation(operationId = "consultarNavInfo", summary = "Consultar a biblioteca do escudo com paginação")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = NavInfoResposta.class)))
    public NavInfoResposta consultarNavInfo(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @QueryParam("titulo") @Size(max = 150) String titulo,
            @Parameter(schema = @Schema(enumeration = {"DOCUMENTO", "TABELA", "TABELA_ROLAVEL", "BANCO_NOMES"})) @QueryParam("tipo") String tipo,
            @Parameter(schema = @Schema(type = SchemaType.INTEGER, minimum = "0", defaultValue = "0")) @QueryParam("pagina") @DefaultValue("0") @Min(0) int pagina,
            @Parameter(schema = @Schema(type = SchemaType.INTEGER, minimum = "1", maximum = "100", defaultValue = "20")) @QueryParam("tamanho") @DefaultValue("20") @Min(1) @Max(100) int tamanho, @Context UriInfo uri) {
        EntradaHttp.parametros(uri); return new NavInfoResposta(EntradaHttp.uuid(escudoId), conteudos.listar(EntradaHttp.uuid(escudoId), titulo, tipo(tipo), pagina, tamanho).stream().map(ConteudoHttp::resposta).toList());
    }

    @GET
    @Path("/infogramas")
    @Operation(operationId = "listarInfogramas", summary = "Listar informações do escudo com filtros e paginação")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(type = SchemaType.ARRAY, implementation = InfogramaResposta.class)))
    public List<InfogramaResposta> listarInfogramas(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @QueryParam("titulo") @Size(max = 150) String titulo,
            @Parameter(schema = @Schema(enumeration = {"DOCUMENTO", "TABELA", "TABELA_ROLAVEL", "BANCO_NOMES"})) @QueryParam("tipo") String tipo,
            @Parameter(schema = @Schema(type = SchemaType.INTEGER, minimum = "0", defaultValue = "0")) @QueryParam("pagina") @DefaultValue("0") @Min(0) int pagina,
            @Parameter(schema = @Schema(type = SchemaType.INTEGER, minimum = "1", maximum = "100", defaultValue = "20")) @QueryParam("tamanho") @DefaultValue("20") @Min(1) @Max(100) int tamanho, @Context UriInfo uri) {
        EntradaHttp.parametros(uri); return conteudos.listar(EntradaHttp.uuid(escudoId), titulo, tipo(tipo), pagina, tamanho).stream().map(ConteudoHttp::resposta).toList();
    }

    @GET
    @Path("/infogramas/{id}")
    @Operation(operationId = "buscarInfograma", summary = "Consultar uma informação da biblioteca")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = InfogramaResposta.class)))
    public InfogramaResposta buscarInfograma(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id) {
        return ConteudoHttp.resposta(conteudos.buscar(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id)));
    }

    @POST
    @Path("/infogramas")
    @Operation(operationId = "criarInfograma", summary = "Criar uma informação na biblioteca")
    @APIResponse(responseCode = "201", description = "Criado.", headers = @Header(name = "Location", schema = @Schema(type = SchemaType.STRING, format = "uri")), content = @Content(mediaType = "application/json", schema = @Schema(implementation = InfogramaResposta.class)))
    public Response criarInfograma(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId,
            @RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = InfogramaPedido.class), examples = {
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Documento", value = "{\"tipo\":\"DOCUMENTO\",\"titulo\":\"Resumo da sessão\",\"texto\":\"O grupo chegou à taverna.\"}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Tabela", value = "{\"tipo\":\"TABELA\",\"titulo\":\"Itens\",\"colunas\":[\"Item\",\"Preço\"],\"linhas\":[[\"Corda\",\"2 PO\"]]}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Tabela rolável", value = "{\"tipo\":\"TABELA_ROLAVEL\",\"titulo\":\"Encontros\",\"colunas\":[\"Criatura\"],\"linhas\":[[\"Goblin\"],[\"Lobo\"]],\"chances\":[{\"linha\":0,\"minimo\":1,\"maximo\":3},{\"linha\":1,\"minimo\":4,\"maximo\":6}]}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Banco de nomes", value = "{\"tipo\":\"BANCO_NOMES\",\"titulo\":\"Nomes\",\"nomes\":[\"Aria\"],\"sobrenomes\":[\"Silva\"]}")
            })) @NotNull @Valid InfogramaPedido pedido, @Context UriInfo uri) {
        var info = conteudos.criar(EntradaHttp.uuid(escudoId), EntradaHttp.corpo(pedido).comando()); return Response.created(uri.getAbsolutePathBuilder().path(info.getId().toString()).build()).entity(ConteudoHttp.resposta(info)).build();
    }

    @PUT
    @Path("/infogramas/{id}")
    @Operation(operationId = "atualizarInfograma", summary = "Editar uma informação e atualizar seus blocos", description = "Substitui o conteúdo completo, preservando UUID do infograma e dos blocos. Ao editar uma tabela, envie colunas, linhas e chances completas; IDs internos de linhas e colunas são recriados.")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = InfogramaResposta.class)))
    public InfogramaResposta atualizarInfograma(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id,
            @RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = InfogramaPedido.class), examples = {
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Documento", value = "{\"tipo\":\"DOCUMENTO\",\"titulo\":\"Resumo da sessão\",\"texto\":\"O grupo chegou à taverna.\"}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Tabela", value = "{\"tipo\":\"TABELA\",\"titulo\":\"Itens\",\"colunas\":[\"Item\",\"Preço\"],\"linhas\":[[\"Corda\",\"2 PO\"]]}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Tabela rolável", value = "{\"tipo\":\"TABELA_ROLAVEL\",\"titulo\":\"Encontros\",\"colunas\":[\"Criatura\"],\"linhas\":[[\"Goblin\"],[\"Lobo\"]],\"chances\":[{\"linha\":0,\"minimo\":1,\"maximo\":3},{\"linha\":1,\"minimo\":4,\"maximo\":6}]}"),
                @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(name = "Banco de nomes", value = "{\"tipo\":\"BANCO_NOMES\",\"titulo\":\"Nomes\",\"nomes\":[\"Aria\"],\"sobrenomes\":[\"Silva\"]}")
            })) @NotNull @Valid InfogramaPedido pedido) {
        return ConteudoHttp.resposta(conteudos.atualizar(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id), EntradaHttp.corpo(pedido).comando()));
    }

    @DELETE
    @Path("/infogramas/{id}")
    @Operation(operationId = "excluirInfograma", summary = "Excluir informação da biblioteca e seus blocos")
    @APIResponse(responseCode = "204", description = "Excluído; sem corpo.")
    public Response excluirInfograma(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id) {
        conteudos.excluir(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id)); return Response.noContent().build();
    }

    @GET
    @Path("/painel")
    @Operation(operationId = "consultarPainel", summary = "Consultar o painel com os blocos e seus conteúdos")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PainelResposta.class)))
    public PainelResposta consultarPainel(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId) {
        return ConteudoHttp.painel(conteudos.consultar(EntradaHttp.uuid(escudoId)));
    }

    @GET
    @Path("/painel/containers/{id}")
    @Operation(operationId = "buscarContainer", summary = "Consultar um bloco do painel")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContainerResposta.class)))
    public ContainerResposta buscarContainer(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id) {
        return ConteudoHttp.resposta(conteudos.buscarContainer(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id)));
    }

    @POST
    @Path("/painel/containers")
    @Operation(operationId = "criarContainer", summary = "Colocar uma informação da biblioteca no painel")
    @APIResponse(responseCode = "201", description = "Criado.", headers = @Header(name = "Location", schema = @Schema(type = SchemaType.STRING, format = "uri")), content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContainerResposta.class)))
    public Response criarContainer(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @RequestBody(required = true) @NotNull @Valid ContainerPedido pedido, @Context UriInfo uri) {
        EntradaHttp.corpo(pedido); var c = conteudos.adicionar(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(pedido.infogramaId()), pedido.x(), pedido.y(), pedido.largura(), pedido.altura()); return Response.created(uri.getAbsolutePathBuilder().path(c.getId().toString()).build()).entity(ConteudoHttp.resposta(c)).build();
    }

    @PUT
    @Path("/painel/containers/{id}")
    @Operation(operationId = "atualizarContainer", summary = "Mover e redimensionar um bloco do painel")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContainerResposta.class)))
    public ContainerResposta atualizarContainer(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id, @RequestBody(required = true) @NotNull @Valid LayoutPedido pedido) {
        EntradaHttp.corpo(pedido); return ConteudoHttp.resposta(conteudos.mover(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id), pedido.x(), pedido.y(), pedido.largura(), pedido.altura()));
    }

    @DELETE
    @Path("/painel/containers/{id}")
    @Operation(operationId = "excluirContainer", summary = "Remover bloco preservando a informação na biblioteca")
    @APIResponse(responseCode = "204", description = "Excluído; sem corpo.")
    public Response excluirContainer(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id) {
        conteudos.remover(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id)); return Response.noContent().build();
    }

    @GET
    @Path("/infogramas/{id}/resultado")
    @Operation(operationId = "gerarResultado", summary = "Sortear resultado de tabela rolável ou gerar nome")
    @APIResponse(responseCode = "200", description = "Consulta realizada.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ResultadoResposta.class)))
    public ResultadoResposta gerarResultado(@Parameter(description = "UUID do escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId, @Parameter(description = "UUID do recurso neste escudo.", required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id) {
        return new ResultadoResposta(conteudos.gerar(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id)));
    }

    @POST
    @Path("/infogramas/{id}/npc")
    @Operation(operationId = "gerarNPCDoBanco", summary = "Gerar NPC no Go usando um banco de nomes do escudo")
    @APIResponses({
        @APIResponse(responseCode = "200", description = "NPC gerado; nomes lidos do banco do escudo, ocupações do pedido.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = NPCHttp.Resposta.class))),
        @APIResponse(responseCode = "502", description = "Falha ou resposta inválida do Go.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
        @APIResponse(responseCode = "503", description = "Serviço Go indisponível.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
        @APIResponse(responseCode = "504", description = "Tempo de resposta do Go excedido.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class)))
    })
    public NPCHttp.Resposta gerarNPCDoBanco(
            @Parameter(required = true, schema = @Schema(format = "uuid")) @PathParam("escudoId") @Pattern(regexp = EntradaHttp.UUID_REGEX) String escudoId,
            @Parameter(required = true, schema = @Schema(format = "uuid")) @PathParam("id") @Pattern(regexp = EntradaHttp.UUID_REGEX) String id,
            @RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = NPCHttp.OcupacoesPedido.class),
                examples = @org.eclipse.microprofile.openapi.annotations.media.ExampleObject(value = "{\"ocupacoes\":[\"Ferreira\",\"Taverneiro\"]}")))
            @NotNull @Valid NPCHttp.OcupacoesPedido pedido) {
        return NPCHttp.resposta(gerarNPC.doBanco(EntradaHttp.uuid(escudoId), EntradaHttp.uuid(id), EntradaHttp.corpo(pedido).ocupacoes()));
    }
}

