package br.com.pdv.controller;

import br.com.pdv.dao.*;
import br.com.pdv.exception.CpfCnpjDuplicadoException;
import br.com.pdv.model.*;
import br.com.pdv.util.AlertUtil;
import br.com.pdv.util.DatabaseConnection;
import br.com.pdv.util.LogUtil;
import br.com.pdv.util.Sessao;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Controller principal do PDV.
 * Gerencia o fluxo de vendas: busca de produto, adição de itens,
 * pagamento e finalização com baixa de estoque.
 */
public class MainController implements Initializable {

    // ── Campos do formulário ─────────────────────────────────────────
    @FXML private TextField productField;
    @FXML private TextField clientField;
    @FXML private TextField quantityField;
    @FXML private TextField unitValueField;
    @FXML private TextField totalValueField;
    @FXML private ComboBox<String> sellerComboBox;

    // ── Tabela de itens ──────────────────────────────────────────────
    @FXML private TableView<ItemPedido> pedidoTable;
    @FXML private TableColumn<ItemPedido, String> colProduto;
    @FXML private TableColumn<ItemPedido, String> colCodigo;
    @FXML private TableColumn<ItemPedido, Integer> colQtd;
    @FXML private TableColumn<ItemPedido, String> colPreco;
    @FXML private TableColumn<ItemPedido, String> colTotal;

    // ── Labels de totais ─────────────────────────────────────────────
    @FXML private Label subtotalLabel;
    @FXML private Label receivedLabel;
    @FXML private Label remainingLabel;
    @FXML private Label changeLabel;

    // ── Botões ───────────────────────────────────────────────────────
    @FXML private Button incluirButton;
    @FXML private Button cancelButton;
    @FXML private Button salvarButton;
    @FXML private Button paymentButton;
    @FXML private Button configButton;

    // ── Navegação (permissões) ────────────────────────────────────────
    @FXML private Button btnMenu;
    @FXML private Button btnProdutos;
    @FXML private Button btnClientes;
    @FXML private Button btnRelatorios;
    @FXML private Button btnUsuarios;
    @FXML private Button btnSair;
    @FXML private Label usuarioLabel;

    // ── TextAreas opcionais ──────────────────────────────────────────
    @FXML private TextArea observationsArea;

    // ── Estado interno ───────────────────────────────────────────────
    private ObservableList<ItemPedido> itensPedido = FXCollections.observableArrayList();
    private Pedido pedidoAtual;
    private Scene mainScene;
    private final DecimalFormat df = new DecimalFormat("0.00");

