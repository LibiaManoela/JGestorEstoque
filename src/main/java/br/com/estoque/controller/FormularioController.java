package br.com.estoque.controller;

import br.com.estoque.model.ItemEstoque;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import br.com.estoque.validation.ValidadorEstoque;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

// Tela 2: Controla o formulário de cadastro e edição completa de insumos com exibição de erros.
public class FormularioController {

    private record CampoValidavel(
            String chave,
            Control controle,
            Label rotuloErro,
            Supplier<String> validador,
            Supplier<Boolean> temValorPreenchido
    ) {}

    @FXML private ScrollPane scrollFormulario;
    @FXML private Label tituloTela;
    @FXML private Label subtituloFormulario;
    @FXML private Label labelNome;
    @FXML private Label labelResponsavel;
    @FXML private Label labelSku;
    @FXML private Label labelCategoria;
    @FXML private Label labelQuantidade;
    @FXML private Label labelMinimo;
    @FXML private Label labelPreco;
    @FXML private Button btnCancelar;
    @FXML private Button btnSalvar;

    @FXML private TextField campoNome;
    @FXML private ComboBox<Usuario> campoResponsavel;
    @FXML private TextField campoSku;
    @FXML private ComboBox<String> campoCategoria;
    @FXML private TextField campoQuantidade;
    @FXML private TextField campoEstoqueMinimo;
    @FXML private TextField campoPreco;

    @FXML private Label erroNome;
    @FXML private Label dicaResponsavel;
    @FXML private Label erroResponsavel;
    @FXML private Label erroSku;
    @FXML private Label erroCategoria;
    @FXML private Label erroQuantidade;
    @FXML private Label erroEstoqueMinimo;
    @FXML private Label erroPreco;

    private PrincipalController principalController;
    private EstoqueApiService apiService;
    private ObservableList<ItemEstoque> listaItens;
    private ItemEstoque itemEmEdicao;
    private List<CampoValidavel> camposValidaveis;
    private boolean tentouSalvar;

    @FXML
    public void initialize() {
        atualizarOpcoesCategoria();
        camposValidaveis = List.of(
                new CampoValidavel(
                        "nome", campoNome, erroNome,
                        () -> ValidadorEstoque.validarNome(campoNome.getText()),
                        () -> textoPreenchido(campoNome)
                ),
                new CampoValidavel(
                        "responsavel", campoResponsavel, erroResponsavel,
                        () -> ValidadorEstoque.validarResponsavel(campoResponsavel.getValue()),
                        () -> campoResponsavel.getValue() != null
                ),
                new CampoValidavel(
                        "sku", campoSku, erroSku,
                        () -> ValidadorEstoque.validarSku(campoSku.getText()),
                        () -> textoPreenchido(campoSku)
                ),
                new CampoValidavel(
                        "categoria", campoCategoria, erroCategoria,
                        () -> ValidadorEstoque.validarCategoria(campoCategoria.getValue()),
                        () -> campoCategoria.getValue() != null && !campoCategoria.getValue().trim().isEmpty()
                ),
                new CampoValidavel(
                        "quantidade", campoQuantidade, erroQuantidade,
                        () -> ValidadorEstoque.validarQuantidade(campoQuantidade.getText()),
                        () -> textoPreenchido(campoQuantidade)
                ),
                new CampoValidavel(
                        "estoqueMinimo", campoEstoqueMinimo, erroEstoqueMinimo,
                        () -> ValidadorEstoque.validarEstoqueMinimo(campoEstoqueMinimo.getText()),
                        () -> textoPreenchido(campoEstoqueMinimo)
                ),
                new CampoValidavel(
                        "preco", campoPreco, erroPreco,
                        () -> ValidadorEstoque.validarPreco(campoPreco.getText()),
                        () -> textoPreenchido(campoPreco)
                )
        );
        configurarTratamentoInterativoDosCampos();
    }

