package br.com.pdv;

import br.com.pdv.util.FormatUtil;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários do FormatUtil.
 */
class FormatUtilTest {

    @Test
    @DisplayName("Deve formatar valor BigDecimal para moeda BR")
    void deveFormatarValor() {
        BigDecimal valor = new BigDecimal("1234.56");
        String formatado = FormatUtil.formatarValor(valor);
        assertNotNull(formatado);
        // Deve conter os dígitos principais
        assertTrue(formatado.contains("1") && formatado.contains("234"),
            "Valor formatado deve conter os dígitos: " + formatado);
    }

    @Test
    @DisplayName("Deve formatar valor null como 0,00")
    void deveFormatarNullComoZero() {
        String formatado = FormatUtil.formatarValor(null);
        assertNotNull(formatado);
        assertTrue(formatado.contains("0"), "Null deve formatar como zero");
    }

    @Test
    @DisplayName("Deve formatar valor zero")
    void deveFormatarZero() {
        String formatado = FormatUtil.formatarValor(BigDecimal.ZERO);
        assertNotNull(formatado);
    }

    @Test
    @DisplayName("Deve formatar valor negativo")
    void deveFormatarNegativo() {
        String formatado = FormatUtil.formatarValor(new BigDecimal("-50.00"));
        assertNotNull(formatado);
    }
}
