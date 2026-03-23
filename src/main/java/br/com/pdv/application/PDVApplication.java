package br.com.pdv.application;

import br.com.pdv.util.DatabaseConnection;
import br.com.pdv.util.LogUtil;
import br.com.pdv.util.Sessao;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class PDVApplication extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        DatabaseConnection.getInstance();
        LogUtil.info(PDVApplication.class, "Banco de dados inicializado");

        Parent root = FXMLLoader.load(
            getClass().getResource("/br/com/pdv/gui/views/LoginView.fxml"));

        Scene scene = new Scene(root, 480, 520);
        primaryStage.setTitle("PDV - Login");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(380);
        primaryStage.setMinHeight(440);
        primaryStage.setResizable(true);
        primaryStage.show();

        LogUtil.info(PDVApplication.class, "Tela de login exibida");
    }

    @Override
    public void stop() {
        Sessao.encerrar();
        DatabaseConnection.closeAll();
        LogUtil.info(PDVApplication.class, "Aplicação encerrada");
    }

    public static void main(String[] args) {
        // Evita erros GL_FRAMEBUFFER no Linux com Mesa
        System.setProperty("prism.order", "sw");
        System.setProperty("prism.verbose", "false");
        launch(args);
    }
}
