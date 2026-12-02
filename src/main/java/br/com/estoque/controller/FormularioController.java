package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.service.EstoqueApiService;
import br.com.estoque.validation.ValidadorEstoque;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.util.Locale;
import java.util.Map;

// Tela 2: Controla o formulário de cadastro e edição completa de insumos com exibição de erros.
public class FormularioController {

    @FXML private Label tituloTela;
    @FXML private Label subtituloFormulario;
    @FXML private Label labelNome;
    @FXML private Label labelSku;
    @FXML private Label labelCategoria;
    @FXML private Label labelQuantidade;
    @FXML private Label labelMinimo;
    @FXML private Label labelPreco;
    @FXML private Button btnCancelar;
    @FXML private Button btnSalvar;

    @FXML private TextField campoNome;
    @FXML private TextField campoSku;
    @FXML private ComboBox<String> campoCategoria;
    @FXML private TextField campoQuantidade;
    @FXML private TextField campoEstoqueMinimo;
    @FXML private TextField campoPreco;

    @FXML private Label erroNome;
    @FXML private Label erroSku;
    @FXML private Label erroCategoria;
    @FXML private Label erroQuantidade;
    @FXML private Label erroEstoqueMinimo;
    @FXML private Label erroPreco;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private ObservableList<ItemEstoque> listaItens;
    private ItemEstoque itemEmEdicao;

    @FXML
    public void initialize() {
        atualizarOpcoesCategoria();
    }

    public void inicializarContexto(PrincipalController principalController,
                                    EstoqueApiService apiService,
                                    ObservableList<ItemEstoque> listaItens,
                                    ItemEstoque itemEmEdicao) {
        this.principalController = principalController;
        this.apiService = apiService;
        this.listaItens = listaItens;
        this.itemEmEdicao = itemEmEdicao;
        atualizarTitulo();

        if (itemEmEdicao != null) {
            campoNome.setText(itemEmEdicao.getNome());
            campoSku.setText(itemEmEdicao.getSku());
            if (itemEmEdicao.getCategoria() != null
                    && !campoCategoria.getItems().contains(itemEmEdicao.getCategoria())) {
                campoCategoria.getItems().add(itemEmEdicao.getCategoria());
            }
            campoCategoria.setValue(itemEmEdicao.getCategoria());
            campoQuantidade.setText(String.valueOf(itemEmEdicao.getQuantidade()));
            campoEstoqueMinimo.setText(String.valueOf(itemEmEdicao.getEstoqueMinimo()));
            campoPreco.setText(String.format("%.2f", itemEmEdicao.getPrecoUnitario()));
        }
    }

    private void atualizarTitulo() {
        tituloTela.setText(itemEmEdicao != null ? "Editar item do estoque" : "Cadastrar novo item");
    }

    private void atualizarOpcoesCategoria() {
        String atual = campoCategoria.getValue();
        campoCategoria.getItems().clear();
        campoCategoria.getItems().addAll(
                "Matéria-prima", "Embalagens", "Ferramentas", "Eletrônicos", "Cosméticos", "Outros"
        );
        if (atual != null) {
            if (!campoCategoria.getItems().contains(atual)) {
                campoCategoria.getItems().add(atual);
            }
            campoCategoria.setValue(atual);
        }
    }

    @FXML
    private void salvar() {
        limparErrosVisuais();

        String nome = campoNome.getText();
        String sku = campoSku.getText() != null
                ? campoSku.getText().trim().toUpperCase(Locale.ROOT)
                : "";
        String categoria = campoCategoria.getValue();
        String qtdTexto = campoQuantidade.getText();
        String minTexto = campoEstoqueMinimo.getText();
        String precoTexto = campoPreco.getText();

        Map<String, String> erros = ValidadorEstoque.validarFormulario(
                nome, sku, categoria, qtdTexto, minTexto, precoTexto
        );

        if (!erros.isEmpty()) {
            exibirErrosNosCampos(erros);
            return;
        }

        int quantidade = Integer.parseInt(qtdTexto.trim());
        int minimo = Integer.parseInt(minTexto.trim());
        double preco = Double.parseDouble(precoTexto.trim().replace(",", "."));

        if (itemEmEdicao == null) {
            ItemEstoque novoItem = new ItemEstoque(null, nome.trim(), sku, categoria, quantidade, minimo, preco);
            enviarCriacao(novoItem);
        } else {
            ItemEstoque alteracoes = new ItemEstoque(
                    itemEmEdicao.getId(), nome.trim(), sku, categoria, quantidade, minimo, preco);
            enviarAtualizacao(alteracoes);
        }
    }

