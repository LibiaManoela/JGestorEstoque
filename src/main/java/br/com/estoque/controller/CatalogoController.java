
package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.service.EstoqueApiService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

// Tela 1: controla a tabela geral, a barra de busca,
// o filtro por categoria e a exclusão com confirmação.
public class CatalogoController {

    @FXML private Label tituloCatalogo;
    @FXML private Label subtituloCatalogo;
    @FXML private TextField campoBusca;
    @FXML private ComboBox<String> filtroCategoria;
    @FXML private Button botaoAtualizar;
    @FXML private Button botaoEditar;
    @FXML private Button botaoExcluir;

    @FXML private TableView<ItemEstoque> tabelaEstoque;
    @FXML private TableColumn<ItemEstoque, String> colSku;
    @FXML private TableColumn<ItemEstoque, String> colNome;
    @FXML private TableColumn<ItemEstoque, String> colCategoria;
    @FXML private TableColumn<ItemEstoque, String> colResponsavel;
    @FXML private TableColumn<ItemEstoque, Integer> colQuantidade;
    @FXML private TableColumn<ItemEstoque, Integer> colMinimo;
    @FXML private TableColumn<ItemEstoque, String> colPreco;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private ObservableList<ItemEstoque> listaItens;
    private FilteredList<ItemEstoque> listaFiltrada;

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colResponsavel.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getNomeResponsavel())
        );
        colQuantidade.setCellValueFactory(new PropertyValueFactory<>("quantidade"));
        colMinimo.setCellValueFactory(new PropertyValueFactory<>("estoqueMinimo"));

        colPreco.setCellValueFactory(cell -> {
            Double valor = cell.getValue().getPrecoUnitario();
            return new SimpleStringProperty(
                    valor != null ? String.format("%.2f", valor) : "0,00"
            );
        });

        tabelaEstoque.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, novo) -> botaoEditar.setDisable(novo == null));
    }

    public void inicializarContexto(
            PrincipalController principalController,
            EstoqueApiService apiService,
            ObservableList<ItemEstoque> listaItens) {

        this.principalController = principalController;
        this.apiService = apiService;
        this.listaItens = listaItens;

        botaoAtualizar.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        botaoExcluir.disableProperty().bind(
                tabelaEstoque.getSelectionModel().selectedItemProperty().isNull()
                        .or(principalController.requisicaoEmAndamentoProperty())
        );

        this.listaFiltrada = new FilteredList<>(listaItens, p -> true);
        tabelaEstoque.setItems(listaFiltrada);

        listaItens.addListener(
                (ListChangeListener<ItemEstoque>) c -> atualizarCategorias()
        );

        campoBusca.textProperty().addListener(
                (obs, antigo, novo) -> aplicarFiltros()
        );

        filtroCategoria.valueProperty().addListener(
                (obs, antigo, novo) -> aplicarFiltros()
        );

        atualizarCategorias();
    }

    @FXML
    private void atualizar() {
        principalController.carregarDadosIniciais();
    }

    private void atualizarCategorias() {
        if (listaItens == null) return;

        String todasLabel = "Todas as categorias";

        List<String> categorias = listaItens.stream()
                .map(ItemEstoque::getCategoria)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        filtroCategoria.getItems().clear();
        filtroCategoria.getItems().add(todasLabel);
        filtroCategoria.getItems().addAll(categorias);
        filtroCategoria.setValue(todasLabel);
    }

    private void aplicarFiltros() {
        if (listaFiltrada == null) return;

        String termo = campoBusca.getText() == null
                ? ""
                : campoBusca.getText().trim().toLowerCase(Locale.ROOT);

        String categoriaSelecionada = filtroCategoria.getValue();
        String todasLabel = "Todas as categorias";

        listaFiltrada.setPredicate(item -> {
            boolean bateTexto = termo.isEmpty()
                    || (item.getNome() != null
                    && item.getNome().toLowerCase(Locale.ROOT).contains(termo))
                    || (item.getSku() != null
                    && item.getSku().toLowerCase(Locale.ROOT).contains(termo))
                    || item.getNomeResponsavel().toLowerCase(Locale.ROOT).contains(termo);

            boolean bateCategoria = categoriaSelecionada == null
                    || categoriaSelecionada.equals(todasLabel)
                    || categoriaSelecionada.equals(item.getCategoria());

            return bateTexto && bateCategoria;
        });
    }

    @FXML
    private void editarSelecionado() {
        ItemEstoque selecionado =
                tabelaEstoque.getSelectionModel().getSelectedItem();

        if (selecionado != null) {
            principalController.abrirFormulario(selecionado);
        }
    }

    @FXML
    private void excluirSelecionado() {
        ItemEstoque selecionado =
                tabelaEstoque.getSelectionModel().getSelectedItem();

        if (selecionado == null) return;

        ButtonType cancelar = new ButtonType(
                "Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        // OTHER substitui DESTRUCTIVE para compatibilidade com JavaFX.
        ButtonType excluir = new ButtonType(
                "Excluir",
                ButtonBar.ButtonData.OTHER
        );

        Alert confirmacao = new Alert(
                Alert.AlertType.CONFIRMATION,
                "",
                cancelar,
                excluir
        );

        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText(null);

        if (tabelaEstoque.getScene() != null
                && tabelaEstoque.getScene().getWindow() != null) {
            confirmacao.initOwner(
                    tabelaEstoque.getScene().getWindow()
            );
        }

        DialogPane pane = confirmacao.getDialogPane();
        pane.getStyleClass().add("dialog-confirmacao-exclusao");
        pane.setGraphic(null);
        pane.setPrefWidth(420);

        FontIcon icone = new FontIcon("fth-trash-2");
        icone.setIconSize(22);
        icone.getStyleClass().add("dialogo-icone-exclusao");

        Label titulo = new Label("Excluir item do estoque?");
        titulo.getStyleClass().add("dialogo-titulo");

        Label detalhes = new Label(
                "Item: " + selecionado.getNome()
                        + "\nSKU: " + selecionado.getSku()
        );
        detalhes.setWrapText(true);
        detalhes.getStyleClass().add("dialogo-detalhes");

        Label aviso = new Label("Esta ação não pode ser desfeita.");
        aviso.getStyleClass().add("dialogo-aviso");

        VBox texto = new VBox(7, titulo, detalhes, aviso);
        texto.setMaxWidth(320);
        HBox conteudo = new HBox(14, icone, texto);
        conteudo.setAlignment(Pos.CENTER_LEFT);
        conteudo.getStyleClass().add("dialogo-conteudo-exclusao");
        pane.setContent(conteudo);

        Button botaoCancelar = (Button) pane.lookupButton(cancelar);
        botaoCancelar.getStyleClass().add("botao-secundario");
        Button botaoExcluir = (Button) pane.lookupButton(excluir);
        botaoExcluir.getStyleClass().add("botao-perigo");

        if (tabelaEstoque.getScene() != null) {
            pane.getStylesheets().addAll(
                    tabelaEstoque.getScene().getStylesheets()
            );

            if (tabelaEstoque.getScene().getRoot()
                    .getStyleClass().contains("tema-escuro")) {
                pane.getStyleClass().add("tema-escuro");
            }
        }

        Optional<ButtonType> resposta = confirmacao.showAndWait();

        if (resposta.isPresent() && resposta.get() == excluir) {
            executarExclusao(selecionado);
        }
    }

    private void executarExclusao(ItemEstoque item) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(
                true,
                "Removendo item..."
        );

        apiService.excluirItem(item.getId())
                .thenAccept(v -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    listaItens.remove(item);

                    principalController.exibirCarregamento(
                            false,
                            null
                    );

                    principalController.exibirSucesso(
                            "Item removido com sucesso."
                    );
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole(
                            "Falha ao excluir item do Supabase",
                            ex
                    );

                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        principalController.exibirCarregamento(
                                false,
                                null
                        );

                        principalController.exibirErroOperacao(
                                "Não foi possível excluir o item.", ex, () -> executarExclusao(item));
                    });

                    return null;
                });
    }
}
