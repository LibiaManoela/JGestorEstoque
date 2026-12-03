package br.com.estoque.controller;

import br.com.estoque.model.Usuario;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.Locale;

public class UsuariosController {

    @FXML private TextField campoBusca;
    @FXML private ComboBox<String> filtroEquipe;
    @FXML private ComboBox<String> filtroPermissao;
    @FXML private ComboBox<String> filtroStatus;
    @FXML private Button botaoAtualizar;
    @FXML private Button botaoVisualizar;
    @FXML private TableView<Usuario> tabelaUsuarios;
    @FXML private TableColumn<Usuario, Long> colId;
    @FXML private TableColumn<Usuario, String> colNome;
    @FXML private TableColumn<Usuario, String> colMatricula;
    @FXML private TableColumn<Usuario, String> colEquipe;
    @FXML private TableColumn<Usuario, String> colTurno;
    @FXML private TableColumn<Usuario, String> colPermissao;
    @FXML private TableColumn<Usuario, String> colStatus;
    @FXML private TableColumn<Usuario, Integer> colRegistros;
    @FXML private TableColumn<Usuario, Integer> colMovimentacoes;

    private PrincipalController principalController;
    private ObservableList<Usuario> listaUsuarios;
    private FilteredList<Usuario> usuariosFiltrados;

    @FXML
    public void initialize() {
        filtroEquipe.getItems().setAll(
                "Todas as equipes", "Almoxarifado Central", "Compras e Suprimentos", "Expedição", "Manutenção");
        filtroEquipe.setValue("Todas as equipes");
        filtroPermissao.getItems().setAll(
                "Todos os níveis", "OPERADOR", "ESTOQUISTA", "SUPERVISOR", "ADMIN");
        filtroPermissao.setValue("Todos os níveis");
        filtroStatus.getItems().setAll("Todos", "Ativos", "Inativos");
        filtroStatus.setValue("Todos");

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colMatricula.setCellValueFactory(cell -> texto(cell.getValue().getMatricula()));
        colEquipe.setCellValueFactory(cell -> texto(cell.getValue().getEquipe()));
        colTurno.setCellValueFactory(cell -> texto(cell.getValue().getTurno()));
        colPermissao.setCellValueFactory(new PropertyValueFactory<>("nivelPermissao"));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                Boolean.TRUE.equals(cell.getValue().getAtivo()) ? "Ativo" : "Inativo"));
        colRegistros.setCellValueFactory(new PropertyValueFactory<>("totalRegistrosCriados"));
        colMovimentacoes.setCellValueFactory(new PropertyValueFactory<>("totalMovimentacoes"));

        campoBusca.textProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroEquipe.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroPermissao.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        filtroStatus.valueProperty().addListener((obs, antigo, novo) -> aplicarFiltros());
        tabelaUsuarios.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                visualizarSelecionado();
            }
        });
    }

    public void inicializarContexto(
            PrincipalController principalController,
            ObservableList<Usuario> listaUsuarios) {
        this.principalController = principalController;
        this.listaUsuarios = listaUsuarios;
        botaoAtualizar.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        botaoVisualizar.disableProperty().bind(tabelaUsuarios.getSelectionModel().selectedItemProperty().isNull()
                .or(principalController.requisicaoEmAndamentoProperty()));
        campoBusca.setText(principalController.getFiltroUsuarioBusca());
        filtroEquipe.setValue(principalController.getFiltroUsuarioEquipe());
        filtroPermissao.setValue(principalController.getFiltroUsuarioPermissao());
        filtroStatus.setValue(principalController.getFiltroUsuarioStatus());
        usuariosFiltrados = new FilteredList<>(listaUsuarios, usuario -> true);
        tabelaUsuarios.setItems(usuariosFiltrados);
        aplicarFiltros();
    }

    @FXML
    private void atualizar() {
        principalController.carregarDadosIniciais();
    }

    @FXML
    private void visualizarSelecionado() {
        Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
        if (selecionado != null) {
            principalController.abrirPerfilUsuario(selecionado);
        }
    }

    @FXML
    private void novoUsuario() {
        principalController.abrirNovoUsuario();
    }

    @FXML
    private void limparFiltros() {
        campoBusca.clear();
        filtroEquipe.setValue("Todas as equipes");
        filtroPermissao.setValue("Todos os níveis");
        filtroStatus.setValue("Todos");
    }

    private void aplicarFiltros() {
        if (usuariosFiltrados == null) {
            return;
        }
        String termo = campoBusca.getText() == null
                ? "" : campoBusca.getText().trim().toLowerCase(Locale.ROOT);
        String equipe = filtroEquipe.getValue();
        String permissao = filtroPermissao.getValue();
        String status = filtroStatus.getValue();

        usuariosFiltrados.setPredicate(usuario -> {
            boolean correspondeBusca = termo.isEmpty()
                    || contem(usuario.getNome(), termo)
                    || contem(usuario.getMatricula(), termo)
                    || contem(usuario.getCargo(), termo)
                    || contem(usuario.getEquipe(), termo);
            boolean correspondeEquipe = equipe == null || equipe.equals("Todas as equipes")
                    || equipe.equals(usuario.getEquipe());
            boolean correspondePermissao = permissao == null || permissao.equals("Todos os níveis")
                    || permissao.equals(usuario.getNivelPermissao());
            boolean correspondeStatus = status == null || status.equals("Todos")
                    || status.equals("Ativos") == Boolean.TRUE.equals(usuario.getAtivo());
            return correspondeBusca && correspondeEquipe && correspondePermissao && correspondeStatus;
        });
        if (principalController != null) {
            principalController.guardarFiltrosUsuarios(
                    campoBusca.getText() == null ? "" : campoBusca.getText(),
                    equipe == null ? "Todas as equipes" : equipe,
                    permissao == null ? "Todos os níveis" : permissao,
                    status == null ? "Todos" : status);
        }
    }

    private static boolean contem(String valor, String termo) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(termo);
    }

    private static SimpleStringProperty texto(String valor) {
        return new SimpleStringProperty(valor == null || valor.isBlank() ? "—" : valor);
    }
}
