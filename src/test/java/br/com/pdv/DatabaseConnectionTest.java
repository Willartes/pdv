package br.com.pdv;

import br.com.pdv.util.DatabaseConnection;
import org.junit.jupiter.api.*;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de integração da conexão SQLite e criação de schema.
 */
class DatabaseConnectionTest {

    @Test
    @DisplayName("Deve obter instância não-nula do DatabaseConnection")
    void deveObterInstancia() {
        DatabaseConnection dc = DatabaseConnection.getInstance();
        assertNotNull(dc);
    }

    @Test
    @DisplayName("Conexão deve ser válida")
    void conexaoDeveSerValida() {
        assertTrue(DatabaseConnection.getInstance().testConnection(),
            "Conexão com SQLite deve ser válida");
    }

    @Test
    @DisplayName("Deve retornar sempre a mesma instância (Singleton)")
    void deveSingleton() {
        DatabaseConnection a = DatabaseConnection.getInstance();
        DatabaseConnection b = DatabaseConnection.getInstance();
        assertSame(a, b, "Deve ser a mesma instância");
    }

    @Test
    @DisplayName("Schema: tabela produtos deve existir")
    void tabelaProdutosDeveExistir() throws Exception {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (ResultSet rs = conn.getMetaData().getTables(null, null, "produtos", null)) {
            assertTrue(rs.next(), "Tabela 'produtos' deve existir no schema");
        }
    }

    @Test
    @DisplayName("Schema: tabela vendas deve existir")
    void tabelaVendasDeveExistir() throws Exception {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (ResultSet rs = conn.getMetaData().getTables(null, null, "vendas", null)) {
            assertTrue(rs.next(), "Tabela 'vendas' deve existir no schema");
        }
    }

    @Test
    @DisplayName("Schema: tabela usuarios deve existir com admin padrão")
    void tabelaUsuariosDeveExistirComAdmin() throws Exception {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM usuarios WHERE login='admin'");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertTrue(rs.getInt(1) >= 1, "Usuário admin deve existir por padrão");
        }
    }

    @Test
    @DisplayName("Schema: foreign keys devem estar habilitadas")
    void foreignKeysHabilitadas() throws Exception {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1), "Foreign keys devem estar ON");
        }
    }

    @Test
    @DisplayName("Schema: todas as tabelas obrigatórias devem existir")
    void todasTabelasDevemExistir() throws Exception {
        String[] tabelas = {"produtos", "clientes", "usuarios", "pedidos",
                            "itens_pedido", "vendas", "parcelas", "caixa",
                            "movimentos_caixa", "compras", "itens_compra",
                            "categorias", "marcas", "subcategorias", "fornecedores"};
        Connection conn = DatabaseConnection.getInstance().getConnection();
        for (String tabela : tabelas) {
            try (ResultSet rs = conn.getMetaData().getTables(null, null, tabela, null)) {
                assertTrue(rs.next(), "Tabela '" + tabela + "' deve existir");
            }
        }
    }
}
