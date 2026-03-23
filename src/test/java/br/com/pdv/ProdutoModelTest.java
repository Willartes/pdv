package br.com.pdv;

import br.com.pdv.model.Produto;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários puros do model Produto (sem banco).
 */
class ProdutoModelTest {

    @Test
    @DisplayName("Produto inicializado com valores padrão corretos")
    void deveInicializarComValoresPadrao() {
        Produto p = new Produto();
        assertTrue(p.isAtivo(), "Produto novo deve estar ativo");
        assertEquals("UN", p.getUnidade(), "Unidade padrão deve ser UN");
        assertEquals(0, p.getEstoqueAtual(), "Estoque inicial deve ser 0");
        assertNotNull(p.getDataCadastro(), "Data de cadastro não deve ser nula");
    }

    @Test
    @DisplayName("atualizarEstoque ENTRADA aumenta estoque corretamente")
    void deveAumentarEstoqueNaEntrada() {
        Produto p = new Produto();
        p.setEstoqueAtual(10);
        p.atualizarEstoque(5, "ENTRADA");
        assertEquals(15, p.getEstoqueAtual());
    }

    @Test
    @DisplayName("atualizarEstoque SAIDA diminui estoque corretamente")
    void deveDiminuirEstoqueNaSaida() {
        Produto p = new Produto();
        p.setEstoqueAtual(10);
        p.atualizarEstoque(3, "SAIDA");
        assertEquals(7, p.getEstoqueAtual());
    }

    @Test
    @DisplayName("atualizarEstoque SAIDA lança exceção quando estoque insuficiente")
    void deveLancarExcecaoEstoqueInsuficiente() {
        Produto p = new Produto();
        p.setEstoqueAtual(2);
        assertThrows(IllegalArgumentException.class,
            () -> p.atualizarEstoque(5, "SAIDA"),
            "Deve lançar exceção para estoque insuficiente");
    }

    @Test
    @DisplayName("atualizarEstoque lança exceção para quantidade zero")
    void deveLancarExcecaoParaQuantidadeZero() {
        Produto p = new Produto();
        p.setEstoqueAtual(10);
        assertThrows(IllegalArgumentException.class,
            () -> p.atualizarEstoque(0, "ENTRADA"));
    }

    @Test
    @DisplayName("atualizarEstoque lança exceção para tipo inválido")
    void deveLancarExcecaoParaTipoInvalido() {
        Produto p = new Produto();
        p.setEstoqueAtual(10);
        assertThrows(IllegalArgumentException.class,
            () -> p.atualizarEstoque(1, "INVALIDO"));
    }

    @Test
    @DisplayName("toString retorna nome do produto")
    void toStringDeveRetornarNome() {
        Produto p = new Produto();
        p.setNome("Arroz 5kg");
        assertEquals("Arroz 5kg", p.toString());
    }

    @Test
    @DisplayName("equals compara por ID")
    void equalsPorId() {
        Produto p1 = new Produto(); p1.setId(1);
        Produto p2 = new Produto(); p2.setId(1);
        Produto p3 = new Produto(); p3.setId(2);

        assertEquals(p1, p2);
        assertNotEquals(p1, p3);
    }

    @Test
    @DisplayName("Produto com preço null não deve aceitar no BigDecimal ops")
    void produtoComPrecoNaoPodeSerNulo() {
        Produto p = new Produto();
        // Preço padrão deve ser ZERO, não null
        assertNotNull(p.getPreco());
        assertEquals(BigDecimal.ZERO, p.getPreco());
    }
}