    // ── Inicialização ─────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        configurarTabela();
        inicializarPedido();
        carregarVendedores();
        configurarListeners();
        configurarAtalhosTeclado();
        configurarMenuContextoTabela();
        configurarPermissoes();
    }

    // ─────────────────────────────────────────────────────────────────
    // CONFIGURAÇÃO DE UI
    // ─────────────────────────────────────────────────────────────────

    private void configurarTabela() {
        colProduto.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getProduto() != null
                ? data.getValue().getProduto().getNome() : ""));

        colCodigo.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getProduto() != null
                ? data.getValue().getProduto().getCodigo() : ""));

        colQtd.setCellValueFactory(new PropertyValueFactory<>("quantidade"));

        colPreco.setCellValueFactory(data ->
            new SimpleStringProperty("R$ " + df.format(data.getValue().getValorUnitario())));

        colTotal.setCellValueFactory(data ->
            new SimpleStringProperty("R$ " + df.format(data.getValue().getValorTotal())));

        pedidoTable.setItems(itensPedido);

        // Coluna de remoção de item
        TableColumn<ItemPedido, Void> colRemover = new TableColumn<>("Remover");
        colRemover.setPrefWidth(70);
        colRemover.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("✕");
            {
                btn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px;");
                btn.setOnAction(e -> {
                    ItemPedido item = getTableView().getItems().get(getIndex());
                    removerItem(item);
                });
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : btn);
            }
        });
        pedidoTable.getColumns().add(colRemover);
    }

    private void configurarMenuContextoTabela() {
        ContextMenu menu = new ContextMenu();
        MenuItem itemRemover = new MenuItem("Remover item");
        itemRemover.setOnAction(e -> {
            ItemPedido sel = pedidoTable.getSelectionModel().getSelectedItem();
            if (sel != null) removerItem(sel);
        });
        MenuItem itemEditar = new MenuItem("Editar quantidade");
        itemEditar.setOnAction(e -> {
            ItemPedido sel = pedidoTable.getSelectionModel().getSelectedItem();
            if (sel != null) editarQuantidadeItem(sel);
        });
        menu.getItems().addAll(itemEditar, new SeparatorMenuItem(), itemRemover);
        pedidoTable.setContextMenu(menu);
    }

    private void configurarListeners() {
        quantityField.textProperty().addListener((obs, o, n) -> calcularValorTotal());
        unitValueField.textProperty().addListener((obs, o, n) -> calcularValorTotal());

        // Enter no campo de produto busca o produto
        productField.setOnAction(e -> buscarProdutoPorCodigo());
    }

    private void configurarAtalhosTeclado() {
        Platform.runLater(() -> {
            Scene scene = salvarButton.getScene();
            if (scene == null) return;
            scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE) {
                    cancelarPedido();
                    event.consume();
                } else if (event.getCode() == KeyCode.F2) {
                    salvarPedido();
                    event.consume();
                } else if (event.getCode() == KeyCode.ENTER && event.getSource() != productField) {
                    incluirItemPedido();
                    event.consume();
                }
            });
        });
    }

    // ─────────────────────────────────────────────────────────────────
    // INICIALIZAÇÃO E RESET
    // ─────────────────────────────────────────────────────────────────

    private void inicializarPedido() {
        pedidoAtual = new Pedido();
        pedidoAtual.setDataPedido(LocalDateTime.now());
        pedidoAtual.setStatus("ABERTO");
        pedidoAtual.setValorTotal(BigDecimal.ZERO);
        pedidoAtual.setItens(new ArrayList<>());

        itensPedido.clear();
        if (clientField != null) clientField.clear();
        if (productField != null) { productField.clear(); productField.requestFocus(); }
        if (quantityField != null) quantityField.setText("1");
        if (unitValueField != null) unitValueField.setText("0,00");
        if (totalValueField != null) totalValueField.setText("0,00");
        if (observationsArea != null) observationsArea.clear();

        atualizarTotais();
    }

    private void carregarVendedores() {
        try {
            UsuarioDAO dao = UsuarioDAO.getInstance();
            List<Usuario> vendedores = dao.findByPerfil("VENDEDOR");
            // Adicionar também admins como opção de vendedor
            List<Usuario> admins = dao.findByPerfil("ADMIN");
            vendedores.addAll(admins);

            ObservableList<String> nomes = FXCollections.observableArrayList();
            for (Usuario v : vendedores) nomes.add(v.getNome());

            sellerComboBox.setItems(nomes);
            if (!nomes.isEmpty()) sellerComboBox.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            LogUtil.error(MainController.class, "Erro ao carregar vendedores", e);
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // BUSCA DE PRODUTO
    // ─────────────────────────────────────────────────────────────────

    @FXML
    private void buscarProdutoPorCodigo() {
        String termo = productField.getText().trim();
        if (termo.isEmpty()) return;

        try {
            ProdutoDAO dao = ProdutoDAO.getInstance();
            Produto produto = dao.findByCodigo(termo);

            if (produto == null) {
                List<Produto> lista = dao.findByNome(termo);
                if (lista.size() == 1) {
                    produto = lista.get(0);
                } else if (lista.size() > 1) {
                    produto = selecionarProdutoDaLista(lista);
                }
            }

            if (produto != null) {
                preencherCamposProduto(produto);
            }
        } catch (SQLException e) {
            AlertUtil.showError("Erro", "Erro ao buscar produto: " + e.getMessage());
        }
    }

    private Produto selecionarProdutoDaLista(List<Produto> lista) {
        ChoiceDialog<Produto> dialog = new ChoiceDialog<>(lista.get(0), lista);
        dialog.setTitle("Selecionar Produto");
        dialog.setHeaderText("Múltiplos produtos encontrados");
        dialog.setContentText("Selecione:");
        Optional<Produto> result = dialog.showAndWait();
        return result.orElse(null);
    }

    private void preencherCamposProduto(Produto p) {
        productField.setText(p.getNome());
        unitValueField.setText(df.format(p.getPreco()));
        if (quantityField.getText().isEmpty()) quantityField.setText("1");
        calcularValorTotal();
        quantityField.requestFocus();
        quantityField.selectAll();
    }

    // ─────────────────────────────────────────────────────────────────
    // INCLUIR / REMOVER ITENS
    // ─────────────────────────────────────────────────────────────────

    @FXML
    private void incluirItemPedido() {
        String nomeProduto = productField.getText().trim();
        String qtdStr = quantityField.getText().trim();
        String valorStr = unitValueField.getText().trim().replace(",", ".");

        if (nomeProduto.isEmpty()) {
            AlertUtil.showWarning("Campo obrigatório", "Informe o nome ou código do produto.");
            productField.requestFocus();
            return;
        }

        int quantidade;
        BigDecimal valorUnitario;
        try {
            quantidade = Integer.parseInt(qtdStr);
            if (quantidade <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Quantidade inválida", "Informe uma quantidade inteira maior que zero.");
            quantityField.requestFocus();
            return;
        }
        try {
            valorUnitario = new BigDecimal(valorStr);
            if (valorUnitario.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Valor inválido", "Informe um valor unitário válido.");
            unitValueField.requestFocus();
            return;
        }

        // Buscar produto no banco
        final Produto produto;
        try {
            ProdutoDAO dao = ProdutoDAO.getInstance();
            Produto encontrado = dao.findByCodigo(nomeProduto);
            if (encontrado == null) {
                List<Produto> lista = dao.findByNome(nomeProduto);
                encontrado = lista.isEmpty() ? null : lista.get(0);
            }
            produto = encontrado;
        } catch (SQLException e) {
            AlertUtil.showError("Erro", "Erro ao buscar produto: " + e.getMessage());
            return;
        }

        if (produto == null) {
            AlertUtil.showWarning("Produto não encontrado",
                "O produto '" + nomeProduto + "' não foi encontrado. Busque pelo código ou nome exato.");
            return;
        }

        if (!produto.isAtivo()) {
            AlertUtil.showWarning("Produto inativo", "Este produto está inativo e não pode ser vendido.");
            return;
        }

        // Verificar estoque
        int totalJaNoCarrinho = itensPedido.stream()
            .filter(i -> i.getProduto().getId().equals(produto.getId()))
            .mapToInt(ItemPedido::getQuantidade).sum();

        if (produto.getEstoqueAtual() < totalJaNoCarrinho + quantidade) {
            AlertUtil.showWarning("Estoque insuficiente",
                String.format("Estoque disponível: %d | No carrinho: %d | Solicitado: %d",
                    produto.getEstoqueAtual(), totalJaNoCarrinho, quantidade));
            return;
        }

        // Verificar se produto já está no pedido — somar quantidade
        for (ItemPedido item : itensPedido) {
            if (item.getProduto().getId().equals(produto.getId())) {
                item.setQuantidade(item.getQuantidade() + quantidade);
                item.setValorTotal(item.getValorUnitario().multiply(BigDecimal.valueOf(item.getQuantidade())));
                pedidoTable.refresh();
                atualizarTotais();
                limparCamposProduto();
                return;
            }
        }

        // Novo item
        ItemPedido item = new ItemPedido();
        item.setProduto(produto);
        item.setQuantidade(quantidade);
        item.setValorUnitario(valorUnitario);
        item.setValorTotal(valorUnitario.multiply(BigDecimal.valueOf(quantidade)));

        itensPedido.add(item);
        pedidoAtual.getItens().add(item);
        atualizarTotais();
        limparCamposProduto();
    }

    private void removerItem(ItemPedido item) {
        itensPedido.remove(item);
        pedidoAtual.getItens().remove(item);
        atualizarTotais();
    }

    private void editarQuantidadeItem(ItemPedido item) {
        TextInputDialog dialog = new TextInputDialog(String.valueOf(item.getQuantidade()));
        dialog.setTitle("Editar Quantidade");
        dialog.setHeaderText("Produto: " + item.getProduto().getNome());
        dialog.setContentText("Nova quantidade:");
        Optional<String> result = dialog.showAndWait();
        result.ifPresent(s -> {
            try {
                int novaQtd = Integer.parseInt(s.trim());
                if (novaQtd <= 0) { removerItem(item); return; }
                item.setQuantidade(novaQtd);
                item.setValorTotal(item.getValorUnitario().multiply(BigDecimal.valueOf(novaQtd)));
                pedidoTable.refresh();
                atualizarTotais();
            } catch (NumberFormatException e) {
                AlertUtil.showWarning("Valor inválido", "Informe um número inteiro.");
            }
        });
    }

    private void limparCamposProduto() {
        productField.clear();
        quantityField.setText("1");
        unitValueField.setText("0,00");
        totalValueField.setText("0,00");
        productField.requestFocus();
    }

    // ─────────────────────────────────────────────────────────────────
    // TOTAIS
    // ─────────────────────────────────────────────────────────────────

    private void calcularValorTotal() {
        try {
            int qtd = quantityField.getText().isEmpty() ? 1 : Integer.parseInt(quantityField.getText());
            String vs = unitValueField.getText().replace(",", ".");
            BigDecimal unit = vs.isEmpty() ? BigDecimal.ZERO : new BigDecimal(vs);
            totalValueField.setText(df.format(unit.multiply(BigDecimal.valueOf(qtd))));
        } catch (NumberFormatException e) {
            totalValueField.setText("0,00");
        }
    }

    private void atualizarTotais() {
        BigDecimal subtotal = itensPedido.stream()
            .map(ItemPedido::getValorTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (subtotalLabel != null) subtotalLabel.setText(df.format(subtotal));
        if (receivedLabel != null) receivedLabel.setText("0,00");
        if (remainingLabel != null) remainingLabel.setText(df.format(subtotal));
        if (changeLabel != null) changeLabel.setText("0,00");
    }

    // ─────────────────────────────────────────────────────────────────
    // SALVAR / PAGAMENTO / CANCELAR
    // ─────────────────────────────────────────────────────────────────

    @FXML
    private void salvarPedido() {
        if (itensPedido.isEmpty()) {
            AlertUtil.showWarning("Pedido vazio", "Adicione pelo menos um item antes de salvar.");
            return;
        }
        abrirTelaPagamento();
    }

    @FXML
    private void abrirTelaPagamento() {
        if (itensPedido.isEmpty()) {
            AlertUtil.showWarning("Pedido vazio", "Adicione itens ao pedido primeiro.");
            return;
        }

        BigDecimal total = itensPedido.stream()
            .map(ItemPedido::getValorTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ── Diálogo de pagamento ─────────────────────────────────────
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Finalizar Venda");
        dialog.setHeaderText("Total da venda: R$ " + df.format(total));
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(salvarButton.getScene().getWindow());

        // Campos do diálogo
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20));

        ComboBox<String> cbPagamento = new ComboBox<>(FXCollections.observableArrayList(
            "DINHEIRO", "CARTAO_DEBITO", "CARTAO_CREDITO", "PIX", "BOLETO", "CHEQUE"));
        cbPagamento.getSelectionModel().selectFirst();

        TextField tfDesconto = new TextField("0,00");
        TextField tfValorPago = new TextField(df.format(total));
        Label lblTroco = new Label("R$ 0,00");
        lblTroco.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2ecc71;");

        // Calcular troco ao digitar
        Runnable calcTroco = () -> {
            try {
                BigDecimal desc = new BigDecimal(tfDesconto.getText().replace(",", "."));
                BigDecimal pago = new BigDecimal(tfValorPago.getText().replace(",", "."));
                BigDecimal totalComDesc = total.subtract(desc);
                BigDecimal troco = pago.subtract(totalComDesc);
                lblTroco.setText("R$ " + df.format(troco.max(BigDecimal.ZERO)));
                lblTroco.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: "
                    + (troco.compareTo(BigDecimal.ZERO) >= 0 ? "#2ecc71;" : "#e74c3c;"));
            } catch (NumberFormatException ignored) {}
        };
        tfDesconto.textProperty().addListener((o, ov, nv) -> calcTroco.run());
        tfValorPago.textProperty().addListener((o, ov, nv) -> calcTroco.run());
        cbPagamento.setOnAction(e -> {
            if (!"DINHEIRO".equals(cbPagamento.getValue()))
                tfValorPago.setText(df.format(total));
        });

        grid.add(new Label("Forma de Pagamento:"), 0, 0); grid.add(cbPagamento, 1, 0);
        grid.add(new Label("Desconto (R$):"), 0, 1); grid.add(tfDesconto, 1, 1);
        grid.add(new Label("Valor Pago (R$):"), 0, 2); grid.add(tfValorPago, 1, 2);
        grid.add(new Label("Troco:"), 0, 3); grid.add(lblTroco, 1, 3);

        // Cliente e vendedor
        ComboBox<String> cbCliente = new ComboBox<>();
        cbCliente.setEditable(true);
        cbCliente.setPromptText("(opcional)");
        try {
            List<Cliente> clientes = ClienteDAO.getInstance().findAll();
            ObservableList<String> nomes = FXCollections.observableArrayList();
            for (Cliente c : clientes) nomes.add(c.getNome());
            cbCliente.setItems(nomes);
        } catch (SQLException ignored) {}
        if (clientField != null && !clientField.getText().isEmpty())
            cbCliente.setValue(clientField.getText());

        grid.add(new Label("Cliente:"), 0, 4); grid.add(cbCliente, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(
            new ButtonType("Finalizar Venda", ButtonBar.ButtonData.OK_DONE),
            ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(420);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().getButtonData() != ButtonBar.ButtonData.OK_DONE) return;

        // ── Processar pagamento ──────────────────────────────────────
        BigDecimal desconto, valorPago;
        try {
            desconto = new BigDecimal(tfDesconto.getText().replace(",", "."));
            valorPago = new BigDecimal(tfValorPago.getText().replace(",", "."));
        } catch (NumberFormatException e) {
            AlertUtil.showError("Valor inválido", "Verifique os valores de desconto e pagamento.");
            return;
        }

        BigDecimal totalFinal = total.subtract(desconto);
        if (valorPago.compareTo(totalFinal) < 0 && "DINHEIRO".equals(cbPagamento.getValue())) {
            AlertUtil.showWarning("Pagamento insuficiente",
                String.format("Total: R$ %s | Pago: R$ %s", df.format(totalFinal), df.format(valorPago)));
            return;
        }

        BigDecimal troco = valorPago.subtract(totalFinal).max(BigDecimal.ZERO);

        // ── Definir vendedor ─────────────────────────────────────────
        String nomeVendedor = sellerComboBox.getSelectionModel().getSelectedItem();
        if (nomeVendedor == null || nomeVendedor.isEmpty()) {
            AlertUtil.showWarning("Vendedor obrigatório", "Selecione um vendedor para prosseguir.");
            return;
        }

        finalizarVenda(cbPagamento.getValue(), desconto, valorPago, troco, totalFinal,
                       cbCliente.getValue(), nomeVendedor);
    }

    private void finalizarVenda(String formaPagamento, BigDecimal desconto, BigDecimal valorPago,
                                BigDecimal troco, BigDecimal total, String nomeCliente, String nomeVendedor) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            // 1. Resolver vendedor
            Usuario vendedor = resolverVendedor(nomeVendedor);
            if (vendedor == null) {
                AlertUtil.showError("Vendedor", "Vendedor '" + nomeVendedor + "' não encontrado.");
                conn.rollback();
                return;
            }

            // 2. Resolver cliente (opcional)
            Cliente cliente = null;
            if (nomeCliente != null && !nomeCliente.trim().isEmpty()) {
                cliente = resolverCliente(nomeCliente.trim());
            }

            // 3. Verificar/baixar estoque atomicamente
            ProdutoDAO produtoDAO = ProdutoDAO.getInstance();
            for (ItemPedido item : itensPedido) {
                Produto p = produtoDAO.findById(item.getProduto().getId(), conn);
                if (p == null || p.getEstoqueAtual() < item.getQuantidade()) {
                    AlertUtil.showError("Estoque",
                        "Estoque insuficiente para '" + item.getProduto().getNome() + "'. Venda cancelada.");
                    conn.rollback();
                    return;
                }
                p.setEstoqueAtual(p.getEstoqueAtual() - item.getQuantidade());
                produtoDAO.update(p, conn);
            }

            // 4. Criar pedido
            pedidoAtual.setCliente(cliente);
            pedidoAtual.setUsuario(vendedor);
            pedidoAtual.setVendedor(vendedor);
            pedidoAtual.setVendedorId(vendedor.getId().longValue());
            pedidoAtual.setValorTotal(total);
            pedidoAtual.setStatus("FINALIZADO");
            pedidoAtual.setDataPedido(LocalDateTime.now());
            pedidoAtual.setItens(new ArrayList<>(itensPedido));

            Pedido pedidoSalvo = PedidoDAO.getInstance().create(pedidoAtual, conn);

            // 5. Salvar itens do pedido
            for (ItemPedido item : itensPedido) {
                item.setPedido(pedidoSalvo);
                ItemPedidoDAO.getInstance().create(item, conn);
            }

            // 6. Criar venda
            Venda venda = new Venda();
            venda.setPedido(pedidoSalvo);
            venda.setCliente(cliente);
            venda.setUsuario(vendedor);
            venda.setVendedor(vendedor);
            venda.setDataVenda(LocalDateTime.now());
            venda.setValorTotal(total);
            venda.setValorDesconto(desconto);
            venda.setValorPago(valorPago);
            venda.setTroco(troco);
            venda.setFormaPagamento(formaPagamento);
            venda.setStatus("FINALIZADA");
            if (observationsArea != null) venda.setObservacao(observationsArea.getText());

            VendaDAO.getInstance().create(venda);

            conn.commit();

            // 7. Sucesso — mostrar resumo
            String msg = String.format(
                "✅ Venda finalizada com sucesso!\n\nTotal: R$ %s\nDesconto: R$ %s\nPago: R$ %s\nTroco: R$ %s\nForma: %s",
                df.format(total), df.format(desconto), df.format(valorPago),
                df.format(troco), formaPagamento);

            Alert ok = new Alert(Alert.AlertType.INFORMATION);
            ok.setTitle("Venda Finalizada");
            ok.setHeaderText(null);
            ok.setContentText(msg);
            ok.showAndWait();

            inicializarPedido();

        } catch (SQLException e) {
            LogUtil.error(MainController.class, "Erro ao finalizar venda", e);
            if (conn != null) { try { conn.rollback(); } catch (SQLException ignored) {} }
            AlertUtil.showError("Erro ao finalizar venda", e.getMessage());
        }
    }

    private Usuario resolverVendedor(String nome) throws SQLException {
        UsuarioDAO dao = UsuarioDAO.getInstance();
        Usuario u = dao.findByLogin(nome);
        if (u == null) u = dao.findByNome(nome);
        return u;
    }

    private Cliente resolverCliente(String nome) throws SQLException {
        ClienteDAO dao = ClienteDAO.getInstance();
        Cliente c = dao.findByNome(nome);
        if (c == null) {
            boolean criar = AlertUtil.showConfirmation("Cliente não encontrado",
                "Cliente '" + nome + "' não cadastrado. Deseja cadastrá-lo agora?");
            if (criar) {
                c = new Cliente();
                c.setNome(nome);
                c.setAtivo(true);
                c.setData(LocalDateTime.now());
                try { c = dao.create(c); } catch (CpfCnpjDuplicadoException ex) { c = null; }
            }
        }
        return c;
    }

    @FXML
    private void cancelarPedido() {
        if (itensPedido.isEmpty()) { inicializarPedido(); return; }
        if (AlertUtil.showConfirmation("Cancelar pedido",
                "Deseja cancelar este pedido? Todos os itens serão removidos.")) {
            inicializarPedido();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // NAVEGAÇÃO
    // ─────────────────────────────────────────────────────────────────

    public void setMainScene(Scene scene) { this.mainScene = scene; }

    private Stage getStage() { return (Stage) salvarButton.getScene().getWindow(); }

    private void trocarTela(String fxml, String titulo) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/pdv/gui/views/" + fxml));
            Parent root = loader.load();
            Stage stage = getStage();
            if (mainScene == null) mainScene = stage.getScene();

            // Injetar referência de retorno se o controller suportar
            Object ctrl = loader.getController();
            if (ctrl instanceof ProdutosController pc)
                pc.setStage(stage, mainScene);
            else if (ctrl instanceof ClienteController cc)
                cc.setStage(stage, mainScene);
            else if (ctrl instanceof DashboardController dc)
                dc.setMainScene(mainScene);
            else if (ctrl instanceof ReportsController rc)
                rc.setMainScene(mainScene);
            else if (ctrl instanceof UsuariosController uc)
                uc.setCenaAnterior(mainScene);

            double w = stage.getWidth(), h = stage.getHeight();
            boolean max = stage.isMaximized();
            stage.setScene(new Scene(root, w, h));
            stage.setTitle("PDV - " + titulo);
            stage.setMaximized(max);
        } catch (IOException e) {
            LogUtil.error(MainController.class, "Erro ao abrir tela " + fxml, e);
            AlertUtil.showError("Erro ao abrir tela", e.getMessage());
        }
    }

    @FXML public void selecionarAbaProdutos() { trocarTela("ProdutosView.fxml", "Produtos"); }
    @FXML public void selecionarAbaCliente() { trocarTela("ClientesView.fxml", "Clientes"); }
    @FXML public void abrirTelaProdutos() { trocarTela("ProdutosView.fxml", "Produtos"); }
    @FXML public void abrirTelaClientes() { trocarTela("ClientesView.fxml", "Clientes"); }
    @FXML public void abrirTelaRelatorios() { trocarTela("ReportsView.fxml", "Relatórios"); }
    @FXML public void abrirTelaUsuarios() { trocarTela("UsuariosView.fxml", "Usuários"); }
    @FXML public void abrirTelaDashboard() { trocarTela("DashboardView.fxml", "Dashboard"); }
    @FXML public void abrirTelaEntradaProduto() { trocarTela("EntradaProdutoView.fxml", "Entrada de Produto"); }

    public void selecionarProduto(Produto produto) {
        if (produto != null) preencherCamposProduto(produto);
    }

    // ─────────────────────────────────────────────────────────────────
    // PERMISSÕES E SESSÃO
    // ─────────────────────────────────────────────────────────────────

    private void configurarPermissoes() {
        // Exibir usuário logado
        if (usuarioLabel != null && Sessao.getUsuario() != null) {
            usuarioLabel.setText("👤 " + Sessao.getUsuario().getNome()
                + "  |  " + Sessao.getPerfilLabel());
        }

        // OPERADOR: sem acesso a Produtos, Clientes, Relatórios
        if (!Sessao.isGerente()) {
            if (btnProdutos  != null) btnProdutos.setVisible(false);
            if (btnRelatorios != null) btnRelatorios.setVisible(false);
        }

        // Somente ADMIN vê Relatórios e Usuários
        if (!Sessao.isAdmin()) {
            if (btnRelatorios != null) btnRelatorios.setVisible(false);
            if (btnUsuarios   != null) btnUsuarios.setVisible(false);
        }
    }

    @FXML
    public void fazerLogout() {
        boolean confirm = AlertUtil.showConfirmation(
            "Logout", "Deseja realmente sair do sistema?");
        if (!confirm) return;

        Sessao.encerrar();
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                getClass().getResource("/br/com/pdv/gui/views/LoginView.fxml"));
            javafx.scene.Parent root = loader.load();
            Stage stage = (Stage) salvarButton.getScene().getWindow();
            stage.setScene(new javafx.scene.Scene(root, 480, 520));
            stage.setMaximized(false);
            stage.setTitle("PDV - Login");
            stage.setWidth(480);
            stage.setHeight(520);
        } catch (Exception e) {
            LogUtil.error(getClass(), "Erro ao fazer logout: " + e.getMessage(), e);
        }
    }


    private BigDecimal parseDecimal(String text) {
        if (text == null || text.trim().isEmpty()) return BigDecimal.ZERO;
        try {
            String c = text.trim().replace("R$","").replace(" ","")
                .replaceAll("\\.(\\d{3})","$1").replace(",",".");
            return new BigDecimal(c);
        } catch (NumberFormatException e) { return BigDecimal.ZERO; }
    }

}
