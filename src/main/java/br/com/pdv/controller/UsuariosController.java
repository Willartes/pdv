package br.com.pdv.controller;

import br.com.pdv.dao.UsuarioDAO;
import br.com.pdv.model.Usuario;
import br.com.pdv.util.AlertUtil;
import br.com.pdv.util.LogUtil;
import br.com.pdv.util.Sessao;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.stream.Collectors;

public class UsuariosController  {
    // ── Barra de Navegação Global ──────────────────────────────────────────
    @FXML private Label  navUsuarioLabel;
    @FXML private Button navBtnMenu;
    @FXML private Button navBtnProdutos;
    @FXML private Button navBtnClientes;
    @FXML private Button navBtnUsuarios;
    @FXML private Button navBtnRelatorios;
    @FXML private Button navBtnSair;

    private void setupNav(javafx.stage.Stage stage) {
        br.com.pdv.util.NavUtil.configurarNav(stage,
            navUsuarioLabel, navBtnMenu, navBtnProdutos,
            navBtnClientes, navBtnUsuarios, navBtnRelatorios, navBtnSair);
    }
    @FXML private void navMenu()       { br.com.pdv.util.NavUtil.navegar(getStage(), "MainView.fxml"); }
    @FXML private void navProdutos()   { br.com.pdv.util.NavUtil.navegar(getStage(), "ProdutosView.fxml"); }
    @FXML private void navClientes()   { br.com.pdv.util.NavUtil.navegar(getStage(), "ClientesView.fxml"); }
    @FXML private void navUsuarios()   { br.com.pdv.util.NavUtil.navegar(getStage(), "UsuariosView.fxml"); }
    @FXML private void navRelatorios() { br.com.pdv.util.NavUtil.navegar(getStage(), "ReportsView.fxml"); }
    @FXML private void navSair() {
        if (br.com.pdv.util.AlertUtil.showConfirmation("Logout", "Deseja sair do sistema?")) {
            br.com.pdv.util.Sessao.encerrar();
            javafx.stage.Stage s = getStage();
            br.com.pdv.util.NavUtil.navegar(s, "LoginView.fxml");
            s.setMaximized(false); s.setWidth(480); s.setHeight(520);
        }
    }
    // ──────────────────────────────────────────────────────────────────────


    @FXML private TableView<Usuario> tabelaUsuarios;
    @FXML private TableColumn<Usuario, String> colId;
    @FXML private TableColumn<Usuario, String> colNome;
    @FXML private TableColumn<Usuario, String> colLogin;
    @FXML private TableColumn<Usuario, String> colPerfil;
    @FXML private TableColumn<Usuario, String> colAtivo;
    @FXML private TableColumn<Usuario, Void>   colAcoes;
    @FXML private TextField buscaField;
    @FXML private ComboBox<String> filtroPerfil;
    @FXML private Label statusLabel;
    @FXML private Button btnNovoUsuario;

    private final UsuarioDAO dao = UsuarioDAO.getInstance();
    private ObservableList<Usuario> todos = FXCollections.observableArrayList();
    private Scene cenaAnterior;

    public void setCenaAnterior(Scene scene) { this.cenaAnterior = scene; }

    @FXML
    public void initialize() {
        // Somente ADMIN acessa esta tela
        if (!Sessao.isAdmin()) {
            AlertUtil.showError("Acesso negado", "Apenas administradores podem gerenciar usuários.");
            return;
        }

        configurarColunas();

        filtroPerfil.setItems(FXCollections.observableArrayList(
            "Todos", "ADMIN", "GERENTE", "OPERADOR"));
        filtroPerfil.setValue("Todos");

        carregarUsuarios();
        setupNav(getStage());
    }

