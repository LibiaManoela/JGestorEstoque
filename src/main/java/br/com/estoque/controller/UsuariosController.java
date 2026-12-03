package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import br.com.estoque.validation.ValidadorEstoque;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Comparator;
import java.util.Optional;

// Tela 4: Gerencia o cadastro e exclusão de usuários responsáveis pelos itens de estoque.
public class UsuariosController {

    @FXML private TextField campoNomeUsuario;
    @FXML private TextField campoCargoUsuario;
    @FXML private Label erroNomeUsuario;
    @FXML private Button botaoAdicionarUsuario;
    @FXML private Button botaoExcluirUsuario;

    @FXML private TableView<Usuario> tabelaUsuarios;
    @FXML private TableColumn<Usuario, Integer> colId;
    @FXML private TableColumn<Usuario, String> colNome;
    @FXML private TableColumn<Usuario, String> colCargo;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private ObservableList<Usuario> listaUsuarios;
    private ObservableList<ItemEstoque> listaItens;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colCargo.setCellValueFactory(cell -> {
            String cargo = cell.getValue().getCargo();
            return new SimpleStringProperty(cargo != null && !cargo.isBlank() ? cargo : "—");
        });

        campoNomeUsuario.textProperty().addListener((obs, antigo, novo) -> ocultarErroNome());
    }

    public void inicializarContexto(
            PrincipalController principalController,
            EstoqueApiService apiService,
            ObservableList<Usuario> listaUsuarios,
            ObservableList<ItemEstoque> listaItens) {
        this.principalController = principalController;
        this.apiService = apiService;
        this.listaUsuarios = listaUsuarios;
        this.listaItens = listaItens;

        tabelaUsuarios.setItems(listaUsuarios);
        botaoAdicionarUsuario.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        botaoExcluirUsuario.disableProperty().bind(
                tabelaUsuarios.getSelectionModel().selectedItemProperty().isNull()
                        .or(principalController.requisicaoEmAndamentoProperty())
        );
    }

    @FXML
    private void adicionarUsuario() {
        ocultarErroNome();

        String nomeBruto = campoNomeUsuario.getText();
        String erro = ValidadorEstoque.validarNomeUsuario(nomeBruto);
        if (erro != null) {
            mostrarErroNome(erro);
            campoNomeUsuario.requestFocus();
            return;
        }

        String nome = nomeBruto.trim();
        boolean jaExiste = listaUsuarios.stream()
                .anyMatch(u -> u.getNome() != null && u.getNome().trim().equalsIgnoreCase(nome));
        if (jaExiste) {
            mostrarErroNome("Já existe um usuário cadastrado com este nome.");
            campoNomeUsuario.requestFocus();
            return;
        }

        String cargoBruto = campoCargoUsuario.getText();
        String cargo = (cargoBruto == null || cargoBruto.trim().isEmpty()) ? null : cargoBruto.trim();

        enviarCriacao(new Usuario(null, nome, cargo));
    }

    private void enviarCriacao(Usuario novoUsuario) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true, "Cadastrando usuário...");

        apiService.criarUsuario(novoUsuario)
                .thenAccept(criado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    listaUsuarios.add(criado);
                    listaUsuarios.sort(Comparator.comparing(
                            u -> u.getNome() == null ? "" : u.getNome(),
                            String.CASE_INSENSITIVE_ORDER
                    ));
                    campoNomeUsuario.clear();
                    campoCargoUsuario.clear();
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso("Usuário cadastrado com sucesso.");
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao cadastrar usuário no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErro(
                                "Falha ao cadastrar usuário. Consulte o console para detalhes.",
                                () -> enviarCriacao(novoUsuario)
                        );
                    });
                    return null;
                });
    }

    @FXML
    private void excluirSelecionado() {
        Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
        if (selecionado == null) return;

        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType excluir = new ButtonType("Excluir", ButtonBar.ButtonData.OTHER);

        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION, "", cancelar, excluir);
        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText(null);

        if (tabelaUsuarios.getScene() != null && tabelaUsuarios.getScene().getWindow() != null) {
            confirmacao.initOwner(tabelaUsuarios.getScene().getWindow());
        }

        DialogPane pane = confirmacao.getDialogPane();
        pane.getStyleClass().add("dialog-confirmacao-exclusao");
        pane.setGraphic(null);
        pane.setPrefWidth(420);

        FontIcon icone = new FontIcon("fth-trash-2");
        icone.setIconSize(22);
        icone.getStyleClass().add("dialogo-icone-exclusao");

        Label titulo = new Label("Excluir usuário?");
        titulo.getStyleClass().add("dialogo-titulo");

        Label detalhes = new Label("Responsável: " + selecionado.getNome());
        detalhes.setWrapText(true);
        detalhes.getStyleClass().add("dialogo-detalhes");

        Label aviso = new Label("Os itens associados ficarão sem responsável atribuído.");
        aviso.setWrapText(true);
        aviso.getStyleClass().add("dialogo-aviso");

        VBox texto = new VBox(7, titulo, detalhes, aviso);
        texto.setMaxWidth(320);
        HBox conteudo = new HBox(14, icone, texto);
        conteudo.setAlignment(Pos.CENTER_LEFT);
        conteudo.getStyleClass().add("dialogo-conteudo-exclusao");
        pane.setContent(conteudo);

        ((Button) pane.lookupButton(cancelar)).getStyleClass().add("botao-secundario");
        ((Button) pane.lookupButton(excluir)).getStyleClass().add("botao-perigo");

        if (tabelaUsuarios.getScene() != null) {
            pane.getStylesheets().addAll(tabelaUsuarios.getScene().getStylesheets());
            if (tabelaUsuarios.getScene().getRoot().getStyleClass().contains("tema-escuro")) {
                pane.getStyleClass().add("tema-escuro");
            }
        }

        Optional<ButtonType> resposta = confirmacao.showAndWait();
        if (resposta.isPresent() && resposta.get() == excluir) {
            executarExclusao(selecionado);
        }
    }

    private void executarExclusao(Usuario usuario) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true, "Removendo usuário...");

        apiService.excluirUsuario(usuario.getId())
                .thenAccept(v -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    listaUsuarios.remove(usuario);
                    for (ItemEstoque item : listaItens) {
                        if (usuario.getId().equals(item.getUsuarioId())) {
                            item.setUsuarioId(null);
                            item.setUsuario(null);
                        }
                    }
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso("Usuário removido com sucesso.");
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao excluir usuário do Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErro(
                                "Falha ao excluir usuário. Consulte o console para detalhes.",
                                () -> executarExclusao(usuario)
                        );
                    });
                    return null;
                });
    }

    private void mostrarErroNome(String mensagem) {
        if (!campoNomeUsuario.getStyleClass().contains("campo-invalido")) {
            campoNomeUsuario.getStyleClass().add("campo-invalido");
        }
        erroNomeUsuario.setText(mensagem);
        erroNomeUsuario.setVisible(true);
        erroNomeUsuario.setManaged(true);
    }

    private void ocultarErroNome() {
        campoNomeUsuario.getStyleClass().remove("campo-invalido");
        erroNomeUsuario.setText("");
        erroNomeUsuario.setVisible(false);
        erroNomeUsuario.setManaged(false);
    }
}
