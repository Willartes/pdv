package br.com.pdv.relatorio;

import br.com.pdv.dao.ProdutoDAO;
import br.com.pdv.dao.VendaDAO;

import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Relatório de Vendas por Produto
 * Exibe os dados de vendas agrupados por produto dentro de um período
 */
public class RelatorioVendasPorProduto extends RelatorioBase {
    @SuppressWarnings("unused")private final ProdutoDAO produtoDAO;
    @SuppressWarnings("unused")private final VendaDAO vendaDAO;
    
    /**
     * Construtor do relatório de vendas por produto
     * 
     * @param dataInicio Data inicial do período
     * @param dataFim Data final do período
     */
    public RelatorioVendasPorProduto(LocalDateTime dataInicio, LocalDateTime dataFim) {
        super("RELATÓRIO DE VENDAS POR PRODUTO", dataInicio, dataFim);
        this.vendaDAO = RelatorioManager.getInstance().getVendaDAO();
        this.produtoDAO = RelatorioManager.getInstance().getProdutoDAO();
    }
    
    @Override
    public String gerarRelatorio() throws SQLException {
        StringBuilder relatorio = new StringBuilder(gerarCabecalho());
        relatorio.append("Implementação pendente para este relatório.\n");
        return relatorio.toString();
    }
}