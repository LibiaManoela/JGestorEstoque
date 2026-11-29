package br.com.estoque.service;

import br.com.estoque.model.ItemEstoque;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class EstoqueApiService {

    private static final String URL_PROJETO_PADRAO = "https://etrjqtjcsiednbpuawxo.supabase.co";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String urlRest;
    private final String tabela;
    private final String chaveApi;
    private boolean simularFalha;

    public EstoqueApiService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
        String urlConfigurada = System.getenv("SUPABASE_URL");
        this.urlRest = normalizarUrlRest(
                urlConfigurada == null || urlConfigurada.isBlank() ? URL_PROJETO_PADRAO : urlConfigurada);
        String tabelaConfigurada = System.getenv("SUPABASE_TABLE");
        this.tabela = tabelaConfigurada == null || tabelaConfigurada.isBlank()
                ? "itens_estoque"
                : tabelaConfigurada.trim();
        this.chaveApi = obterChaveApi();

        if (!tabela.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("SUPABASE_TABLE deve conter um nome de tabela válido.");
        }
        validarChaveApi(this.chaveApi);
        System.out.println("Supabase configurado: " + urlRest + tabela
                + " (chave publishable: " + (chaveApi != null && !chaveApi.isBlank()) + ")");
    }

    public void setSimularFalha(boolean simularFalha) {
        this.simularFalha = simularFalha;
    }

    public CompletableFuture<List<ItemEstoque>> listarItens() {
        return enviar("GET", "?select=*&order=id.desc", null, null)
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
            String jsonBody = objectMapper.writeValueAsString(item);
            return enviar("POST", "", jsonBody, "return=representation")
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerItemRetornado(resposta, "criação");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<ItemEstoque> atualizarItem(ItemEstoque item) {
        if (item.getId() == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Não é possível atualizar um item sem id."));
        }

        try {
            ItemEstoque payload = new ItemEstoque(
                    null, item.getNome(), item.getSku(), item.getCategoria(),
                    item.getQuantidade(), item.getEstoqueMinimo(), item.getPrecoUnitario()
            );
            String jsonBody = objectMapper.writeValueAsString(payload);
            return enviar("PATCH", "?id=eq." + item.getId(), jsonBody, "return=representation")
                    .thenApply(resposta -> {
                        validarStatusHttp(resposta);
                        return lerItemRetornado(resposta, "atualização");
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    public CompletableFuture<Void> excluirItem(Integer id) {
        if (id == null) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Não é possível excluir um item sem id."));
        }

        return enviar("DELETE", "?id=eq." + id, null, "return=representation")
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

    private CompletableFuture<HttpResponse<String>> enviar(
            String metodo, String consulta, String jsonBody, String preferencia
    ) {
        if (simularFalha) {
            return CompletableFuture.failedFuture(new IOException("Falha de rede simulada."));
        }
        if (chaveApi == null || chaveApi.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Configure SUPABASE_PUBLISHABLE_KEY ou SUPABASE_ANON_KEY nas variáveis de ambiente."
            ));
        }

        try {
            HttpRequest.Builder request = HttpRequest.newBuilder()
                    .uri(URI.create(urlRest + tabela + consulta))
                    .timeout(Duration.ofSeconds(10))
                    .header("apikey", chaveApi)
                    .header("Accept", "application/json");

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
        try {
            List<ItemEstoque> itens = objectMapper.readValue(
                    resposta.body(), new TypeReference<List<ItemEstoque>>() {});
            if (itens.isEmpty()) {
                throw new RuntimeException("O Supabase não retornou o item após a " + operacao + ".");
            }
            return itens.get(0);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar o item retornado após a " + operacao + ".", e);
        }
    }

    private void validarStatusHttp(HttpResponse<String> resposta) {
        if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
            System.err.println("[Supabase] " + resposta.request().method() + " "
                    + resposta.request().uri() + " retornou HTTP " + resposta.statusCode());
            System.err.println("[Supabase] Corpo da resposta: " + resposta.body());
            throw new RuntimeException(
                    "Erro HTTP " + resposta.statusCode() + " do Supabase: " + resposta.body());
        }
    }

    private static String obterChaveApi() {
        String chave = System.getenv("SUPABASE_PUBLISHABLE_KEY");
        if (chave == null || chave.isBlank()) {
            chave = System.getenv("SUPABASE_ANON_KEY");
        }
        return chave == null ? null : chave.trim();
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