    private void configurarColunas() {
        colId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colLogin.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLogin()));
        colPerfil.setCellValueFactory(d -> new SimpleStringProperty(labelPerfil(d.getValue().getPerfil())));
        colAtivo.setCellValueFactory(d -> new SimpleStringProperty(
            Boolean.TRUE.equals(d.getValue().isAtivo()) ? "✅ Ativo" : "❌ Inativo"));

        // Coluna de ações: Editar + Ativar/Desativar + Excluir
        colAcoes.setCellFactory(col -> new TableCell<>() {
            private final Button btnEditar = new Button("✏️ Editar");
            private final Button btnToggle = new Button();
            private final Button btnExcluir = new Button("🗑️");
            private final HBox box = new HBox(4, btnEditar, btnToggle, btnExcluir);

            {
                btnEditar.setStyle("-fx-background-color:#3498db;-fx-text-fill:white;-fx-cursor:hand;-fx-font-size:11;-fx-background-radius:3;");
                btnToggle.setStyle("-fx-cursor:hand;-fx-font-size:11;-fx-background-radius:3;");
                btnExcluir.setStyle("-fx-background-color:#e74c3c;-fx-text-fill:white;-fx-cursor:hand;-fx-font-size:11;-fx-background-radius:3;");

                btnEditar.setOnAction(e -> editarUsuario(getTableRow().getItem()));
                btnToggle.setOnAction(e -> toggleAtivo(getTableRow().getItem()));
                btnExcluir.setOnAction(e -> excluirUsuario(getTableRow().getItem()));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                Usuario u = getTableRow().getItem();
                // Não deixar excluir o próprio usuário logado
                btnExcluir.setDisable(u.getId().equals(Sessao.getUsuario().getId()));

                boolean ativo = Boolean.TRUE.equals(u.isAtivo());
                btnToggle.setText(ativo ? "⏸ Desativar" : "▶ Ativar");
                btnToggle.setStyle(ativo
                    ? "-fx-background-color:#e67e22;-fx-text-fill:white;-fx-cursor:hand;-fx-font-size:11;-fx-background-radius:3;"
                    : "-fx-background-color:#27ae60;-fx-text-fill:white;-fx-cursor:hand;-fx-font-size:11;-fx-background-radius:3;");
                setGraphic(box);
            }
        });
    }

    private void carregarUsuarios() {
        try {
            todos = FXCollections.observableArrayList(dao.findAll());
            aplicarFiltro();
            statusLabel.setText(todos.size() + " usuário(s) cadastrado(s)");
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao carregar usuários: " + e.getMessage(), e);
            AlertUtil.showError("Erro", "Não foi possível carregar os usuários.");
        }
    }

    @FXML
    private void filtrar() { aplicarFiltro(); }

    @FXML
    private void limparFiltro() {
        buscaField.clear();
        filtroPerfil.setValue("Todos");
        aplicarFiltro();
    }

    private void aplicarFiltro() {
        String busca = buscaField.getText().toLowerCase().trim();
        String perfil = filtroPerfil.getValue();

        List<Usuario> filtrados = todos.stream()
            .filter(u -> busca.isEmpty()
                || u.getNome().toLowerCase().contains(busca)
                || u.getLogin().toLowerCase().contains(busca))
            .filter(u -> "Todos".equals(perfil) || perfil.equalsIgnoreCase(u.getPerfil()))
            .collect(Collectors.toList());

        tabelaUsuarios.setItems(FXCollections.observableArrayList(filtrados));
        statusLabel.setText(filtrados.size() + " de " + todos.size() + " usuário(s)");
    }

    @FXML
    private void novoUsuario() {
        abrirFormulario(null);
    }

    private void editarUsuario(Usuario usuario) {
        if (usuario == null) return;
        abrirFormulario(usuario);
    }

    private void abrirFormulario(Usuario usuario) {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/br/com/pdv/gui/views/NovoUsuarioView.fxml"));
            Parent root = loader.load();
            NovoUsuarioController ctrl = loader.getController();
            ctrl.setUsuario(usuario);
            ctrl.preencherFormulario();
            ctrl.setOnSalvar(this::carregarUsuarios);

            Stage dialog = new Stage();
            dialog.setTitle(usuario == null ? "Novo Usuário" : "Editar Usuário");
            dialog.setScene(new Scene(root, 460, 420));
            dialog.setMinWidth(400);
            dialog.setMinHeight(380);
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.showAndWait();
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao abrir formulário: " + e.getMessage(), e);
            AlertUtil.showError("Erro", e.getMessage());
        }
    }

    private void toggleAtivo(Usuario usuario) {
        if (usuario == null) return;
        boolean novoEstado = !Boolean.TRUE.equals(usuario.isAtivo());
        String acao = novoEstado ? "ativar" : "desativar";
        if (!AlertUtil.showConfirmation("Confirmar", "Deseja " + acao + " o usuário " + usuario.getNome() + "?")) return;
        try {
            usuario.setAtivo(novoEstado);
            dao.update(usuario);
            carregarUsuarios();
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao " + acao + " usuário: " + e.getMessage(), e);
            AlertUtil.showError("Erro", e.getMessage());
        }
    }

    private void excluirUsuario(Usuario usuario) {
        if (usuario == null) return;
        if (!AlertUtil.showConfirmation("Excluir", "Excluir o usuário " + usuario.getNome() + "?\nEsta ação não pode ser desfeita.")) return;
        try {
            dao.delete(usuario.getId());
            carregarUsuarios();
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao excluir usuário: " + e.getMessage(), e);
            AlertUtil.showError("Erro", e.getMessage());
        }
    }

    @FXML
    private void voltar() {
        try {
            Stage stage = (Stage) tabelaUsuarios.getScene().getWindow();
            if (cenaAnterior != null) {
                stage.setScene(cenaAnterior);
                stage.setMaximized(true);
            } else {
                Parent root = FXMLLoader.load(
                    getClass().getResource("/br/com/pdv/gui/views/MainView.fxml"));
                stage.setScene(new Scene(root, 1300, 700));
                stage.setMaximized(true);
            }
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao voltar: " + e.getMessage(), e);
        }
    }

    private String labelPerfil(String p) {
        if (p == null) return "";
        return switch (p.toUpperCase()) {
            case "ADMIN"    -> "🔴 Administrador";
            case "GERENTE"  -> "🟡 Gerente";
            case "OPERADOR" -> "🟢 Operador";
            default -> p;
        };
    }

    protected Stage getStage() {
        try { return (Stage) tabelaUsuarios.getScene().getWindow(); }
        catch (Exception e) { return null; }
    }
}
