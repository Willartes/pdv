package br.com.pdv.relatorio;

import br.com.pdv.dao.ClienteDAO;
import br.com.pdv.dao.VendaDAO;

import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Relatório de Frequência de Compra
 * Analisa a frequência com que os clientes realizam compras, identificando padrões
 * de comportamento e fidelidade.
 */
public class RelatorioFrequenciaCompra extends RelatorioBase {
    @SuppressWarnings("unused")private final ClienteDAO clienteDAO;
    @SuppressWarnings("unused")private final VendaDAO vendaDAO;
    
    /**
     * Construtor do relatório de frequência de compra
     * 
     * @param dataInicio Data inicial do período
     * @param dataFim Data final do período
     */
    public RelatorioFrequenciaCompra(LocalDateTime dataInicio, LocalDateTime dataFim) {
        super("RELATÓRIO DE FREQUÊNCIA DE COMPRA", dataInicio, dataFim);
        this.vendaDAO = RelatorioManager.getInstance().getVendaDAO();
        this.clienteDAO = RelatorioManager.getInstance().getClienteDAO();
    }
    
    @Override
    public String gerarRelatorio() throws SQLException {
        StringBuilder relatorio = new StringBuilder(gerarCabecalho());
        relatorio.append("Implementação pendente para este relatório.\n");
        return relatorio.toString();
    }
}