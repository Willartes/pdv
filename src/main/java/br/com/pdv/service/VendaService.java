package br.com.pdv.service;

import br.com.pdv.dao.*;
import br.com.pdv.model.*;
import br.com.pdv.util.DatabaseConnection;
import br.com.pdv.util.LogUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Serviço de Venda — encapsula toda a lógica de negócio da finalização de venda.
 * Garante atomicidade: estoque + pedido + itens + venda em uma única transação.
 */
public class VendaService {

    private static VendaService instance;
    private VendaService() {}

    public static synchronized VendaService getInstance() {
        if (instance == null) instance = new VendaService();
        return instance;
    }

    public Venda finalizarVenda(List<ItemPedido> itens, Cliente cliente, Usuario vendedor,
            String formaPagamento, BigDecimal desconto, BigDecimal valorPago,
            String observacao) throws VendaException, SQLException {

        if (itens == null || itens.isEmpty())
            throw new VendaException("A venda deve ter pelo menos um item.");
        if (vendedor == null)
            throw new VendaException("Vendedor e obrigatorio.");
        if (formaPagamento == null || formaPagamento.isBlank())
            throw new VendaException("Forma de pagamento e obrigatoria.");

        BigDecimal sub = itens.stream().map(ItemPedido::getValorTotal)
                              .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal desc = desconto != null ? desconto : BigDecimal.ZERO;
        BigDecimal total = sub.subtract(desc);

        if (total.compareTo(BigDecimal.ZERO) < 0)
            throw new VendaException("Desconto nao pode ser maior que o total.");
        if ("DINHEIRO".equals(formaPagamento) && valorPago.compareTo(total) < 0)
            throw new VendaException(String.format(
                "Valor pago insuficiente. Total: R$ %.2f | Pago: R$ %.2f", total, valorPago));

        BigDecimal troco = valorPago.subtract(total).max(BigDecimal.ZERO);
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try {
            conn.setAutoCommit(false);

            ProdutoDAO produtoDAO = ProdutoDAO.getInstance();
            for (ItemPedido item : itens) {
                Produto p = produtoDAO.findById(item.getProduto().getId(), conn);
                if (p == null)
                    throw new VendaException("Produto nao encontrado: " + item.getProduto().getNome());
                if (p.getEstoqueAtual() < item.getQuantidade())
                    throw new VendaException("Estoque insuficiente: " + p.getNome() +
                        " (disponivel=" + p.getEstoqueAtual() + ", pedido=" + item.getQuantidade() + ")");
                p.setEstoqueAtual(p.getEstoqueAtual() - item.getQuantidade());
                produtoDAO.update(p, conn);
            }

            Pedido pedido = new Pedido();
            pedido.setCliente(cliente);
            pedido.setUsuario(vendedor);
            pedido.setVendedor(vendedor);
            pedido.setVendedorId(vendedor.getId() != null ? vendedor.getId().longValue() : null);
            pedido.setDataPedido(LocalDateTime.now());
            pedido.setValorTotal(total);
            pedido.setStatus("FINALIZADO");
            pedido.setItens(itens);

            Pedido pedidoSalvo = PedidoDAO.getInstance().create(pedido, conn);
            for (ItemPedido item : itens) {
                item.setPedido(pedidoSalvo);
                ItemPedidoDAO.getInstance().create(item, conn);
            }

            Venda venda = new Venda();
            venda.setPedido(pedidoSalvo);
            venda.setCliente(cliente);
            venda.setUsuario(vendedor);
            venda.setVendedor(vendedor);
            venda.setDataVenda(LocalDateTime.now());
            venda.setValorTotal(total);
            venda.setValorDesconto(desc);
            venda.setValorPago(valorPago);
            venda.setTroco(troco);
            venda.setFormaPagamento(formaPagamento);
            venda.setStatus("FINALIZADA");
            venda.setObservacao(observacao);

            Venda vendaSalva = VendaDAO.getInstance().create(venda);
            conn.commit();
            LogUtil.info(VendaService.class, "Venda ID " + vendaSalva.getId() + " finalizada.");
            return vendaSalva;

        } catch (VendaException e) {
            try { conn.rollback(); } catch (Exception ignored) {}
            throw e;
        } catch (SQLException e) {
            try { conn.rollback(); } catch (Exception ignored) {}
            LogUtil.error(VendaService.class, "Erro SQL ao finalizar venda", e);
            throw e;
        } finally {
            try { conn.setAutoCommit(true); } catch (Exception ignored) {}
        }
    }

    public static class VendaException extends Exception {
        public VendaException(String msg) { super(msg); }
    }
}
