package br.com.pdv.dao;

import br.com.pdv.model.Categoria;
import br.com.pdv.model.Marca;
import br.com.pdv.model.Produto;
import br.com.pdv.model.Subcategoria;
import br.com.pdv.util.DatabaseConnection;
import br.com.pdv.util.LogUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de Produto — usa conexão do DatabaseConnection diretamente (SQLite singleton).
 * Corrigido: sem campo connection estático; sem NPE em setObject para nulls.
 */
public class ProdutoDAO {

    private static ProdutoDAO instance;

    private static final String BASE_SELECT =
        "SELECT p.*, " +
        "c.id as cat_id, c.nome as cat_nome, " +
        "m.id as mar_id, m.nome as mar_nome, " +
        "s.id as sub_id, s.nome as sub_nome " +
        "FROM produtos p " +
        "LEFT JOIN categorias c ON p.categoria_id = c.id " +
        "LEFT JOIN marcas m ON p.marca_id = m.id " +
        "LEFT JOIN subcategorias s ON p.subcategoria_id = s.id ";

    private ProdutoDAO() {}

    public static synchronized ProdutoDAO getInstance() {
        if (instance == null) instance = new ProdutoDAO();
        return instance;
    }

    private Connection conn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    // ─────────────────────────────────────────────────────────────────
    // CRUD
    // ─────────────────────────────────────────────────────────────────

