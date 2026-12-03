package br.com.estoque.service;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.model.MovimentacaoEstoque;
import br.com.estoque.model.Usuario;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class EstoqueApiService {

    private static final String URL_PROJETO_PADRAO = "https://etrjqtjcsiednbpuawxo.supabase.co";
    private static final String SELECT_ITENS_COM_RESPONSAVEL = "select=*,usuarios(*)";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String urlRest;
    private final String tabela;
    private final String tabelaUsuarios;
    private final String chaveApi;
    private volatile Long usuarioLogadoId;
    private boolean simularFalha;

    public EstoqueApiService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
        String urlConfigurada = ConfiguracaoAplicacao.obter("SUPABASE_URL");
        this.urlRest = normalizarUrlRest(
                urlConfigurada == null || urlConfigurada.isBlank() ? URL_PROJETO_PADRAO : urlConfigurada);
        String tabelaConfigurada = ConfiguracaoAplicacao.obter("SUPABASE_TABLE");
        this.tabela = tabelaConfigurada == null || tabelaConfigurada.isBlank()
                ? "itens_estoque"
                : tabelaConfigurada.trim();
        String tabelaUsuariosConfigurada = ConfiguracaoAplicacao.obter("SUPABASE_USERS_TABLE");
        this.tabelaUsuarios = tabelaUsuariosConfigurada == null || tabelaUsuariosConfigurada.isBlank()
                ? "usuarios"
                : tabelaUsuariosConfigurada.trim();
        this.chaveApi = obterChaveApi();

        if (!tabela.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("SUPABASE_TABLE deve conter um nome de tabela válido.");
        }
        if (!tabelaUsuarios.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("SUPABASE_USERS_TABLE deve conter um nome de tabela válido.");
        }
        validarChaveApi(this.chaveApi);
        System.out.println("Supabase configurado: " + urlRest + tabela
                + " (chave publishable: " + (chaveApi != null && !chaveApi.isBlank()) + ")");
    }

    public void setSimularFalha(boolean simularFalha) {
        this.simularFalha = simularFalha;
    }

    public void definirUsuarioLogado(Usuario usuario) {
        usuarioLogadoId = usuario == null ? null : usuario.getId();
    }

    public CompletableFuture<Optional<Usuario>> autenticarDemo(String login, String senha) {
        try {
            String jsonBody = objectMapper.writeValueAsString(
                    java.util.Map.of("p_login", login, "p_senha", senha));
            return enviar("rpc/login_demo", "POST", "", jsonBody, null)
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        try {
                            var usuarioJson = objectMapper.readTree(resposta.body());
                            if (usuarioJson == null || usuarioJson.isNull()) {
                                return Optional.empty();
                            }
                            return Optional.of(objectMapper.treeToValue(usuarioJson, Usuario.class));
                        } catch (Exception e) {
                            throw new RuntimeException("Erro ao interpretar a resposta do login.", e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<List<ItemEstoque>> listarItens() {
        return enviar(tabela, "GET", "?" + SELECT_ITENS_COM_RESPONSAVEL + "&order=id.desc", null, null)
                .thenApply(resposta -> {
                    validarStatusHttp(resposta);
                    try {
                        return objectMapper.readValue(
                                resposta.body(), new TypeReference<List<ItemEstoque>>() {});
                    } catch (Exception e) {
                        throw new RuntimeException("Erro ao interpretar a lista de itens recebida do Supabase.", e);
                    }
                });
    }

    public CompletableFuture<ItemEstoque> criarItem(ItemEstoque item) {
        try {
            ItemEstoque payload = criarPayloadItem(item);
            String jsonBody = objectMapper.writeValueAsString(payload);
            return enviar(tabela, "POST", "?" + SELECT_ITENS_COM_RESPONSAVEL, jsonBody,
                    "return=representation", "CATALOGO")
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerItemRetornado(resposta, "criação");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<ItemEstoque> atualizarItem(ItemEstoque item) {
        return atualizarItem(item, "CATALOGO");
    }

    public CompletableFuture<ItemEstoque> atualizarItem(ItemEstoque item, String origemMovimentacao) {
        if (item.getId() == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Não é possível atualizar um item sem id."));
        }

        try {
            ItemEstoque payload = criarPayloadItem(item);
            String jsonBody = objectMapper.writeValueAsString(payload);
            return enviar(tabela, "PATCH", "?id=eq." + item.getId() + "&" + SELECT_ITENS_COM_RESPONSAVEL,
                    jsonBody, "return=representation", origemMovimentacao)
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerItemRetornado(resposta, "atualização");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<Void> excluirItem(Long id) {
        if (id == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Não é possível excluir um item sem id."));
        }

        return enviar(tabela, "DELETE", "?id=eq." + id, null, "return=representation")
                .thenAccept(resposta -> {
                    validarStatusHttp(resposta);
                    try {
                        List<ItemEstoque> excluidos = objectMapper.readValue(
                                resposta.body(), new TypeReference<List<ItemEstoque>>() {});
                        if (excluidos.isEmpty()) {
                            throw new RuntimeException("O Supabase não encontrou o item para excluir.");
                        }
                    } catch (Exception e) {
                        throw new RuntimeException("Erro ao confirmar exclusão do item no Supabase.", e);
                    }
                });
    }

    public CompletableFuture<List<Usuario>> listarUsuarios() {
        return enviar(tabelaUsuarios, "GET", "?select=*&order=nome.asc", null, null)
                .thenApply(resposta -> {
                    validarStatusHttp(resposta);
                    try {
                        return objectMapper.readValue(
                                resposta.body(), new TypeReference<List<Usuario>>() {});
                    } catch (Exception e) {
                        throw new RuntimeException("Erro ao interpretar a lista de usuários recebida do Supabase.", e);
                    }
                });
    }

    public CompletableFuture<Usuario> criarUsuario(Usuario usuario) {
        try {
            Usuario payload = criarPayloadUsuario(usuario);
            String jsonBody = objectMapper.writeValueAsString(payload);
            return enviar(tabelaUsuarios, "POST", "", jsonBody, "return=representation")
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerRegistroRetornado(resposta, new TypeReference<List<Usuario>>() {}, "criação do usuário");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<Usuario> atualizarUsuario(Usuario usuario) {
        if (usuario.getId() == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Não é possível atualizar um usuário sem id."));
        }

        try {
            Usuario payload = criarPayloadUsuario(usuario);
            String jsonBody = objectMapper.writeValueAsString(payload);
            return enviar(tabelaUsuarios, "PATCH", "?id=eq." + usuario.getId(), jsonBody, "return=representation")
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerRegistroRetornado(
                                resposta, new TypeReference<List<Usuario>>() {}, "atualização do usuário");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<List<MovimentacaoEstoque>> listarMovimentacoes() {
        return listarPaginaMovimentacoes(0, new ArrayList<>());
    }

    private CompletableFuture<List<MovimentacaoEstoque>> listarPaginaMovimentacoes(
            int deslocamento, List<MovimentacaoEstoque> acumuladas) {
        String consulta = "?select=*,item:" + tabela + "!movimentacoes_estoque_item_id_fkey(id,nome,sku),"
                + "usuario:" + tabelaUsuarios + "!movimentacoes_estoque_usuario_id_fkey(id,nome,matricula),"
                + "operador:" + tabelaUsuarios
                + "!movimentacoes_estoque_operador_id_fkey(id,nome,matricula)"
                + "&order=criado_em.desc&limit=1000&offset=" + deslocamento;
        return enviar("movimentacoes_estoque", "GET", consulta, null, null)
                .thenApply(resposta -> {
                    validarStatusHttp(resposta);
                    try {
                        List<MovimentacaoEstoque> pagina = objectMapper.readValue(
                                resposta.body(), new TypeReference<List<MovimentacaoEstoque>>() {});
                        acumuladas.addAll(pagina);
                        return pagina;
                    } catch (Exception e) {
                        throw new RuntimeException(
                                "Erro ao interpretar o histórico de movimentações recebido do Supabase.", e);
                    }
                })
                .thenCompose(pagina -> pagina.size() < 1000
                        ? CompletableFuture.completedFuture(acumuladas)
                        : listarPaginaMovimentacoes(deslocamento + pagina.size(), acumuladas));
    }

    private static ItemEstoque criarPayloadItem(ItemEstoque item) {
        return new ItemEstoque(
                null, item.getNome(), item.getSku(), item.getCategoria(),
                item.getQuantidade(), item.getEstoqueMinimo(), item.getPrecoUnitario(),
                item.getUsuarioId(), null
        );
    }

    private static Usuario criarPayloadUsuario(Usuario usuario) {
        Usuario payload = new Usuario(null, usuario.getNome(), usuario.getCargo());
        payload.setMatricula(usuario.getMatricula());
        payload.setEquipe(usuario.getEquipe());
        payload.setTurno(usuario.getTurno());
        payload.setNivelPermissao(usuario.getNivelPermissao());
        payload.setPodeExcluirItens(usuario.getPodeExcluirItens());
        payload.setPodeAprovarReposicao(usuario.getPodeAprovarReposicao());
        payload.setAtivo(usuario.getAtivo());
        payload.setAvatarCor(usuario.getAvatarCor());
        payload.setIdiomaPreferido(usuario.getIdiomaPreferido());
        payload.setTemaPreferido(usuario.getTemaPreferido());
        payload.setObservacoes(usuario.getObservacoes());
        return payload;
    }

    private CompletableFuture<HttpResponse<String>> enviar(
            String nomeTabela, String metodo, String consulta, String jsonBody, String preferencia
    ) {
        return enviar(nomeTabela, metodo, consulta, jsonBody, preferencia, null);
    }

    private CompletableFuture<HttpResponse<String>> enviar(
            String nomeTabela, String metodo, String consulta, String jsonBody, String preferencia,
            String origemMovimentacao
    ) {
        if (simularFalha) {
            return CompletableFuture.failedFuture(new IOException("Falha de rede simulada."));
        }
        if (chaveApi == null || chaveApi.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Configure SUPABASE_PUBLISHABLE_KEY ou SUPABASE_ANON_KEY no ambiente ou no config.properties."
            ));
        }

        try {
            HttpRequest.Builder request = HttpRequest.newBuilder()
                    .uri(URI.create(urlRest + nomeTabela + consulta))
                    .timeout(Duration.ofSeconds(10))
                    .header("apikey", chaveApi)
                    .header("Accept", "application/json");

            Long operadorId = usuarioLogadoId;
            if (operadorId != null && !"GET".equals(metodo)
                    && !nomeTabela.startsWith("rpc/")) {
                request.header("x-usuario-logado-id", operadorId.toString());
            }
            if (origemMovimentacao != null && !origemMovimentacao.isBlank()) {
                request.header("x-origem-movimento", origemMovimentacao);
            }
            if (jsonBody != null) {
                request.header("Content-Type", "application/json");
            }
            if (preferencia != null) {
                request.header("Prefer", preferencia);
            }

            switch (metodo) {
                case "GET" -> request.GET();
                case "POST" -> request.POST(HttpRequest.BodyPublishers.ofString(jsonBody));
                case "PATCH" -> request.method("PATCH", HttpRequest.BodyPublishers.ofString(jsonBody));
                case "DELETE" -> request.DELETE();
                default -> throw new IllegalArgumentException("Método HTTP não suportado: " + metodo);
            }

            return httpClient.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private ItemEstoque lerItemRetornado(HttpResponse<String> resposta, String operacao) {
        return lerRegistroRetornado(resposta, new TypeReference<List<ItemEstoque>>() {}, operacao);
    }

    private <T> T lerRegistroRetornado(
            HttpResponse<String> resposta, TypeReference<List<T>> tipoLista, String operacao
    ) {
        try {
            List<T> registros = objectMapper.readValue(resposta.body(), tipoLista);
            if (registros.isEmpty()) {
                throw new RuntimeException("O Supabase não retornou o registro após a " + operacao + ".");
            }
            return registros.get(0);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar o registro retornado após a " + operacao + ".", e);
        }
    }

    private void validarStatusHttp(HttpResponse<String> resposta) {
        if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
            System.err.println("[Supabase] " + resposta.request().method() + " "
                    + resposta.request().uri() + " retornou HTTP " + resposta.statusCode());
            System.err.println("[Supabase] Corpo da resposta: " + resposta.body());
            throw new ApiException(resposta.statusCode());
        }
    }

    private static String obterChaveApi() {
        String chave = ConfiguracaoAplicacao.obter("SUPABASE_PUBLISHABLE_KEY");
        if (chave == null || chave.isBlank()) {
            chave = ConfiguracaoAplicacao.obter("SUPABASE_ANON_KEY");
        }
        return chave;
    }

    private static void validarChaveApi(String chave) {
        if (chave == null || chave.isBlank()) {
            return;
        }
        if (!chave.startsWith("sb_publishable_") && !chave.startsWith("eyJ")) {
            throw new IllegalArgumentException(
                    "SUPABASE_PUBLISHABLE_KEY precisa conter a chave completa começando com "
                            + "sb_publishable_. Não inclua o nome da variável no valor.");
        }
    }

    private static String normalizarUrlRest(String urlProjeto) {
        String url = urlProjeto.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        try {
            URI uri = new URI(url);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException("SUPABASE_URL deve ser a URL base do projeto Supabase.");
            }
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("SUPABASE_URL não é uma URL válida.", e);
        }
        if (url.endsWith("/rest/v1")) {
            return url + "/";
        }
        return url + "/rest/v1/";
    }
}
