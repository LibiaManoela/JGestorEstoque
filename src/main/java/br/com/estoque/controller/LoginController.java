package br.com.estoque.controller;

import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;
import br.com.estoque.service.MensagemErroApi;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.function.Consumer;

public class LoginController {

    @FXML private TextField campoLogin;
    @FXML private PasswordField campoSenha;
    @FXML private Label mensagemErro;
    @FXML private Label mensagemStatus;
    @FXML private Button botaoEntrar;

    private EstoqueApiService apiService;
    private Consumer<Usuario> aoAutenticar;
    private boolean requisicaoEmAndamento;

    public void inicializarContexto(EstoqueApiService apiService, Consumer<Usuario> aoAutenticar) {
        this.apiService = apiService;
        this.aoAutenticar = aoAutenticar;
    }

    @FXML
    private void entrar() {
        if (requisicaoEmAndamento) {
            return;
        }
        String login = campoLogin.getText() == null ? "" : campoLogin.getText().trim();
        String senha = campoSenha.getText();
        if (login.isBlank() || senha == null || senha.isBlank()) {
            exibirErro("Informe seu login e senha.");
            return;
        }

        requisicaoEmAndamento = true;
        botaoEntrar.setDisable(true);
        mensagemErro.setVisible(false);
        mensagemErro.setManaged(false);
        mensagemStatus.setText("Verificando seus dados...");
        mensagemStatus.setVisible(true);

        apiService.autenticarDemo(login, senha)
                .thenAccept(resultado -> Platform.runLater(() -> {
                    requisicaoEmAndamento = false;
                    botaoEntrar.setDisable(false);
                    mensagemStatus.setVisible(false);
                    if (resultado.isEmpty()) {
                        campoSenha.clear();
                        exibirErro("Login ou senha inválidos, ou conta desativada.");
                        return;
                    }
                    apiService.definirUsuarioLogado(resultado.get());
                    aoAutenticar.accept(resultado.get());
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        requisicaoEmAndamento = false;
                        botaoEntrar.setDisable(false);
                        mensagemStatus.setVisible(false);
                        campoSenha.clear();
                        exibirErro("Não foi possível verificar o login.\n" + MensagemErroApi.paraUsuario(ex));
                        System.err.println("Falha ao validar login demonstrativo: " + ex.getMessage());
                        ex.printStackTrace(System.err);
                    });
                    return null;
                });
    }

    private void exibirErro(String mensagem) {
        mensagemErro.setText(mensagem);
        mensagemErro.setVisible(true);
        mensagemErro.setManaged(true);
    }
}
