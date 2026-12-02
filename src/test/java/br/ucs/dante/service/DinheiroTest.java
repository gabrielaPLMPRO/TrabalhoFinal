package br.ucs.dante.service;

import br.ucs.dante.model.Dinheiro;
import br.ucs.dante.ui.EntradaNumerica;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DinheiroTest {
    @Test void entradaPreservaCentavosSemPassarPorDouble() {
        assertEquals(new BigDecimal("99999999999999.99"),new EntradaNumerica().monetario("99999999999999,99"));
        assertEquals(new BigDecimal("0.12345678"),new EntradaNumerica().monetario("0,12345678"));
    }
    @Test void rejeitaNaoNumericosENotacaoComEscalaExcessivaAntesDeFormatar() {
        for(String texto:new String[]{"NaN","Infinity","-Infinity","1e1000000000","1e-1000000000","0.123456789","9".repeat(65)}) {
            assertThrows(IllegalArgumentException.class,()->new EntradaNumerica().monetario(texto),texto);
        }
        assertThrows(IllegalArgumentException.class,()->new Dinheiro().validar(null));
    }
    @Test void validaLimitesDeRepresentacao() {
        assertDoesNotThrow(()->new Dinheiro().validar(new BigDecimal("9999999999999999999999.99999999")));
        assertThrows(IllegalArgumentException.class,()->new Dinheiro().validar(new BigDecimal("10000000000000000000000")));
    }
}
