package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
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
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import javafx.util.Duration;

// Controla a navegação entre as 3 telas, o estado da lista em memória e os avisos de carregamento/erro.
public class PrincipalController {

    @FXML private Label labelSubtituloApp;
    @FXML private Button btnMenuCatalogo;
    @FXML private Button btnMenuNovo;
    @FXML private Button btnMenuReposicao;
    @FXML private Button btnMenuUsuarios;
    @FXML private Button btnMenuSincronizar;
    @FXML private ToggleButton botaoSimularFalha;
    @FXML private Button botaoTema;

    @FXML private ProgressIndicator indicadorCarregamento;
    @FXML private HBox bannerStatus;
    @FXML private FontIcon iconeStatus;
    @FXML private Label textoStatus;
    @FXML private Button botaoTentarNovamente;
    @FXML private StackPane areaConteudo;

    private PauseTransition temporizadorSucesso;
    private ParallelTransition transicaoNotificacao;
    private boolean transicaoSaida;

    private final EstoqueApiService apiService = new EstoqueApiService();
    private final ObservableList<ItemEstoque> listaItens = FXCollections.observableArrayList();
    private final ObservableList<Usuario> listaUsuarios = FXCollections.observableArrayList();
    private final ReadOnlyBooleanWrapper requisicaoEmAndamento = new ReadOnlyBooleanWrapper(false);
    private int requisicoesAtivas;

    private Runnable ultimaAcaoFalha;
    private final Preferences preferencias = Preferences.userNodeForPackage(PrincipalController.class);
    private static final String CHAVE_TEMA = "temaEscuro";

    @FXML
    public void initialize() {
        btnMenuSincronizar.disableProperty().bind(requisicaoEmAndamento.getReadOnlyProperty());
        botaoTentarNovamente.disableProperty().bind(requisicaoEmAndamento.getReadOnlyProperty());
        javafx.application.Platform.runLater(() -> aplicarTema(preferencias.getBoolean(CHAVE_TEMA, false)));
        carregarDadosIniciais();
        abrirCatalogo();
    }

    public ReadOnlyBooleanProperty requisicaoEmAndamentoProperty() {
        return requisicaoEmAndamento.getReadOnlyProperty();
    }

    public boolean isRequisicaoEmAndamento() {
        return requisicaoEmAndamento.get();
    }

    public void iniciarRequisicao() {
        requisicoesAtivas++;
        requisicaoEmAndamento.set(true);
    }

