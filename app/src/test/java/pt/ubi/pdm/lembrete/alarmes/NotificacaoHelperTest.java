package pt.ubi.pdm.lembrete.alarmes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import pt.ubi.pdm.lembrete.R;

public class NotificacaoHelperTest {

    @Test
    public void cadaTipoDeAvisoTemOSeuTitulo() {
        // garante que os IDs são mesmo diferentes, senão o teste passava sempre
        assertNotEquals(R.string.alarme_titulo_20, R.string.alarme_titulo_10);

        assertEquals(R.string.alarme_titulo_20, NotificacaoHelper.titulo(Extras.AVISO_20));
        assertEquals(R.string.alarme_titulo_10, NotificacaoHelper.titulo(Extras.AVISO_10));
        assertEquals(R.string.alarme_titulo_5, NotificacaoHelper.titulo(Extras.AVISO_5));
        assertEquals(R.string.alarme_titulo_hora, NotificacaoHelper.titulo(Extras.HORA));
        assertEquals(R.string.alarme_titulo_atraso, NotificacaoHelper.titulo(Extras.ATRASO));
    }
}
