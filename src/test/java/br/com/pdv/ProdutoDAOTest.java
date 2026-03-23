package br.com.pdv;

import br.com.pdv.dao.ProdutoDAO;
import br.com.pdv.model.Produto;
import br.com.pdv.util.DatabaseConnection;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários de ProdutoDAO com banco SQLite em memória.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProdutoDAOTest {

    private static ProdutoDAO dao;

    @BeforeAll
    static void setUp() throws Exception {
        // Garante schema inicializado
        DatabaseConnection.getInstance();
        dao = ProdutoDAO.getInstance();
        // Limpa dados de teste anteriores
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DELETE FROM produtos WHERE codigo LIKE 'TEST-%'");
        }
    }

    private Produto criarProdutoTeste(String sufixo) {
        Produto p = new Produto();
        p.setNome("Produto Teste " + sufixo);
        p.setCodigo("TEST-" + sufixo);
        p.setDescricao("Descrição teste " + sufixo);
        p.setPreco(new BigDecimal("10.50"));
        p.setCusto(new BigDecimal("7.00"));
        p.setEstoqueAtual(100);
        p.setEstoqueMinimo(5);
        p.setUnidade("UN");
        p.setAtivo(true);
        return p;
    }

    @Test
    @Order(1)
    @DisplayName("Deve criar produto com sucesso")
    void deveCriarProduto() throws Exception {
        Produto p = criarProdutoTeste("001");
        Produto salvo = dao.create(p);

        assertNotNull(salvo.getId(), "ID deve ser gerado");
        assertTrue(salvo.getId() > 0, "ID deve ser positivo");
        assertEquals("Produto Teste 001", salvo.getNome());
        assertEquals("TEST-001", salvo.getCodigo());
    }

    @Test
    @Order(2)
    @DisplayName("Deve buscar produto por código")
    void deveBuscarPorCodigo() throws Exception {
        Produto p = criarProdutoTeste("002");
        dao.create(p);

        Produto encontrado = dao.findByCodigo("TEST-002");
        assertNotNull(encontrado, "Produto deve ser encontrado");
        assertEquals("TEST-002", encontrado.getCodigo());
        assertEquals(0, new BigDecimal("10.50").compareTo(encontrado.getPreco()));
    }

    @Test
    @Order(3)
    @DisplayName("Deve retornar null para código inexistente")
    void deveRetornarNullParaCodigoInexistente() throws Exception {
        Produto p = dao.findByCodigo("CODIGO-QUE-NAO-EXISTE-XYZ");
        assertNull(p, "Deve retornar null para produto não encontrado");
    }

    @Test
    @Order(4)
    @DisplayName("Deve buscar produto por nome (LIKE)")
    void deveBuscarPorNome() throws Exception {
        Produto p = criarProdutoTeste("003");
        dao.create(p);

        List<Produto> lista = dao.findByNome("Produto Teste 003");
        assertFalse(lista.isEmpty(), "Deve encontrar produtos por nome");
        assertTrue(lista.stream().anyMatch(pr -> "TEST-003".equals(pr.getCodigo())));
    }

    @Test
    @Order(5)
    @DisplayName("Deve atualizar produto")
    void deveAtualizarProduto() throws Exception {
        Produto p = criarProdutoTeste("004");
        Produto salvo = dao.create(p);

        salvo.setNome("Produto Atualizado 004");
        salvo.setPreco(new BigDecimal("25.99"));
        salvo.setEstoqueAtual(50);
        dao.update(salvo);

        Produto atualizado = dao.findByCodigo("TEST-004");
        assertNotNull(atualizado);
        assertEquals("Produto Atualizado 004", atualizado.getNome());
        assertEquals(0, new BigDecimal("25.99").compareTo(atualizado.getPreco()));
        assertEquals(50, atualizado.getEstoqueAtual());
    }

    @Test
    @Order(6)
    @DisplayName("Deve inativar produto (soft delete)")
    void deveInativarProduto() throws Exception {
        Produto p = criarProdutoTeste("005");
        Produto salvo = dao.create(p);

        dao.delete(salvo.getId());

        Produto inativado = dao.findById(salvo.getId());
        assertNotNull(inativado);
        assertFalse(inativado.isAtivo(), "Produto deve estar inativo após delete");
    }

    @Test
    @Order(7)
    @DisplayName("Deve listar todos os produtos")
    void deveListarTodos() throws Exception {
        List<Produto> todos = dao.findAll();
        assertNotNull(todos);
        // Deve haver pelo menos os que criamos
        assertTrue(todos.size() >= 1);
    }

    @Test
    @Order(8)
    @DisplayName("Deve listar apenas produtos ativos")
    void deveListarAtivos() throws Exception {
        List<Produto> ativos = dao.findAllAtivos();
        assertNotNull(ativos);
        assertTrue(ativos.stream().allMatch(Produto::isAtivo),
            "Todos os produtos da lista devem ser ativos");
    }

    @Test
    @Order(9)
    @DisplayName("Deve contar produtos ativos")
    void deveContarAtivos() throws Exception {
        int count = dao.contarProdutosAtivos();
        assertTrue(count >= 0);
    }

    @Test
    @Order(10)
    @DisplayName("Deve calcular total de itens em estoque")
    void deveCalcularTotalEstoque() throws Exception {
        int total = dao.calcularTotalItensEstoque();
        assertTrue(total >= 0);
    }

    @Test
    @Order(11)
    @DisplayName("Deve encontrar produtos com estoque baixo")
    void deveEncontrarEstoqueBaixo() throws Exception {
        // Criar produto com estoque abaixo do mínimo
        Produto p = criarProdutoTeste("LOW");
        p.setEstoqueAtual(0);
        p.setEstoqueMinimo(10);
        dao.create(p);

        List<Produto> baixoEstoque = dao.findWithLowStock();
        assertNotNull(baixoEstoque);
        assertTrue(baixoEstoque.stream().anyMatch(pr -> "TEST-LOW".equals(pr.getCodigo())),
            "Produto com estoque baixo deve aparecer na lista");
    }

    @Test
    @Order(12)
    @DisplayName("Deve rejeitar produto com preço negativo")
    void deveRejeitarPrecoNegativo() {
        Produto p = criarProdutoTeste("NEG");
        p.setPreco(new BigDecimal("-1.00"));
        // SQLite CHECK constraint deve rejeitar
        assertThrows(Exception.class, () -> dao.create(p),
            "Deve lançar exceção para preço negativo");
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DELETE FROM produtos WHERE codigo LIKE 'TEST-%'");
        }
    }
}
