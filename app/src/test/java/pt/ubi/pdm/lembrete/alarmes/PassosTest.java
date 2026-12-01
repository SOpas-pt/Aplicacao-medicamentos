package pt.ubi.pdm.lembrete.alarmes;

import static org.junit.Assert.assertEquals;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.GregorianCalendar;
import java.util.TimeZone;

public class PassosTest {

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

    @Test
    public void proximaHoraEHojeOuAmanha() {
        assertEquals(data(2026, 12, 1, 8, 0), Passos.proximaHora("08:00", data(2026, 12, 1, 7, 0)));
        // exatamente à hora já conta a de amanhã
        assertEquals(data(2026, 12, 2, 8, 0), Passos.proximaHora("08:00", data(2026, 12, 1, 8, 0)));
        // passagem de mês e meia-noite
        assertEquals(data(2027, 1, 1, 0, 0), Passos.proximaHora("00:00", data(2026, 12, 31, 23, 59)));
    }

    @Test
    public void proximaHoraAguentaAMudancaDeHora() {
        long antes = data(2027, 3, 27, 8, 0); // na noite seguinte o relógio adianta 1 h
        long depois = Passos.proximaHora("08:00", antes);
        assertEquals(data(2027, 3, 28, 8, 0), depois);
        assertEquals(23 * 60 * Passos.MIN, depois - antes);
    }

    @Test
    public void tipoDeCadaPasso() {
        assertEquals(Extras.AVISO_20, Passos.tipo(-20));
        assertEquals(Extras.AVISO_10, Passos.tipo(-10));
        assertEquals(Extras.AVISO_5, Passos.tipo(-5));
        assertEquals(Extras.HORA, Passos.tipo(0));
        assertEquals(Extras.ATRASO, Passos.tipo(5));
        assertEquals(Extras.ATRASO, Passos.tipo(Passos.ESQUECIDA));
    }

    @Test
    public void tomaIdComoNoPlano() {
        assertEquals("m1_202612010800", Passos.tomaId("m1", data(2026, 12, 1, 8, 0)));
    }
}