    public void finalizarRequisicao() {
        if (requisicoesAtivas > 0) {
            requisicoesAtivas--;
        }
        requisicaoEmAndamento.set(requisicoesAtivas > 0);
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
        if (isRequisicaoEmAndamento()) {
            return;
        }
        iniciarRequisicao();
        exibirCarregamento(true, "Carregando itens do estoque...");
        CompletableFuture<List<ItemEstoque>> itensFuture = apiService.listarItens();
        CompletableFuture<List<Usuario>> usuariosFuture = apiService.listarUsuarios();

        CompletableFuture.allOf(itensFuture, usuariosFuture)
                .thenAccept(v -> Platform.runLater(() -> {
                    finalizarRequisicao();
                    listaUsuarios.setAll(usuariosFuture.join());
                    listaItens.setAll(itensFuture.join());
                    exibirCarregamento(false, null);
                    exibirSucesso("Estoque sincronizado com sucesso.");
                }))
                .exceptionally(ex -> {
                    registrarErroConsole("Falha ao carregar os dados do Supabase", ex);
                    Platform.runLater(() -> {
                        finalizarRequisicao();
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
            controller.inicializarContexto(this, apiService, listaItens, listaUsuarios, itemParaEditar);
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

    @FXML
    public void abrirUsuarios() {
        carregarTela("/fxml/usuarios.fxml");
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
            } else if (controller instanceof UsuariosController usuarios) {
                usuarios.inicializarContexto(this, apiService, listaUsuarios, listaItens);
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
        if (ativo && mensagem != null) {
            definirEstadoNotificacao("banner-carregando", mensagem);
            indicadorCarregamento.setVisible(true);
            indicadorCarregamento.setManaged(true);
            iconeStatus.setVisible(false);
            iconeStatus.setManaged(false);
            ocultarBotaoTentarNovamente();
            mostrarNotificacao();
        } else if (!ativo) {
            esconderNotificacao(false);
        }
    }

    public void exibirSucesso(String mensagem) {
        definirEstadoNotificacao("banner-sucesso", mensagem);
        indicadorCarregamento.setVisible(false);
        indicadorCarregamento.setManaged(false);
        definirIconeStatus("fth-check-circle");
        ocultarBotaoTentarNovamente();
        mostrarNotificacao();

        temporizadorSucesso = new PauseTransition(Duration.seconds(3));
        temporizadorSucesso.setOnFinished(event -> esconderNotificacao(true));
        temporizadorSucesso.play();
    }

    public void exibirErro(String mensagem, Runnable acaoTentarNovamente) {
        this.ultimaAcaoFalha = acaoTentarNovamente;
        definirEstadoNotificacao("banner-erro", mensagem);
        indicadorCarregamento.setVisible(false);
        indicadorCarregamento.setManaged(false);
        definirIconeStatus("fth-wifi-off");

        boolean temAcao = acaoTentarNovamente != null;
        botaoTentarNovamente.setVisible(temAcao);
        botaoTentarNovamente.setManaged(temAcao);
        mostrarNotificacao();
    }

    private void definirEstadoNotificacao(String estado, String mensagem) {
        bannerStatus.getStyleClass().removeAll("banner-carregando", "banner-sucesso", "banner-erro");
        bannerStatus.getStyleClass().add(estado);
        textoStatus.setText(mensagem);
        textoStatus.setAccessibleText(mensagem);
        bannerStatus.setAccessibleText(mensagem);
    }

    private void definirIconeStatus(String literal) {
        iconeStatus.setIconLiteral(literal);
        iconeStatus.setVisible(true);
        iconeStatus.setManaged(true);
    }

    private void ocultarBotaoTentarNovamente() {
        botaoTentarNovamente.setVisible(false);
        botaoTentarNovamente.setManaged(false);
    }

    private void mostrarNotificacao() {
        boolean animarEntrada = !bannerStatus.isVisible() || transicaoSaida;
        pararAnimacoesNotificacao();
        bannerStatus.setVisible(true);
        bannerStatus.setManaged(true);

        if (animarEntrada) {
            bannerStatus.setOpacity(0);
            bannerStatus.setTranslateY(14);

            FadeTransition fade = new FadeTransition(Duration.millis(220), bannerStatus);
            fade.setToValue(1);
            TranslateTransition slide = new TranslateTransition(Duration.millis(220), bannerStatus);
            slide.setToY(0);
            transicaoNotificacao = new ParallelTransition(fade, slide);
            transicaoNotificacao.play();
        } else {
            bannerStatus.setOpacity(1);
            bannerStatus.setTranslateY(0);
        }
        transicaoSaida = false;
    }

    private void esconderNotificacao(boolean animar) {
        pararAnimacoesNotificacao();
        if (!bannerStatus.isVisible()) return;

        if (animar) {
            transicaoSaida = true;
            FadeTransition fade = new FadeTransition(Duration.millis(180), bannerStatus);
            fade.setToValue(0);
            TranslateTransition slide = new TranslateTransition(Duration.millis(180), bannerStatus);
            slide.setToY(12);
            transicaoNotificacao = new ParallelTransition(fade, slide);
            transicaoNotificacao.setOnFinished(event -> {
                bannerStatus.setVisible(false);
                bannerStatus.setManaged(false);
                bannerStatus.setOpacity(1);
                bannerStatus.setTranslateY(0);
                transicaoSaida = false;
            });
            transicaoNotificacao.play();
        } else {
            bannerStatus.setVisible(false);
            bannerStatus.setManaged(false);
            bannerStatus.setOpacity(1);
            bannerStatus.setTranslateY(0);
            transicaoSaida = false;
        }
    }

    private void pararAnimacoesNotificacao() {
        if (temporizadorSucesso != null) {
            temporizadorSucesso.stop();
            temporizadorSucesso = null;
        }
        if (transicaoNotificacao != null) {
            transicaoNotificacao.stop();
            transicaoNotificacao = null;
        }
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
