package br.com.pdv.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/**
 * Utilitário de navegação global.
 * O Stage é resolvido no momento do clique (não na inicialização),
 * evitando NullPointerException quando o nó ainda não está na cena.
 */
public class NavUtil {

    private NavUtil() {}

    public static void configurarNav(
            Stage ignoredStage,          // mantido por compatibilidade, não usado
            Label navUsuarioLabel,
            Button navBtnMenu, Button navBtnProdutos, Button navBtnClientes,
            Button navBtnUsuarios, Button navBtnRelatorios, Button navBtnSair) {

        // Exibir usuário logado
        if (navUsuarioLabel != null && Sessao.getUsuario() != null)
            navUsuarioLabel.setText("👤 " + Sessao.getUsuario().getNome()
                    + "  |  " + Sessao.getPerfilLabel());

        // Permissões
        if (!Sessao.isGerente()) {
            hide(navBtnProdutos);
        }
        if (!Sessao.isAdmin()) {
            hide(navBtnUsuarios);
            hide(navBtnRelatorios);
        }

        // Ações — Stage resolvido no momento do clique via getScene().getWindow()
        setNav(navBtnMenu,       "MainView.fxml");
        setNav(navBtnProdutos,   "ProdutosView.fxml");
        setNav(navBtnClientes,   "ClientesView.fxml");
        setNav(navBtnUsuarios,   "UsuariosView.fxml");
        setNav(navBtnRelatorios, "ReportsView.fxml");

        if (navBtnSair != null) {
            navBtnSair.setOnAction(e -> sair(stageOf(navBtnSair)));
        }
    }

    /** Registra navegação usando o Stage resolvido no momento do clique. */
    private static void setNav(Button btn, String fxml) {
        if (btn != null) {
            btn.setOnAction(e -> navegar(stageOf(btn), fxml));
        }
    }

    /** Resolve o Stage a partir de qualquer nó na cena. */
    private static Stage stageOf(javafx.scene.Node node) {
        try {
            return (Stage) node.getScene().getWindow();
        } catch (Exception e) {
            return null;
        }
    }

    private static void hide(Button b) {
        if (b != null) { b.setVisible(false); b.setManaged(false); }
    }

    public static void navegar(Stage stage, String fxml) {
        if (stage == null) {
            LogUtil.error(NavUtil.class, "Erro ao navegar para " + fxml + ": stage nulo", null);
            return;
        }
        try {
            Parent root = FXMLLoader.load(
                NavUtil.class.getResource("/br/com/pdv/gui/views/" + fxml));
            double w = stage.getWidth(), h = stage.getHeight();
            boolean max = stage.isMaximized();
            stage.setScene(new Scene(root, w, h));
            stage.setMaximized(max);
        } catch (Exception ex) {
            LogUtil.error(NavUtil.class, "Erro ao navegar para " + fxml + ": " + ex.getMessage(), ex);
        }
    }

    private static void sair(Stage stage) {
        if (!AlertUtil.showConfirmation("Logout", "Deseja sair do sistema?")) return;
        Sessao.encerrar();
        if (stage == null) return;
        try {
            Parent root = FXMLLoader.load(
                NavUtil.class.getResource("/br/com/pdv/gui/views/LoginView.fxml"));
            stage.setMaximized(false);
            stage.setScene(new Scene(root, 480, 520));
            stage.setWidth(480);
            stage.setHeight(520);
        } catch (Exception ex) {
            LogUtil.error(NavUtil.class, "Erro ao voltar para login: " + ex.getMessage(), ex);
        }
    }
}
