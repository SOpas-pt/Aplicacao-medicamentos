package pt.ubi.pdm.lembrete.analise;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

import pt.ubi.pdm.lembrete.data.Toma;

public class ScoreCalculatorTest {

    private static final long AGORA = data(2026, 12, 3, 15, 0); // quinta-feira
    private static TimeZone original;

    @BeforeClass
    public static void usarHoraDePortugal() {
        original = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Lisbon"));
    }

    @AfterClass
    public static void repor() {
        TimeZone.setDefault(original);
    }

    /** Mês de 1 a 12. */
    private static long data(int ano, int mes, int dia, int hora, int minuto) {
        return new GregorianCalendar(ano, mes - 1, dia, hora, minuto).getTimeInMillis();
    }

    private static Toma toma(String med, long hora, String estado, int desvio) {
        Toma t = new Toma(med + hora, med, med, hora, estado);
        t.desvioMin = desvio;
        return t;
    }

    @Test
    public void scoreEDesvioMedio() {
        List<Toma> tomas = Arrays.asList(
                toma("a", data(2026, 12, 1, 8, 0), "TOMADA", 0),
                toma("a", data(2026, 12, 2, 8, 0), "TOMADA", 10),
                toma("a", data(2026, 12, 3, 8, 0), "TOMADA", 20),
                toma("b", data(2026, 12, 2, 22, 0), "ESQUECIDA", 0));
        ScoreCalculator.Resumo r = ScoreCalculator.calcular(tomas, AGORA);
        assertEquals(4, r.total);
        assertEquals(3, r.tomadas);
        assertEquals(75, r.score);
        assertEquals(10.0, r.desvioMedioMin, 0.001);
        assertEquals(2, r.ocorrencias.size()); // a esquecida e a tomada com 20 min de atraso
    }

    @Test
    public void tomasFuturasNaoContam() {
        List<Toma> tomas = Arrays.asList(
                toma("a", data(2026, 12, 3, 8, 0), "TOMADA", 0),
                toma("a", data(2026, 12, 3, 22, 0), "AGENDADA", 0));
        ScoreCalculator.Resumo r = ScoreCalculator.calcular(tomas, AGORA);
        assertEquals(1, r.total);
        assertEquals(100, r.score);
    }

    @Test
    public void semTomasNaoDaErro() {
        ScoreCalculator.Resumo r = ScoreCalculator.calcular(new ArrayList<Toma>(), AGORA);
        assertEquals(0, r.total);
        assertEquals(0, r.score);
        assertEquals(0.0, r.desvioMedioMin, 0.001);
    }

    @Test
    public void padraoInvulgar() {
        List<Toma> tomas = new ArrayList<>();
        for (int dia = 1; dia <= 3; dia++) tomas.add(toma("x", data(2026, 12, dia, 9, 0), "TOMADA", 2));
        tomas.add(toma("x", data(2026, 12, 3, 12, 0), "ESQUECIDA", 0)); // x costuma ser a horas
        tomas.add(toma("y", data(2026, 12, 2, 9, 0), "TOMADA", 0));
        tomas.add(toma("y", data(2026, 12, 3, 10, 0), "ESQUECIDA", 0)); // y quase não tem histórico
        ScoreCalculator.Resumo r = ScoreCalculator.calcular(tomas, AGORA);
        assertEquals(2, r.ocorrencias.size());
        assertTrue(r.ocorrencias.get(0).invulgar || r.ocorrencias.get(1).invulgar);
        for (ScoreCalculator.Ocorrencia o : r.ocorrencias) {
            assertEquals(o.toma.medicamentoId.equals("x"), o.invulgar);
        }
    }

    @Test
    public void estadoDoDia() {
        long antes = data(2026, 12, 3, 8, 0);
        assertEquals(ScoreCalculator.DIA_VAZIO,
                ScoreCalculator.estadoDoDia(new ArrayList<Toma>(), AGORA));
        assertEquals(ScoreCalculator.DIA_VAZIO, // ainda não é a hora
                ScoreCalculator.estadoDoDia(Arrays.asList(toma("a", data(2026, 12, 3, 22, 0), "AGENDADA", 0)), AGORA));
        assertEquals(ScoreCalculator.DIA_OK,
                ScoreCalculator.estadoDoDia(Arrays.asList(toma("a", antes, "TOMADA", 3)), AGORA));
        assertEquals(ScoreCalculator.DIA_ATRASO,
                ScoreCalculator.estadoDoDia(Arrays.asList(toma("a", antes, "TOMADA", 30)), AGORA));
        assertEquals(ScoreCalculator.DIA_ATRASO, // devida e ainda por tomar
                ScoreCalculator.estadoDoDia(Arrays.asList(toma("a", antes, "ATRASADA", 0)), AGORA));
        assertEquals(ScoreCalculator.DIA_FALHA,
                ScoreCalculator.estadoDoDia(Arrays.asList(
                        toma("a", antes, "TOMADA", 0), toma("b", antes, "ESQUECIDA", 0)), AGORA));
    }

    @Test
    public void inicioDaSemanaESempreASegunda() {
        long segunda = data(2026, 11, 30, 0, 0);
        assertEquals(segunda, ScoreCalculator.inicioDaSemana(AGORA));                          // quinta
        assertEquals(segunda, ScoreCalculator.inicioDaSemana(data(2026, 12, 6, 23, 59)));     // domingo
        assertEquals(segunda, ScoreCalculator.inicioDaSemana(segunda));                        // a própria segunda
        assertFalse(segunda == ScoreCalculator.inicioDaSemana(data(2026, 12, 7, 0, 0)));      // já é a semana seguinte
    }
}
