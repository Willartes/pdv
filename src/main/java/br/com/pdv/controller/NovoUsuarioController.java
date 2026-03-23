package br.com.pdv.controller;

import br.com.pdv.dao.UsuarioDAO;
import br.com.pdv.model.Usuario;
import br.com.pdv.util.AlertUtil;
import br.com.pdv.util.LogUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class NovoUsuarioController {

    @FXML private Label tituloLabel;
    @FXML private TextField nomeField;
    @FXML private TextField loginField;
    @FXML private PasswordField senhaField;
    @FXML private PasswordField confirmarSenhaField;
    @FXML private ComboBox<String> perfilComboBox;
    @FXML private CheckBox ativoCheck;
    @FXML private Label erroLabel;
    @FXML private Label perfilDescLabel;

    private final UsuarioDAO dao = UsuarioDAO.getInstance();
    private Usuario usuarioEdicao;     // null = novo
    private Runnable onSalvar;

    public void setOnSalvar(Runnable callback) { this.onSalvar = callback; }

    public void setUsuario(Usuario usuario) {
        this.usuarioEdicao = usuario;
    }

    @FXML
    public void initialize() {
        perfilComboBox.setItems(FXCollections.observableArrayList("ADMIN", "GERENTE", "OPERADOR"));

        perfilComboBox.setOnAction(e -> {
            String p = perfilComboBox.getValue();
            if (p == null) return;
            perfilDescLabel.setText(switch (p) {
                case "ADMIN"    -> "Acesso total: PDV, Produtos, Clientes, Relatórios e Usuários.";
                case "GERENTE"  -> "Acesso a PDV, Produtos e Clientes. Sem Relatórios nem Usuários.";
                case "OPERADOR" -> "Acesso somente ao PDV (vendas). Sem acesso ao menu de gestão.";
                default -> "";
            });
        });

        erroLabel.setVisible(false);
    }

    /** Chamado pelo UsuariosController após load, para preencher em modo edição. */
    public void preencherFormulario() {
        if (usuarioEdicao != null) {
            tituloLabel.setText("Editar Usuário");
            nomeField.setText(usuarioEdicao.getNome());
            loginField.setText(usuarioEdicao.getLogin());
            senhaField.setPromptText("Deixe em branco para manter");
            confirmarSenhaField.setPromptText("Deixe em branco para manter");
            perfilComboBox.setValue(usuarioEdicao.getPerfil());
            ativoCheck.setSelected(Boolean.TRUE.equals(usuarioEdicao.isAtivo()));
            perfilComboBox.fireEvent(new javafx.event.ActionEvent());
        }
    }

    @FXML
    private void salvar() {
        erroLabel.setVisible(false);

        String nome   = nomeField.getText().trim();
        String login  = loginField.getText().trim();
        String senha  = senhaField.getText();
        String conf   = confirmarSenhaField.getText();
        String perfil = perfilComboBox.getValue();

        // Validações
        if (nome.isEmpty())  { mostrarErro("Nome é obrigatório."); return; }
        if (login.isEmpty()) { mostrarErro("Login é obrigatório."); return; }
        if (perfil == null)  { mostrarErro("Selecione um perfil."); return; }

        if (usuarioEdicao == null) {
            // Novo usuário — senha obrigatória
            if (senha.isEmpty()) { mostrarErro("Senha é obrigatória."); return; }
        }

        if (!senha.isEmpty() && !senha.equals(conf)) {
            mostrarErro("As senhas não coincidem."); return;
        }

        if (!senha.isEmpty() && senha.length() < 4) {
            mostrarErro("A senha deve ter pelo menos 4 caracteres."); return;
        }

        try {
            if (usuarioEdicao == null) {
                // Criar novo
                Usuario novo = new Usuario(nome, login, senha, perfil);
                novo.setAtivo(ativoCheck.isSelected());
                dao.create(novo);
                LogUtil.info(getClass(), "Usuário criado: " + login);
            } else {
                // Atualizar existente
                usuarioEdicao.setNome(nome);
                usuarioEdicao.setLogin(login);
                if (!senha.isEmpty()) usuarioEdicao.setSenha(senha);
                usuarioEdicao.setPerfil(perfil);
                usuarioEdicao.setAtivo(ativoCheck.isSelected());
                dao.update(usuarioEdicao);
                LogUtil.info(getClass(), "Usuário atualizado: " + login);
            }

            if (onSalvar != null) onSalvar.run();
            fechar();

        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao salvar usuário: " + e.getMessage(), e);
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                mostrarErro("Login '" + login + "' já existe. Escolha outro.");
            } else {
                mostrarErro("Erro ao salvar: " + e.getMessage());
            }
        }
    }

    @FXML
    private void cancelar() { fechar(); }

    private void fechar() {
        ((Stage) nomeField.getScene().getWindow()).close();
    }

    private void mostrarErro(String msg) {
        erroLabel.setText(msg);
        erroLabel.setVisible(true);
    }
}
