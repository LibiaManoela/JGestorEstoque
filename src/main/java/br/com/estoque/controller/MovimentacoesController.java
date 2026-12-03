package br.com.estoque.controller;

import br.com.estoque.model.MovimentacaoEstoque;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Locale;

public class MovimentacoesController {

    @FXML private TextField campoBusca;
    @FXML private ComboBox<String> filtroTipo;
    @FXML private ComboBox<Usuario> filtroUsuario;
    @FXML private DatePicker filtroDataInicio;
    @FXML private DatePicker filtroDataFim;
    @FXML private Button botaoAtualizar;
    @FXML private Label labelTotal;
    @FXML private TableView<MovimentacaoEstoque> tabelaMovimentacoes;
    @FXML private TableColumn<MovimentacaoEstoque, Long> colId;
    @FXML private TableColumn<MovimentacaoEstoque, String> colData;
    @FXML private TableColumn<MovimentacaoEstoque, String> colItem;
    @FXML private TableColumn<MovimentacaoEstoque, String> colSku;
    @FXML private TableColumn<MovimentacaoEstoque, String> colTipo;
    @FXML private TableColumn<MovimentacaoEstoque, String> colDelta;
    @FXML private TableColumn<MovimentacaoEstoque, Integer> colAnterior;
    @FXML private TableColumn<MovimentacaoEstoque, Integer> colNova;
    @FXML private TableColumn<MovimentacaoEstoque, String> colUsuario;
    @FXML private TableColumn<MovimentacaoEstoque, String> colResponsavel;
    @FXML private TableColumn<MovimentacaoEstoque, String> colOrigem;
    @FXML private TableColumn<MovimentacaoEstoque, String> colMotivo;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private final ObservableList<MovimentacaoEstoque> movimentacoes = FXCollections.observableArrayList();
    private FilteredList<MovimentacaoEstoque> movimentacoesFiltradas;
    private boolean carregando;

    @FXML
    public void initialize() {
        filtroTipo.getItems().setAll("Todos os tipos", "CRIACAO", "ENTRADA", "REPOSICAO", "SAIDA", "AJUSTE");
        filtroTipo.setValue("Todos os tipos");
        colId.setCellValueFactory(m -> new javafx.beans.property.SimpleObjectProperty<>(m.getValue().getId()));
        colData.setCellValueFactory(m -> texto(m.getValue().getCriadoEm()));
        colItem.setCellValueFactory(m -> texto(
                m.getValue().getItem() == null ? null : m.getValue().getItem().getNome()));
        colSku.setCellValueFactory(m -> texto(
                m.getValue().getItem() == null ? null : m.getValue().getItem().getSku()));
        colTipo.setCellValueFactory(m -> texto(m.getValue().getTipoMovimentacao()));
        colDelta.setCellValueFactory(m -> {
            Integer delta = m.getValue().getQuantidadeDelta();
            return texto(delta == null ? null : delta > 0 ? "+" + delta : delta.toString());
        });
        colAnterior.setCellValueFactory(m ->
                new javafx.beans.property.SimpleObjectProperty<>(m.getValue().getQuantidadeAnterior()));
        colNova.setCellValueFactory(m ->
                new javafx.beans.property.SimpleObjectProperty<>(m.getValue().getQuantidadeNova()));
        colUsuario.setCellValueFactory(m -> {
            Usuario usuario = m.getValue().getOperador();
            return texto(usuario == null ? null : usuario.getNome());
        });
        /**colResponsavel.setCellValueFactory(m -> {
            Usuario usuario = m.getValue().getUsuario();
            return texto(usuario == null ? null : usuario.getNome());
        });**/
        colOrigem.setCellValueFactory(m -> texto(m.getValue().getOrigem()));
        //colMotivo.setCellValueFactory(m -> texto(m.getValue().getMotivo()));

        movimentacoesFiltradas = new FilteredList<>(movimentacoes, movimento -> true);
        tabelaMovimentacoes.setItems(movimentacoesFiltradas);
        campoBusca.textProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroTipo.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroUsuario.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroDataInicio.valueProperty().addListener((obs, antiga, nova) -> aplicarFiltros());
        filtroDataFim.valueProperty().addListener((obs, antiga, nova) -> aplicarFiltros());
    }

