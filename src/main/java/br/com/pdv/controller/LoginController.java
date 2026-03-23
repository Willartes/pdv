package br.com.pdv.controller;

import br.com.pdv.dao.UsuarioDAO;
import br.com.pdv.model.Usuario;
import br.com.pdv.util.AlertUtil;
import br.com.pdv.util.LogUtil;
import br.com.pdv.util.Sessao;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField loginField;
    @FXML private PasswordField senhaField;
    @FXML private Button entrarButton;
    @FXML private Label erroLabel;
    @FXML private Label versaoLabel;

    private final UsuarioDAO usuarioDAO = UsuarioDAO.getInstance();

    @FXML
    public void initialize() {
        erroLabel.setVisible(false);
        versaoLabel.setText("PDV v1.0");

        // Enter em qualquer campo faz login
        loginField.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) senhaField.requestFocus(); });
        senhaField.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) fazerLogin(); });

        // Foco automático
        Platform.runLater(() -> loginField.requestFocus());
    }

    @FXML
    private void fazerLogin() {
        String login = loginField.getText().trim();
        String senha = senhaField.getText();

        erroLabel.setVisible(false);

        if (login.isEmpty() || senha.isEmpty()) {
            mostrarErro("Preencha login e senha.");
            return;
        }

        try {
            Usuario usuario = usuarioDAO.findByLogin(login);

            if (usuario == null || !senha.equals(usuario.getSenha())) {
                mostrarErro("Login ou senha incorretos.");
                senhaField.clear();
                senhaField.requestFocus();
                return;
            }

            if (usuario.isAtivo() == null || !usuario.isAtivo()) {
                mostrarErro("Usuário inativo. Contate o administrador.");
                return;
            }

            // Inicia sessão
            Sessao.iniciar(usuario);

            // Abre tela principal
            abrirTelaPrincipal();

        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao autenticar: " + e.getMessage(), e);
            mostrarErro("Erro interno. Tente novamente.");
        }
    }

    private void mostrarErro(String msg) {
        erroLabel.setText(msg);
        erroLabel.setVisible(true);
    }

    private void abrirTelaPrincipal() {
        try {
            Parent root = FXMLLoader.load(
                getClass().getResource("/br/com/pdv/gui/views/MainView.fxml"));
            Stage stage = (Stage) entrarButton.getScene().getWindow();
            Scene scene = new Scene(root, 1300, 700);
            stage.setScene(scene);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.setMaximized(true);
            LogUtil.info(getClass(), "Tela principal aberta para: " + Sessao.getUsuario().getNome());
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao abrir tela principal: " + e.getMessage(), e);
            AlertUtil.showError("Erro", "Não foi possível abrir o sistema: " + e.getMessage());
        }
    }
}
