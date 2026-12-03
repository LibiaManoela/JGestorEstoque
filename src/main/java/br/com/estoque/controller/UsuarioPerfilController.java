package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import br.com.estoque.util.FormatadorData;
import br.com.estoque.validation.ValidadorEstoque;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class UsuarioPerfilController {

    @FXML private Label tituloPerfil;
    @FXML private Label badgeAvatar;
    @FXML private Label labelId;
    @FXML private Label labelRegistros;
    @FXML private Label labelMovimentacoes;
    @FXML private Label labelUltimoAcesso;
    @FXML private Label labelCriadoEm;
    @FXML private Label labelAtualizadoEm;
    @FXML private Label erroUsuario;
    @FXML private Button botaoVoltar;
    @FXML private TextField campoNomeUsuario;
    @FXML private TextField campoCargoUsuario;
    @FXML private TextField campoMatricula;
    @FXML private ComboBox<String> campoEquipe;
    @FXML private ComboBox<String> campoTurno;
    @FXML private ComboBox<String> campoNivelPermissao;
    @FXML private CheckBox campoPodeExcluir;
    @FXML private CheckBox campoPodeAprovar;
    @FXML private CheckBox campoAtivo;
    @FXML private TextField campoAvatarCor;
    @FXML private ComboBox<String> campoIdioma;
    @FXML private ComboBox<String> campoTema;
    @FXML private TextArea campoObservacoes;
    @FXML private Button botaoEditar;
    @FXML private Button botaoSalvar;
    @FXML private Button botaoCancelarEdicao;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private ObservableList<Usuario> listaUsuarios;
    private ObservableList<ItemEstoque> listaItens;
    private Usuario usuarioEmEdicao;
    private boolean editando;

    @FXML
    public void initialize() {
        campoEquipe.setItems(FXCollections.observableArrayList(
                "Almoxarifado Central", "Compras e Suprimentos", "Expedição", "Manutenção"));
        campoTurno.setItems(FXCollections.observableArrayList("Manhã", "Tarde", "Noite", "Comercial"));
        campoNivelPermissao.setItems(FXCollections.observableArrayList(
                "OPERADOR", "ESTOQUISTA", "SUPERVISOR", "ADMIN"));
        campoIdioma.setItems(FXCollections.observableArrayList("pt-BR", "en"));
        campoTema.setItems(FXCollections.observableArrayList("claro", "escuro"));
        campoNomeUsuario.textProperty().addListener((obs, antigo, novo) -> atualizarBadgeAvatar());
        campoAvatarCor.textProperty().addListener((obs, antiga, nova) -> atualizarBadgeAvatar());
    }

    public void inicializarContexto(
            PrincipalController principalController,
            EstoqueApiService apiService,
            ObservableList<Usuario> listaUsuarios,
            ObservableList<ItemEstoque> listaItens,
            Usuario usuario) {
        this.principalController = principalController;
        this.apiService = apiService;
        this.listaUsuarios = listaUsuarios;
        this.listaItens = listaItens;
        this.usuarioEmEdicao = usuario;

        principalController.requisicaoEmAndamentoProperty().addListener(
                (obs, antiga, emAndamento) -> atualizarEstadoBotoes(emAndamento));
        if (usuario == null) {
            tituloPerfil.setText("Novo perfil de usuário");
            labelId.setText("Gerado ao cadastrar");
            labelRegistros.setText("0");
            labelMovimentacoes.setText("0");
            labelUltimoAcesso.setText("—");
            labelCriadoEm.setText("Preenchido pelo banco");
            labelAtualizadoEm.setText("Preenchido pelo banco");
            campoTurno.setValue("Comercial");
            campoNivelPermissao.setValue("OPERADOR");
            campoAtivo.setSelected(true);
            campoAvatarCor.setText("#1B4332");
            campoIdioma.setValue("pt-BR");
            campoTema.setValue("claro");
            setEditando(true);
        } else {
            preencherPerfil(usuario);
            tituloPerfil.setText("Perfil de " + usuario.getNome());
            setEditando(false);
        }
        atualizarEstadoBotoes(principalController.isRequisicaoEmAndamento());
        atualizarBadgeAvatar();
    }

    @FXML
    private void voltar() {
        principalController.abrirUsuarios();
    }

    @FXML
    private void editar() {
        setEditando(true);
    }

    @FXML
    private void cancelarEdicao() {
        if (usuarioEmEdicao == null) {
            voltar();
            return;
        }
        preencherPerfil(usuarioEmEdicao);
        erroUsuario.setText("");
        setEditando(false);
    }

    @FXML
    private void salvarUsuario() {
        erroUsuario.setText("");
        String nome = campoNomeUsuario.getText() == null ? "" : campoNomeUsuario.getText().trim();
        String erroNome = ValidadorEstoque.validarNomeUsuario(nome);
        if (erroNome != null) {
            mostrarErro(erroNome);
            campoNomeUsuario.requestFocus();
            return;
        }

        boolean nomeDuplicado = listaUsuarios.stream().anyMatch(usuario ->
                !usuario.equals(usuarioEmEdicao)
                        && usuario.getNome() != null
                        && usuario.getNome().trim().equalsIgnoreCase(nome));
        if (nomeDuplicado) {
            mostrarErro("Já existe um usuário cadastrado com este nome.");
            campoNomeUsuario.requestFocus();
            return;
        }
        if (campoEquipe.getValue() == null || campoTurno.getValue() == null
                || campoNivelPermissao.getValue() == null
                || campoIdioma.getValue() == null || campoTema.getValue() == null) {
            mostrarErro("Selecione equipe, turno, nível de permissão, idioma e tema.");
            return;
        }
        String avatarCor = campoAvatarCor.getText() == null ? "" : campoAvatarCor.getText().trim();
        if (!avatarCor.matches("#[0-9A-Fa-f]{6}")) {
            mostrarErro("A cor do avatar deve estar no formato hexadecimal #RRGGBB.");
            campoAvatarCor.requestFocus();
            return;
        }

        Usuario alteracoes = new Usuario(usuarioEmEdicao == null ? null : usuarioEmEdicao.getId(), nome,
                textoOpcional(campoCargoUsuario.getText()));
        alteracoes.setMatricula(textoOpcional(campoMatricula.getText()));
        alteracoes.setEquipe(campoEquipe.getValue());
        alteracoes.setTurno(campoTurno.getValue());
        alteracoes.setNivelPermissao(campoNivelPermissao.getValue());
        alteracoes.setPodeExcluirItens(campoPodeExcluir.isSelected());
        alteracoes.setPodeAprovarReposicao(campoPodeAprovar.isSelected());
        alteracoes.setAtivo(campoAtivo.isSelected());
        alteracoes.setAvatarCor(avatarCor.toUpperCase(Locale.ROOT));
        alteracoes.setIdiomaPreferido(campoIdioma.getValue());
        alteracoes.setTemaPreferido(campoTema.getValue());
        alteracoes.setObservacoes(textoOpcional(campoObservacoes.getText()));
        if (usuarioEmEdicao == null) {
            criarUsuario(alteracoes);
        } else {
            atualizarUsuario(alteracoes);
        }
    }

    private void criarUsuario(Usuario novoUsuario) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        iniciarRequisicao("Cadastrando usuário...");
        apiService.criarUsuario(novoUsuario)
                .thenAccept(criado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    listaUsuarios.add(criado);
                    ordenarUsuarios();
                    usuarioEmEdicao = criado;
                    preencherPerfil(criado);
                    tituloPerfil.setText("Perfil de " + criado.getNome());
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso("Usuário cadastrado com sucesso.");
                    setEditando(false);
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao cadastrar usuário no Supabase", ex);
                    Platform.runLater(() -> finalizarComErro(
                            "Não foi possível cadastrar o usuário.", ex, () -> criarUsuario(novoUsuario)));
                    return null;
                });
    }

    private void atualizarUsuario(Usuario alteracoes) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        iniciarRequisicao("Salvando perfil...");
        apiService.atualizarUsuario(alteracoes)
                .thenAccept(atualizado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    atualizarUsuarioExistente(usuarioEmEdicao, atualizado);
                    ordenarUsuarios();
                    for (ItemEstoque item : listaItens) {
                        if (atualizado.getId().equals(item.getUsuarioId())) {
                            item.setUsuario(usuarioEmEdicao);
                        }
                    }
                    preencherPerfil(usuarioEmEdicao);
                    tituloPerfil.setText("Perfil de " + usuarioEmEdicao.getNome());
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso("Perfil atualizado com sucesso.");
                    setEditando(false);
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao atualizar usuário no Supabase", ex);
                    Platform.runLater(() -> finalizarComErro(
                            "Não foi possível atualizar o perfil.", ex, () -> atualizarUsuario(alteracoes)));
                    return null;
                });
    }

    private void iniciarRequisicao(String mensagem) {
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true, mensagem);
        atualizarEstadoBotoes(true);
    }

    private void finalizarComErro(String mensagem, Throwable erro, Runnable tentarNovamente) {
        principalController.finalizarRequisicao();
        principalController.exibirCarregamento(false, null);
        principalController.exibirErroOperacao(mensagem, erro, tentarNovamente);
        atualizarEstadoBotoes(principalController.isRequisicaoEmAndamento());
    }

    private void preencherPerfil(Usuario usuario) {
        campoNomeUsuario.setText(usuario.getNome());
        campoCargoUsuario.setText(usuario.getCargo());
        campoMatricula.setText(usuario.getMatricula());
        campoEquipe.setValue(usuario.getEquipe());
        campoTurno.setValue(usuario.getTurno());
        campoNivelPermissao.setValue(usuario.getNivelPermissao());
        campoPodeExcluir.setSelected(Boolean.TRUE.equals(usuario.getPodeExcluirItens()));
        campoPodeAprovar.setSelected(Boolean.TRUE.equals(usuario.getPodeAprovarReposicao()));
        campoAtivo.setSelected(Boolean.TRUE.equals(usuario.getAtivo()));
        campoAvatarCor.setText(usuario.getAvatarCor());
        campoIdioma.setValue(usuario.getIdiomaPreferido());
        campoTema.setValue(usuario.getTemaPreferido());
        campoObservacoes.setText(usuario.getObservacoes());
        labelId.setText(String.valueOf(usuario.getId()));
        labelRegistros.setText(valorOuTraco(usuario.getTotalRegistrosCriados()));
        labelMovimentacoes.setText(valorOuTraco(usuario.getTotalMovimentacoes()));
        labelUltimoAcesso.setText(FormatadorData.formatar(usuario.getUltimoAcessoEm()));
        labelCriadoEm.setText(FormatadorData.formatar(usuario.getCriadoEm()));
        labelAtualizadoEm.setText(FormatadorData.formatar(usuario.getAtualizadoEm()));
        erroUsuario.setText("");
        atualizarBadgeAvatar();
    }

    private void setEditando(boolean editando) {
        this.editando = editando;
        for (TextField campo : List.of(campoNomeUsuario, campoCargoUsuario, campoMatricula, campoAvatarCor)) {
            campo.setEditable(editando);
        }
        for (ComboBox<String> campo : List.of(
                campoEquipe, campoTurno, campoNivelPermissao, campoIdioma, campoTema)) {
            campo.setDisable(!editando);
        }
        campoPodeExcluir.setDisable(!editando);
        campoPodeAprovar.setDisable(!editando);
        campoAtivo.setDisable(!editando);
        campoObservacoes.setEditable(editando);
        botaoEditar.setVisible(!editando && usuarioEmEdicao != null);
        botaoEditar.setManaged(!editando && usuarioEmEdicao != null);
        botaoSalvar.setVisible(editando);
        botaoSalvar.setManaged(editando);
        botaoCancelarEdicao.setVisible(editando && usuarioEmEdicao != null);
        botaoCancelarEdicao.setManaged(editando && usuarioEmEdicao != null);
        botaoSalvar.setText(usuarioEmEdicao == null ? "Cadastrar usuário" : "Salvar alterações");
        atualizarEstadoBotoes(principalController != null && principalController.isRequisicaoEmAndamento());
    }

    private void atualizarEstadoBotoes(boolean emAndamento) {
        if (botaoVoltar != null) {
            botaoVoltar.setDisable(emAndamento);
        }
        if (botaoSalvar != null) {
            botaoSalvar.setDisable(emAndamento || !editando);
        }
        if (botaoEditar != null) {
            botaoEditar.setDisable(emAndamento);
        }
        if (botaoCancelarEdicao != null) {
            botaoCancelarEdicao.setDisable(emAndamento);
        }
    }

    private void atualizarBadgeAvatar() {
        if (badgeAvatar == null) {
            return;
        }
        String nome = campoNomeUsuario.getText() == null ? "" : campoNomeUsuario.getText().trim();
        String[] partes = nome.isBlank() ? new String[0] : nome.split("\\s+");
        String iniciais = partes.length > 1
                ? partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)
                : partes.length == 1 ? partes[0].substring(0, Math.min(2, partes[0].length())) : "US";
        badgeAvatar.setText(iniciais.toUpperCase(Locale.ROOT));
        String cor = campoAvatarCor.getText() == null ? "" : campoAvatarCor.getText().trim();
        badgeAvatar.setStyle("-fx-background-color: "
                + (cor.matches("#[0-9A-Fa-f]{6}") ? cor : "#1B4332") + ";");
    }

    private static void atualizarUsuarioExistente(Usuario destino, Usuario origem) {
        destino.setNome(origem.getNome());
        destino.setCargo(origem.getCargo());
        destino.setMatricula(origem.getMatricula());
        destino.setEquipe(origem.getEquipe());
        destino.setTurno(origem.getTurno());
        destino.setNivelPermissao(origem.getNivelPermissao());
        destino.setPodeExcluirItens(origem.getPodeExcluirItens());
        destino.setPodeAprovarReposicao(origem.getPodeAprovarReposicao());
        destino.setAtivo(origem.getAtivo());
        destino.setAvatarCor(origem.getAvatarCor());
        destino.setIdiomaPreferido(origem.getIdiomaPreferido());
        destino.setTemaPreferido(origem.getTemaPreferido());
        destino.setTotalRegistrosCriados(origem.getTotalRegistrosCriados());
        destino.setTotalMovimentacoes(origem.getTotalMovimentacoes());
        destino.setObservacoes(origem.getObservacoes());
        destino.setUltimoAcessoEm(origem.getUltimoAcessoEm());
        destino.setCriadoEm(origem.getCriadoEm());
        destino.setAtualizadoEm(origem.getAtualizadoEm());
    }

    private void ordenarUsuarios() {
        listaUsuarios.sort(Comparator.comparing(
                usuario -> usuario.getNome() == null ? "" : usuario.getNome(),
                String.CASE_INSENSITIVE_ORDER));
    }

    private static String valorOuTraco(Object valor) {
        return valor == null || valor.toString().isBlank() ? "—" : valor.toString();
    }

    private static String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void mostrarErro(String mensagem) {
        erroUsuario.setText(mensagem);
    }
}