    private void enviarCriacao(ItemEstoque novoItem) {
        principalController.exibirCarregamento(true,
                "Cadastrando item...");
        apiService.criarItem(novoItem)
                .thenAccept(itemCriado -> Platform.runLater(() -> {
                    listaItens.add(0, itemCriado);
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso(
                            "Item cadastrado com sucesso.");
                    principalController.abrirCatalogo();
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao cadastrar item no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErro(
                                "Falha ao cadastrar item. Consulte o console para detalhes.",
                                () -> enviarCriacao(novoItem));
                    });
                    return null;
                });
    }

    private void enviarAtualizacao(ItemEstoque item) {
        principalController.exibirCarregamento(true,
                "Salvando alterações...");
        apiService.atualizarItem(item)
                .thenAccept(itemAtualizado -> Platform.runLater(() -> {
                    itemEmEdicao.setNome(itemAtualizado.getNome());
                    itemEmEdicao.setSku(itemAtualizado.getSku());
                    itemEmEdicao.setCategoria(itemAtualizado.getCategoria());
                    itemEmEdicao.setQuantidade(itemAtualizado.getQuantidade());
                    itemEmEdicao.setEstoqueMinimo(itemAtualizado.getEstoqueMinimo());
                    itemEmEdicao.setPrecoUnitario(itemAtualizado.getPrecoUnitario());
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso(
                            "Item atualizado com sucesso.");
                    principalController.abrirCatalogo();
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao atualizar item no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErro(
                                "Falha ao atualizar item. Consulte o console para detalhes.",
                                () -> enviarAtualizacao(item));
                    });
                    return null;
                });
    }

    @FXML
    private void cancelar() {
        principalController.abrirCatalogo();
    }

    private void limparErrosVisuais() {
        ocultarErro(campoNome, erroNome);
        ocultarErro(campoSku, erroSku);
        ocultarErro(campoCategoria, erroCategoria);
        ocultarErro(campoQuantidade, erroQuantidade);
        ocultarErro(campoEstoqueMinimo, erroEstoqueMinimo);
        ocultarErro(campoPreco, erroPreco);
    }

    private void ocultarErro(Control campo, Label rotuloErro) {
        campo.getStyleClass().remove("campo-invalido");
        rotuloErro.setVisible(false);
        rotuloErro.setManaged(false);
    }

    private void exibirErrosNosCampos(Map<String, String> erros) {
        if (erros.containsKey("nome")) marcarErro(campoNome, erroNome, erros.get("nome"));
        if (erros.containsKey("sku")) marcarErro(campoSku, erroSku, erros.get("sku"));
        if (erros.containsKey("categoria")) marcarErro(campoCategoria, erroCategoria, erros.get("categoria"));
        if (erros.containsKey("quantidade")) marcarErro(campoQuantidade, erroQuantidade, erros.get("quantidade"));
        if (erros.containsKey("estoqueMinimo")) marcarErro(campoEstoqueMinimo, erroEstoqueMinimo, erros.get("estoqueMinimo"));
        if (erros.containsKey("preco")) marcarErro(campoPreco, erroPreco, erros.get("preco"));
    }

    private void marcarErro(Control campo, Label rotuloErro, String mensagem) {
        if (!campo.getStyleClass().contains("campo-invalido")) {
            campo.getStyleClass().add("campo-invalido");
        }
        rotuloErro.setText(mensagem);
        rotuloErro.setVisible(true);
        rotuloErro.setManaged(true);
    }
}
