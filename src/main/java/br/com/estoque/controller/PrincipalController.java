package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.service.EstoqueApiService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ToggleButton;
import java.util.prefs.Preferences;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

// Controla a navegação entre as 3 telas, o estado da lista em memória e os avisos de carregamento/erro.
public class PrincipalController {

    @FXML private Label labelSubtituloApp;
    @FXML private Button btnMenuCatalogo;
    @FXML private Button btnMenuNovo;
    @FXML private Button btnMenuReposicao;
    @FXML private Button btnMenuSincronizar;
    @FXML private ToggleButton botaoSimularFalha;
    @FXML private Button botaoTema;

    @FXML private ProgressIndicator indicadorCarregamento;
    @FXML private HBox bannerStatus;
    @FXML private Label textoStatus;
    @FXML private Button botaoTentarNovamente;
    @FXML private StackPane areaConteudo;

    private final EstoqueApiService apiService = new EstoqueApiService();
    private final ObservableList<ItemEstoque> listaItens = FXCollections.observableArrayList();

    private Runnable ultimaAcaoFalha;
    private final Preferences preferencias = Preferences.userNodeForPackage(PrincipalController.class);
    private static final String CHAVE_TEMA = "temaEscuro";

    @FXML
    public void initialize() {
        javafx.application.Platform.runLater(() -> aplicarTema(preferencias.getBoolean(CHAVE_TEMA, false)));
        carregarDadosIniciais();
        abrirCatalogo();
    }


    @FXML
    private void alternarTema() {
        boolean escuro = !areaConteudo.getScene().getRoot().getStyleClass().contains("tema-escuro");
        aplicarTema(escuro);
        preferencias.putBoolean(CHAVE_TEMA, escuro);
    }

    private void aplicarTema(boolean escuro) {
        Parent raiz = areaConteudo == null ? null : areaConteudo.getScene() == null ? null : areaConteudo.getScene().getRoot();
        if (raiz == null) return;
        raiz.getStyleClass().remove("tema-escuro");
        if (escuro) raiz.getStyleClass().add("tema-escuro");
        if (botaoTema != null) botaoTema.setText(escuro ? "Modo claro" : "Modo escuro");
    }

    @FXML
    public void carregarDadosIniciais() {
        exibirCarregamento(true, "Carregando itens do estoque...");
        apiService.listarItens()
                .thenAccept(itens -> Platform.runLater(() -> {
                    listaItens.setAll(itens);
                    exibirCarregamento(false, null);
                    exibirSucesso("Estoque sincronizado com sucesso.");
                }))
                .exceptionally(ex -> {
                    registrarErroConsole("Falha ao carregar o catálogo do Supabase", ex);
                    Platform.runLater(() -> {
                        exibirCarregamento(false, null);
                        exibirErro("Falha ao carregar o estoque. Consulte o console para detalhes.",
                                this::carregarDadosIniciais);
                    });
                    return null;
                });
    }

    @FXML
    public void abrirCatalogo() {
        carregarTela("/fxml/catalogo.fxml");
    }

    @FXML
    public void abrirNovoItem() {
        abrirFormulario(null);
    }

    public void abrirFormulario(ItemEstoque itemParaEditar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/formulario.fxml"));
            Parent tela = loader.load();
            FormularioController controller = loader.getController();
            controller.inicializarContexto(this, apiService, listaItens, itemParaEditar);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            e.printStackTrace();
            exibirErro("Erro interno ao carregar o formulário: " + e.getMessage(), null);
        }
    }

    @FXML
    public void abrirReposicao() {
        carregarTela("/fxml/reposicao.fxml");
    }

    private void carregarTela(String caminhoFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(caminhoFxml));
            Parent tela = loader.load();
            Object controller = loader.getController();

            if (controller instanceof CatalogoController catalogo) {
                catalogo.inicializarContexto(this, apiService, listaItens);
            } else if (controller instanceof ReposicaoController reposicao) {
                reposicao.inicializarContexto(this, apiService, listaItens);
            }

            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            e.printStackTrace();
            exibirErro("Erro interno ao carregar a tela: " + e.getMessage(), null);
        }
    }

    @FXML
    private void alternarSimulacaoFalha() {
        apiService.setSimularFalha(botaoSimularFalha.isSelected());
    }

    @FXML
    private void executarTentativaNovamente() {
        if (ultimaAcaoFalha != null) {
            ultimaAcaoFalha.run();
        }
    }

    public void exibirCarregamento(boolean ativo, String mensagem) {
        indicadorCarregamento.setVisible(ativo);
        indicadorCarregamento.setManaged(ativo);
        if (ativo && mensagem != null) {
            bannerStatus.getStyleClass().removeAll("banner-sucesso", "banner-erro");
            textoStatus.setText(mensagem);
            botaoTentarNovamente.setVisible(false);
            botaoTentarNovamente.setManaged(false);
            bannerStatus.setVisible(true);
            bannerStatus.setManaged(true);
        } else if (!ativo) {
            bannerStatus.setVisible(false);
            bannerStatus.setManaged(false);
        }
    }

    public void exibirSucesso(String mensagem) {
        bannerStatus.getStyleClass().removeAll("banner-sucesso", "banner-erro");
        bannerStatus.getStyleClass().add("banner-sucesso");
        textoStatus.setText(mensagem);
        botaoTentarNovamente.setVisible(false);
        botaoTentarNovamente.setManaged(false);
        bannerStatus.setVisible(true);
        bannerStatus.setManaged(true);
    }

    public void exibirErro(String mensagem, Runnable acaoTentarNovamente) {
        this.ultimaAcaoFalha = acaoTentarNovamente;
        bannerStatus.getStyleClass().removeAll("banner-sucesso", "banner-erro");
        bannerStatus.getStyleClass().add("banner-erro");
        textoStatus.setText(mensagem);

        boolean temAcao = acaoTentarNovamente != null;
        botaoTentarNovamente.setVisible(temAcao);
        botaoTentarNovamente.setManaged(temAcao);

        bannerStatus.setVisible(true);
        bannerStatus.setManaged(true);
    }

    public void registrarErroConsole(String operacao, Throwable erro) {
        Throwable causa = erro;
        while ((causa instanceof CompletionException || causa instanceof ExecutionException)
                && causa.getCause() != null) {
            causa = causa.getCause();
        }
        System.err.println(operacao + ": " + causa.getMessage());
        causa.printStackTrace(System.err);
    }
}