    public void inicializarContexto(
            PrincipalController principalController,
            EstoqueApiService apiService,
            ObservableList<Usuario> listaUsuarios) {
        this.principalController = principalController;
        this.apiService = apiService;
        botaoAtualizar.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        filtroUsuario.setItems(listaUsuarios);
        carregarMovimentacoes();
    }

    @FXML
    private void atualizar() {
        carregarMovimentacoes();
    }

    @FXML
    private void limparFiltros() {
        campoBusca.clear();
        filtroTipo.setValue("Todos os tipos");
        filtroUsuario.getSelectionModel().clearSelection();
        filtroDataInicio.setValue(null);
        filtroDataFim.setValue(null);
    }

    private void carregarMovimentacoes() {
        if (carregando) {
            return;
        }
        carregando = true;
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true, "Carregando histórico de movimentações...");
        apiService.listarMovimentacoes()
                .thenAccept(registros -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    carregando = false;
                    movimentacoes.setAll(registros);
                    aplicarFiltros();
                    principalController.exibirCarregamento(false, null);
                    labelTotal.setText(movimentacoesFiltradas.size() + " movimentações");
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao carregar o histórico de movimentações", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        carregando = false;
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErroOperacao(
                                "Não foi possível carregar o histórico de movimentações.", ex,
                                this::carregarMovimentacoes);
                    });
                    return null;
                });
    }

    private void aplicarFiltros() {
        if (movimentacoesFiltradas == null) {
            return;
        }
        String termo = campoBusca.getText() == null
                ? "" : campoBusca.getText().trim().toLowerCase(Locale.ROOT);
        String tipo = filtroTipo.getValue();
        Usuario usuarioSelecionado = filtroUsuario.getValue();
        LocalDate inicio = filtroDataInicio.getValue();
        LocalDate fim = filtroDataFim.getValue();

        movimentacoesFiltradas.setPredicate(movimento -> {
            String nomeItem = movimento.getItem() == null ? null : movimento.getItem().getNome();
            String sku = movimento.getItem() == null ? null : movimento.getItem().getSku();
            Usuario responsavel = movimento.getUsuario();
            Usuario operador = movimento.getOperador();
            boolean correspondeBusca = termo.isEmpty()
                    || contem(nomeItem, termo)
                    || contem(sku, termo)
                    || contem(responsavel == null ? null : responsavel.getNome(), termo)
                    || contem(responsavel == null ? null : responsavel.getMatricula(), termo)
                    || contem(operador == null ? null : operador.getNome(), termo)
                    || contem(operador == null ? null : operador.getMatricula(), termo)
                    || contem(movimento.getMotivo(), termo)
                    || contem(movimento.getOrigem(), termo);
            boolean correspondeTipo = tipo == null || tipo.equals("Todos os tipos")
                    || tipo.equals(movimento.getTipoMovimentacao());
            boolean correspondeUsuario = usuarioSelecionado == null
                    || usuarioSelecionado.getId().equals(movimento.getOperadorId());
            LocalDate data = dataLocal(movimento.getCriadoEm());
            boolean correspondeInicio = inicio == null || (data != null && !data.isBefore(inicio));
            boolean correspondeFim = fim == null || (data != null && !data.isAfter(fim));
            return correspondeBusca && correspondeTipo && correspondeUsuario
                    && correspondeInicio && correspondeFim;
        });
        if (labelTotal != null) {
            labelTotal.setText(movimentacoesFiltradas.size() + " movimentações");
        }
    }

    private static LocalDate dataLocal(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(valor).toLocalDate();
        } catch (RuntimeException ignorado) {
            try {
                return Instant.parse(valor).atZone(ZoneId.systemDefault()).toLocalDate();
            } catch (RuntimeException tambemIgnorado) {
                return null;
            }
        }
    }

    private static boolean contem(String valor, String termo) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(termo);
    }

    private static SimpleStringProperty texto(String valor) {
        return new SimpleStringProperty(valor == null || valor.isBlank() ? "—" : valor);
    }
}
