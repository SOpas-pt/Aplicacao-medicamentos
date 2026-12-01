package pt.ubi.pdm.lembrete.analise;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import pt.ubi.pdm.lembrete.data.Medicamento;

public class StockTest {

    private static Medicamento med(double porToma, double stock, String... horarios) {
        Medicamento m = new Medicamento();
        m.quantidadePorToma = porToma;
        m.stock = stock;
        for (String h : horarios) m.horarios.add(h);
        return m;
    }

    @Test
    public void diasRestantes() {
        assertEquals(2.0, Stock.diasRestantes(med(1, 4, "09:00", "21:00")), 0.001);   // 2 por dia
        assertEquals(18.0, Stock.diasRestantes(med(1, 18, "22:00")), 0.001);
        assertEquals(10.0, Stock.diasRestantes(med(0.5, 10, "08:00", "20:00")), 0.001); // meio comprimido
    }

    @Test
    public void aAcabarUsaOAvisoEscolhido() {
        assertTrue(Stock.aAcabar(med(1, 4, "09:00", "21:00")));   // 2 dias, aviso de 5
        assertFalse(Stock.aAcabar(med(1, 18, "22:00")));
        Medicamento m = med(1, 18, "22:00");
        m.avisoStockDias = 20;
        assertTrue(Stock.aAcabar(m));
    }

    @Test
    public void semHorariosNuncaAcaba() {
        assertFalse(Stock.aAcabar(med(1, 0)));
    }
}
