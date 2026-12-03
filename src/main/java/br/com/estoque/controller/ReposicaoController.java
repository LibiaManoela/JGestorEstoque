package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.service.EstoqueApiService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

// Tela 3: Exibe itens com estoque abaixo do mínimo e permite ajuste rápido de quantidade (PATCH).
public class ReposicaoController {

    @FXML private Label tituloReposicao;
    @FXML private Label subtituloReposicao;
    @FXML private Label labelQtdRepor;
    @FXML private Spinner<Integer> spinnerQuantidadeRepor;
    @FXML private Button botaoAtualizar;
    @FXML private Button botaoRepor;

    @FXML private TableView<ItemEstoque> tabelaCriticos;
    @FXML private TableColumn<ItemEstoque, String> colSku;
    @FXML private TableColumn<ItemEstoque, String> colNome;
    @FXML private TableColumn<ItemEstoque, String> colResponsavel;
    @FXML private TableColumn<ItemEstoque, Integer> colQuantidade;
    @FXML private TableColumn<ItemEstoque, Integer> colMinimo;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private FilteredList<ItemEstoque> itensCriticos;

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colResponsavel.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getNomeResponsavel())
        );
        colQuantidade.setCellValueFactory(new PropertyValueFactory<>("quantidade"));
        colMinimo.setCellValueFactory(new PropertyValueFactory<>("estoqueMinimo"));

        spinnerQuantidadeRepor.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10000, 10)
        );
    }

    public void inicializarContexto(PrincipalController principalController,
                                    EstoqueApiService apiService,
                                    ObservableList<ItemEstoque> listaItens) {
        this.principalController = principalController;
        this.apiService = apiService;
        this.itensCriticos = new FilteredList<>(listaItens, ItemEstoque::isEstoqueCritico);
        tabelaCriticos.setItems(itensCriticos);
        botaoAtualizar.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        botaoRepor.disableProperty().bind(
                tabelaCriticos.getSelectionModel().selectedItemProperty().isNull()
                        .or(principalController.requisicaoEmAndamentoProperty())
        );
    }

    @FXML
    private void atualizar() {
        principalController.carregarDadosIniciais();
    }

    @FXML
    private void registrarReposicao() {
        ItemEstoque selecionado = tabelaCriticos.getSelectionModel().getSelectedItem();
        if (selecionado == null) return;

        int quantidadeAdicionar = spinnerQuantidadeRepor.getValue();
        executarReposicao(selecionado, quantidadeAdicionar);
    }

    private void executarReposicao(ItemEstoque item, int quantidadeAdicionar) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        Integer quantidadeAtual = item.getQuantidade();
        if (quantidadeAtual == null || (long) quantidadeAtual + quantidadeAdicionar > 100000) {
            principalController.exibirErro(
                    "A reposição ultrapassa o limite de 100.000 unidades.",
                    null);
            return;
        }

        int quantidadeAnterior = quantidadeAtual;
        item.setQuantidade(quantidadeAnterior + quantidadeAdicionar);

        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true,
                "Registrando reposição...");
        apiService.atualizarItem(item, "REPOSICAO")
                .thenAccept(itemAtualizado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    tabelaCriticos.refresh();
                    itensCriticos.setPredicate(ItemEstoque::isEstoqueCritico);
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso(
                            "Estoque atualizado para " + item.getQuantidade() + " unidades.");
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao registrar reposição no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        item.setQuantidade(quantidadeAnterior);
                        tabelaCriticos.refresh();
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErroOperacao(
                                "Não foi possível registrar a reposição.", ex,
                                () -> executarReposicao(item, quantidadeAdicionar));
                    });
                    return null;
                });
    }
}
