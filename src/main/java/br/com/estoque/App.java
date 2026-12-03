package br.com.estoque;

import br.com.estoque.controller.LoginController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import br.com.estoque.controller.PrincipalController;
import br.com.estoque.model.Usuario;
import br.com.estoque.service.EstoqueApiService;

public class App extends Application {
    private final EstoqueApiService apiService = new EstoqueApiService();
    private Stage stage;

    @Override
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        var icone = getClass().getResource("/icon.jpg");
        if (icone == null) {
            throw new IllegalStateException("Não foi possível localizar o ícone da aplicação.");
        }
        stage.getIcons().add(new Image(icone.toExternalForm()));
        mostrarLogin();
        stage.setTitle("Gestor Estoque — Controle de Materiais e Insumos");
        stage.setMinWidth(820);
        stage.setMinHeight(600);
        stage.show();
    }

    private void mostrarLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();
            LoginController controller = loader.getController();
            controller.inicializarContexto(apiService, this::abrirAplicacao);

            Scene scene = new Scene(root, 1120, 720);
            scene.getStylesheets().add(getClass().getResource("/css/estilo.css").toExternalForm());
            stage.setScene(scene);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível carregar a tela de login.", e);
        }
    }

    private void abrirAplicacao(Usuario usuario) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/principal.fxml"));
            Parent root = loader.load();
            PrincipalController controller = loader.getController();
            controller.inicializarSessao(usuario, () -> {
                apiService.definirUsuarioLogado(null);
                mostrarLogin();
            });

            Scene scene = new Scene(root, 1120, 720);
            scene.getStylesheets().add(getClass().getResource("/css/estilo.css").toExternalForm());
            stage.setScene(scene);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível abrir o estoque após o login.", e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