    public void inicializarContexto(PrincipalController principalController,
                                    EstoqueApiService apiService,
                                    ObservableList<ItemEstoque> listaItens,
                                    ObservableList<Usuario> listaUsuarios,
                                    ItemEstoque itemEmEdicao) {
        this.principalController = principalController;
        this.apiService = apiService;
        this.listaItens = listaItens;
        this.itemEmEdicao = itemEmEdicao;
        this.tentouSalvar = false;
        btnSalvar.disableProperty().bind(principalController.requisicaoEmAndamentoProperty());
        campoResponsavel.setItems(listaUsuarios);
        boolean semUsuarios = listaUsuarios.isEmpty();
        campoResponsavel.setPromptText(semUsuarios ? "Nenhum usuário encontrado" : "Selecione o responsável");
        atualizarDicaResponsavel(semUsuarios);
        limparErrosVisuais();
        atualizarTitulo();

        if (itemEmEdicao != null) {
            campoNome.setText(itemEmEdicao.getNome());
            selecionarResponsavelInicial(listaUsuarios, itemEmEdicao);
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

    private void selecionarResponsavelInicial(ObservableList<Usuario> listaUsuarios, ItemEstoque item) {
        if (item.getUsuarioId() == null) {
            campoResponsavel.setValue(null);
            return;
        }
        Usuario encontrado = listaUsuarios.stream()
                .filter(u -> item.getUsuarioId().equals(u.getId()))
                .findFirst()
                .orElse(item.getUsuario());
        if (encontrado != null && !listaUsuarios.contains(encontrado)) {
            campoResponsavel.getItems().add(encontrado);
        }
        campoResponsavel.setValue(encontrado);
    }

    private void configurarTratamentoInterativoDosCampos() {
        for (CampoValidavel campo : camposValidaveis) {
            if (campo.controle() instanceof TextField textField) {
                textField.textProperty().addListener((obs, antigo, novo) ->
                        ocultarErro(campo.controle(), campo.rotuloErro())
                );
            } else if (campo.controle() instanceof ComboBox<?> comboBox) {
                comboBox.valueProperty().addListener((obs, antigo, novo) ->
                        ocultarErro(campo.controle(), campo.rotuloErro())
                );
            }

            campo.controle().focusedProperty().addListener((obs, estavaFocado, estaFocado) -> {
                if (!estavaFocado || estaFocado || (btnCancelar != null && btnCancelar.isFocused())) {
                    return;
                }
                if (campo.controle() == campoSku) {
                    normalizarCampoSku();
                }
                if (tentouSalvar || campo.temValorPreenchido().get()) {
                    validarCampoIndividual(campo);
                }
            });
        }
    }

    private void normalizarCampoSku() {
        String texto = campoSku.getText();
        if (texto == null) {
            return;
        }
        String normalizado = texto.trim().toUpperCase(Locale.ROOT);
        if (!normalizado.equals(texto)) {
            campoSku.setText(normalizado);
        }
    }

    private void validarCampoIndividual(CampoValidavel campo) {
        String mensagem = campo.validador().get();
        if (mensagem != null) {
            marcarErro(campo.controle(), campo.rotuloErro(), mensagem);
        } else {
            ocultarErro(campo.controle(), campo.rotuloErro());
        }
    }

    private static boolean textoPreenchido(TextField campo) {
        return campo.getText() != null && !campo.getText().trim().isEmpty();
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
        tentouSalvar = true;
        limparErrosVisuais();
        normalizarCampoSku();

        String nome = campoNome.getText();
        Usuario responsavel = campoResponsavel.getValue();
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
        String erroResp = ValidadorEstoque.validarResponsavel(responsavel);
        if (erroResp != null) {
            erros.put("responsavel", erroResp);
        }

        if (!erros.isEmpty()) {
            exibirErrosNosCampos(erros);
            focarPrimeiroCampoComErro(erros);
            return;
        }

        int quantidade = Integer.parseInt(qtdTexto.trim());
        int minimo = Integer.parseInt(minTexto.trim());
        double preco = ValidadorEstoque.interpretarPreco(precoTexto);

        if (itemEmEdicao == null) {
            ItemEstoque novoItem = new ItemEstoque(
                    null, nome.trim(), sku, categoria, quantidade, minimo, preco,
                    responsavel.getId(), responsavel
            );
            enviarCriacao(novoItem);
        } else {
            ItemEstoque alteracoes = new ItemEstoque(
                    itemEmEdicao.getId(), nome.trim(), sku, categoria, quantidade, minimo, preco,
                    responsavel.getId(), responsavel
            );
            enviarAtualizacao(alteracoes);
        }
    }

    private void enviarCriacao(ItemEstoque novoItem) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true,
                "Cadastrando item...");
        apiService.criarItem(novoItem)
                .thenAccept(itemCriado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    listaItens.add(0, itemCriado);
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso(
                            "Item cadastrado com sucesso.");
                    principalController.abrirCatalogo();
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao cadastrar item no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
                        principalController.exibirCarregamento(false, null);
                        principalController.exibirErro(
                                "Falha ao cadastrar item. Consulte o console para detalhes.",
                                () -> enviarCriacao(novoItem));
                    });
                    return null;
                });
    }

    private void enviarAtualizacao(ItemEstoque item) {
        if (principalController.isRequisicaoEmAndamento()) {
            return;
        }
        principalController.iniciarRequisicao();
        principalController.exibirCarregamento(true,
                "Salvando alterações...");
        apiService.atualizarItem(item)
                .thenAccept(itemAtualizado -> Platform.runLater(() -> {
                    principalController.finalizarRequisicao();
                    itemEmEdicao.setNome(itemAtualizado.getNome());
                    itemEmEdicao.setSku(itemAtualizado.getSku());
                    itemEmEdicao.setCategoria(itemAtualizado.getCategoria());
                    itemEmEdicao.setQuantidade(itemAtualizado.getQuantidade());
                    itemEmEdicao.setEstoqueMinimo(itemAtualizado.getEstoqueMinimo());
                    itemEmEdicao.setPrecoUnitario(itemAtualizado.getPrecoUnitario());
                    itemEmEdicao.setUsuarioId(itemAtualizado.getUsuarioId());
                    itemEmEdicao.setUsuario(itemAtualizado.getUsuario());
                    principalController.exibirCarregamento(false, null);
                    principalController.exibirSucesso(
                            "Item atualizado com sucesso.");
                    principalController.abrirCatalogo();
                }))
                .exceptionally(ex -> {
                    principalController.registrarErroConsole("Falha ao atualizar item no Supabase", ex);
                    Platform.runLater(() -> {
                        principalController.finalizarRequisicao();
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
        for (CampoValidavel campo : camposValidaveis) {
            ocultarErro(campo.controle(), campo.rotuloErro());
        }
    }

    private void atualizarDicaResponsavel(boolean exibir) {
        if (dicaResponsavel != null) {
            dicaResponsavel.setVisible(exibir);
            dicaResponsavel.setManaged(exibir);
        }
    }

    private void ocultarErro(Control campo, Label rotuloErro) {
        campo.getStyleClass().remove("campo-invalido");
        rotuloErro.setText("");
        rotuloErro.setVisible(false);
        rotuloErro.setManaged(false);
        if (campo == campoResponsavel) {
            atualizarDicaResponsavel(campoResponsavel.getItems() == null || campoResponsavel.getItems().isEmpty());
        }
    }

    private void exibirErrosNosCampos(Map<String, String> erros) {
        for (CampoValidavel campo : camposValidaveis) {
            String mensagem = erros.get(campo.chave());
            if (mensagem != null) {
                marcarErro(campo.controle(), campo.rotuloErro(), mensagem);
            }
        }
    }

    private void focarPrimeiroCampoComErro(Map<String, String> erros) {
        for (CampoValidavel campo : camposValidaveis) {
            if (erros.containsKey(campo.chave())) {
                Platform.runLater(() -> {
                    campo.controle().requestFocus();
                    garantirVisivel(campo.controle());
                });
                return;
            }
        }
    }

    private void garantirVisivel(Control campo) {
        if (scrollFormulario == null || scrollFormulario.getContent() == null) {
            return;
        }
        Bounds boundsConteudo = scrollFormulario.getContent().getBoundsInLocal();
        Bounds boundsCampo = campo.localToScene(campo.getBoundsInLocal());
        Bounds boundsScroll = scrollFormulario.getContent().localToScene(boundsConteudo);
        double alturaDisponivel = boundsConteudo.getHeight() - scrollFormulario.getViewportBounds().getHeight();
        if (alturaDisponivel > 0 && boundsCampo != null && boundsScroll != null) {
            double yRelativo = boundsCampo.getMinY() - boundsScroll.getMinY() - 24;
            double vValue = Math.max(0.0, Math.min(1.0, yRelativo / alturaDisponivel));
            scrollFormulario.setVvalue(vValue);
        }
    }

    private void marcarErro(Control campo, Label rotuloErro, String mensagem) {
        if (campo == campoResponsavel) {
            atualizarDicaResponsavel(false);
        }
        if (!campo.getStyleClass().contains("campo-invalido")) {
            campo.getStyleClass().add("campo-invalido");
        }
        rotuloErro.setText(mensagem);
        rotuloErro.setVisible(true);
        rotuloErro.setManaged(true);
    }
}