    public Produto create(Produto p) throws SQLException {
        String sql = "INSERT INTO produtos (nome, descricao, tipo, marca_id, subcategoria_id, unidade, " +
            "categoria_id, codigo_barra, codigo, cor, tamanho, custo, preco, cfop, icms, icms_sub, " +
            "markup, estoque_atual, estoque_minimo, ativo, data_cadastro, data_atualizacao, data_vencimento) " +
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (PreparedStatement stmt = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindProduto(stmt, p, true);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) p.setId(rs.getInt(1));
            }
            LogUtil.info(ProdutoDAO.class, "Produto criado: " + p.getNome());
            return p;
        }
    }

    public Produto update(Produto p) throws SQLException {
        return update(p, conn());
    }

    public Produto update(Produto p, Connection connection) throws SQLException {
        String sql = "UPDATE produtos SET nome=?, descricao=?, tipo=?, marca_id=?, subcategoria_id=?, " +
            "unidade=?, categoria_id=?, codigo_barra=?, codigo=?, cor=?, tamanho=?, custo=?, preco=?, " +
            "cfop=?, icms=?, icms_sub=?, markup=?, estoque_atual=?, estoque_minimo=?, ativo=?, " +
            "data_atualizacao=?, data_vencimento=? WHERE id=?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            int i = 1;
            stmt.setString(i++, p.getNome());
            stmt.setString(i++, p.getDescricao());
            stmt.setString(i++, p.getTipo());
            stmt.setObject(i++, p.getMarca() != null ? p.getMarca().getId() : null);
            stmt.setObject(i++, p.getSubcategoria() != null ? p.getSubcategoria().getId() : null);
            stmt.setString(i++, p.getUnidade() != null ? p.getUnidade() : "UN");
            stmt.setObject(i++, p.getCategoria() != null ? p.getCategoria().getId() : null);
            stmt.setString(i++, p.getCodigoBarra());
            stmt.setString(i++, p.getCodigo());
            stmt.setString(i++, p.getCor());
            stmt.setString(i++, p.getTamanho());
            stmt.setBigDecimal(i++, p.getCusto() != null ? p.getCusto() : BigDecimal.ZERO);
            stmt.setBigDecimal(i++, p.getPreco() != null ? p.getPreco() : BigDecimal.ZERO);
            stmt.setString(i++, p.getCfop());
            stmt.setBigDecimal(i++, p.getIcms() != null ? p.getIcms() : BigDecimal.ZERO);
            stmt.setBigDecimal(i++, p.getIcmsSub() != null ? p.getIcmsSub() : BigDecimal.ZERO);
            stmt.setBigDecimal(i++, p.getMarkup() != null ? p.getMarkup() : BigDecimal.ZERO);
            stmt.setInt(i++, p.getEstoqueAtual());
            stmt.setInt(i++, p.getEstoqueMinimo());
            stmt.setInt(i++, p.isAtivo() ? 1 : 0);
            stmt.setString(i++, LocalDateTime.now().toString());
            stmt.setObject(i++, p.getDataVencimento() != null ? p.getDataVencimento().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE) : null);
            stmt.setInt(i, p.getId());
            stmt.executeUpdate();
            return p;
        }
    }

    public void delete(Integer id) throws SQLException {
        String sql = "UPDATE produtos SET ativo=0, data_atualizacao=? WHERE id=?";
        try (PreparedStatement stmt = conn().prepareStatement(sql)) {
            stmt.setString(1, LocalDateTime.now().toString());
            stmt.setInt(2, id);
            stmt.executeUpdate();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // QUERIES
    // ─────────────────────────────────────────────────────────────────

    public Produto findById(Integer id) throws SQLException {
        return findById(id, conn());
    }

    public Produto findById(Integer id, Connection connection) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(BASE_SELECT + "WHERE p.id=?")) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public Produto findByCodigo(String codigo) throws SQLException {
        if (codigo == null || codigo.isBlank()) return null;
        try (PreparedStatement stmt = conn().prepareStatement(BASE_SELECT + "WHERE p.codigo=?")) {
            stmt.setString(1, codigo);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<Produto> findByNome(String nome) throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(
                BASE_SELECT + "WHERE p.ativo=1 AND p.nome LIKE ? ORDER BY p.nome")) {
            stmt.setString(1, "%" + nome + "%");
            return mapList(stmt.executeQuery());
        }
    }

    public List<Produto> findAll() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(BASE_SELECT + "ORDER BY p.nome")) {
            return mapList(stmt.executeQuery());
        }
    }

    public List<Produto> findAllAtivos() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(BASE_SELECT + "WHERE p.ativo=1 ORDER BY p.nome")) {
            return mapList(stmt.executeQuery());
        }
    }

    public List<Produto> findWithLowStock() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(
                BASE_SELECT + "WHERE p.ativo=1 AND p.estoque_atual <= p.estoque_minimo ORDER BY p.nome")) {
            return mapList(stmt.executeQuery());
        }
    }

    public int contarProdutosAtivos() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(
                "SELECT COUNT(*) FROM produtos WHERE ativo=1");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int calcularTotalItensEstoque() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(
                "SELECT COALESCE(SUM(estoque_atual),0) FROM produtos WHERE ativo=1");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int contarProdutosComEstoqueBaixo() throws SQLException {
        try (PreparedStatement stmt = conn().prepareStatement(
                "SELECT COUNT(*) FROM produtos WHERE ativo=1 AND estoque_atual <= estoque_minimo");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public Connection getConnection() { return conn(); }

    // ─────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────

    private void bindProduto(PreparedStatement stmt, Produto p, boolean includeDataCadastro) throws SQLException {
        int i = 1;
        stmt.setString(i++, p.getNome());
        stmt.setString(i++, p.getDescricao());
        stmt.setString(i++, p.getTipo());
        stmt.setObject(i++, p.getMarca() != null ? p.getMarca().getId() : null);
        stmt.setObject(i++, p.getSubcategoria() != null ? p.getSubcategoria().getId() : null);
        stmt.setString(i++, p.getUnidade() != null ? p.getUnidade() : "UN");
        stmt.setObject(i++, p.getCategoria() != null ? p.getCategoria().getId() : null);
        stmt.setString(i++, p.getCodigoBarra());
        stmt.setString(i++, p.getCodigo());
        stmt.setString(i++, p.getCor());
        stmt.setString(i++, p.getTamanho());
        stmt.setBigDecimal(i++, p.getCusto() != null ? p.getCusto() : BigDecimal.ZERO);
        stmt.setBigDecimal(i++, p.getPreco() != null ? p.getPreco() : BigDecimal.ZERO);
        stmt.setString(i++, p.getCfop());
        stmt.setBigDecimal(i++, p.getIcms() != null ? p.getIcms() : BigDecimal.ZERO);
        stmt.setBigDecimal(i++, p.getIcmsSub() != null ? p.getIcmsSub() : BigDecimal.ZERO);
        stmt.setBigDecimal(i++, p.getMarkup() != null ? p.getMarkup() : BigDecimal.ZERO);
        stmt.setInt(i++, p.getEstoqueAtual());
        stmt.setInt(i++, p.getEstoqueMinimo());
        stmt.setInt(i++, p.isAtivo() ? 1 : 0);
        if (includeDataCadastro) {
            stmt.setString(i++, (p.getDataCadastro() != null ? p.getDataCadastro() : LocalDateTime.now()).toString());
        }
        stmt.setString(i++, LocalDateTime.now().toString());
        stmt.setObject(i, p.getDataVencimento() != null ? p.getDataVencimento().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE) : null);
    }

    private List<Produto> mapList(ResultSet rs) throws SQLException {
        List<Produto> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
    }

    private Produto map(ResultSet rs) throws SQLException {
        Produto p = new Produto();
        p.setId(rs.getInt("id"));
        p.setNome(rs.getString("nome"));
        p.setDescricao(rs.getString("descricao"));
        p.setTipo(rs.getString("tipo"));
        p.setUnidade(rs.getString("unidade"));
        p.setCodigoBarra(rs.getString("codigo_barra"));
        p.setCodigo(rs.getString("codigo"));
        p.setCor(rs.getString("cor"));
        p.setTamanho(rs.getString("tamanho"));
        p.setCusto(rs.getBigDecimal("custo"));
        p.setPreco(rs.getBigDecimal("preco"));
        p.setCfop(rs.getString("cfop"));
        p.setIcms(rs.getBigDecimal("icms"));
        p.setIcmsSub(rs.getBigDecimal("icms_sub"));
        p.setMarkup(rs.getBigDecimal("markup"));
        p.setEstoqueAtual(rs.getInt("estoque_atual"));
        p.setEstoqueMinimo(rs.getInt("estoque_minimo"));
        p.setAtivo(rs.getInt("ativo") == 1);

        String dc = rs.getString("data_cadastro");
        if (dc != null) try { p.setDataCadastro(LocalDateTime.parse(dc)); } catch (Exception ignored) {}
        String da = rs.getString("data_atualizacao");
        if (da != null) try { p.setDataAtualizacao(LocalDateTime.parse(da)); } catch (Exception ignored) {}
        String dv = rs.getString("data_vencimento");
        if (dv != null && !dv.trim().isEmpty()) {
            java.time.LocalDate parsedDate = null;
            // Try ISO format first (yyyy-MM-dd), then Brazilian (dd/MM/yyyy)
            for (String fmt : new String[]{"yyyy-MM-dd", "dd/MM/yyyy", "yyyy-MM-dd HH:mm"}) {
                try {
                    parsedDate = java.time.LocalDate.parse(dv.trim(),
                        java.time.format.DateTimeFormatter.ofPattern(fmt));
                    break;
                } catch (Exception ignored2) {}
            }
            if (parsedDate != null) p.setDataVencimento(parsedDate);
        }

        int catId = rs.getInt("cat_id");
        if (!rs.wasNull()) {
            Categoria cat = new Categoria(); cat.setId(catId); cat.setNome(rs.getString("cat_nome"));
            p.setCategoria(cat);
        }
        int marId = rs.getInt("mar_id");
        if (!rs.wasNull()) {
            Marca mar = new Marca(); mar.setId(marId); mar.setNome(rs.getString("mar_nome"));
            p.setMarca(mar);
        }
        int subId = rs.getInt("sub_id");
        if (!rs.wasNull()) {
            Subcategoria sub = new Subcategoria(); sub.setId(subId); sub.setNome(rs.getString("sub_nome"));
            p.setSubcategoria(sub);
        }
        return p;
    }
}
