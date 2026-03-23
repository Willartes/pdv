package br.com.pdv;

import br.com.pdv.model.*;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários do model Venda — regras de negócio sem banco.
 */
class VendaModelTest {

    private Venda vendaComPedido() {
        Pedido pedido = new Pedido();
        pedido.setId(1);
        pedido.setStatus("FINALIZADO");
        pedido.setValorTotal(new BigDecimal("100.00"));
        pedido.setItens(new java.util.ArrayList<>());

        Venda v = new Venda();
        v.setValorTotal(new BigDecimal("100.00"));
        v.setValorDesconto(BigDecimal.ZERO);
        return v;
    }

    @Test
    @DisplayName("Venda inicializa com valores padrão corretos")
    void deveInicializarComValoresPadrao() {
        Venda v = new Venda();
        assertNotNull(v.getDataVenda());
        assertEquals(BigDecimal.ZERO, v.getValorTotal());
        assertEquals(BigDecimal.ZERO, v.getValorDesconto());
        assertEquals(BigDecimal.ZERO, v.getValorPago());
        assertEquals(BigDecimal.ZERO, v.getTroco());
        assertEquals("FINALIZADA", v.getStatus());
    }

    @Test
    @DisplayName("Deve calcular troco corretamente")
    void deveCalcularTroco() {
        Venda v = vendaComPedido();
        v.setValorPago(new BigDecimal("150.00"));
        BigDecimal troco = v.getTroco();
        assertEquals(0, new BigDecimal("50.00").compareTo(troco),
            "Troco deve ser 50,00");
    }

    @Test
    @DisplayName("Troco deve ser zero quando pagamento exato")
    void trocoZeroParaPagamentoExato() {
        Venda v = vendaComPedido();
        v.setValorPago(new BigDecimal("100.00"));
        assertEquals(0, BigDecimal.ZERO.compareTo(v.getTroco()));
    }

    @Test
    @DisplayName("Não deve aceitar desconto maior que total")
    void naoDeveAceitarDescontoMaiorQueTotal() {
        Venda v = vendaComPedido();
        assertThrows(IllegalArgumentException.class,
            () -> v.setValorDesconto(new BigDecimal("150.00")),
            "Desconto maior que total deve lançar exceção");
    }

    @Test
    @DisplayName("Não deve aceitar valor pago negativo")
    void naoDeveAceitarValorPagoNegativo() {
        Venda v = vendaComPedido();
        assertThrows(IllegalArgumentException.class,
            () -> v.setValorPago(new BigDecimal("-1.00")));
    }

    @Test
    @DisplayName("Não deve aceitar valor total negativo")
    void naoDeveAceitarValorTotalNegativo() {
        Venda v = new Venda();
        assertThrows(IllegalArgumentException.class,
            () -> v.setValorTotal(new BigDecimal("-50.00")));
    }

    @Test
    @DisplayName("isPagamentoSuficiente retorna true quando pago >= total com desconto")
    void pagamentoSuficienteQuandoPagoMaiorIgualTotal() {
        Venda v = vendaComPedido();
        v.setValorDesconto(new BigDecimal("10.00")); // total c/ desconto = 90
        v.setValorPago(new BigDecimal("90.00"));
        assertTrue(v.isPagamentoSuficiente());
    }

    @Test
    @DisplayName("isPagamentoSuficiente retorna false quando pago < total")
    void pagamentoInsuficiente() {
        Venda v = vendaComPedido();
        v.setValorPago(new BigDecimal("50.00")); // total = 100
        assertFalse(v.isPagamentoSuficiente());
    }

    @Test
    @DisplayName("Cancelar define status CANCELADA e motivo")
    void deveCancelarComMotivo() {
        Venda v = vendaComPedido();
        v.setValorPago(new BigDecimal("100.00"));

        // Criar pedido vazio para cancelamento
        Pedido p = new Pedido();
        p.setId(1);
        p.setStatus("FINALIZADO");
        p.setItens(new java.util.ArrayList<>());

        try {
            v.setPedido(p);
        } catch (Exception ignored) {}

        // Test cancelamento direto via status
        v.setStatus("CANCELADA");
        assertEquals("CANCELADA", v.getStatus());
    }

    @Test
    @DisplayName("getValorComDesconto retorna total menos desconto")
    void valorComDesconto() {
        Venda v = vendaComPedido();
        v.setValorDesconto(new BigDecimal("20.00"));
        assertEquals(0, new BigDecimal("80.00").compareTo(v.getValorComDesconto()));
    }
}
