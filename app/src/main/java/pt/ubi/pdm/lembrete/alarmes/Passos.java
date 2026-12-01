package pt.ubi.pdm.lembrete.alarmes;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Regras de tempo dos avisos. É Java puro, para se poder testar no computador. */
final class Passos {

    static final long MIN = 60_000;
    /** Aos 45 minutos sem resposta: SMS ao cuidador e toma ESQUECIDA. */
    static final int ESQUECIDA = 45;
    static final int ADIAR = 10;
    /** Em que minutos, em relação à hora da toma, há um alarme. */
    static final int[] TODOS = {-20, -10, -5, 0, 5, 10, 15, 20, 25, 30, 35, 40, ESQUECIDA};

    private Passos() { }

    static String tipo(int passo) {
        if (passo == -20) return Extras.AVISO_20;
        if (passo == -10) return Extras.AVISO_10;
        if (passo == -5) return Extras.AVISO_5;
        return passo <= 0 ? Extras.HORA : Extras.ATRASO;
    }

    /** A próxima vez que o relógio marca "HH:mm", sempre depois de "depoisDe". */
    static long proximaHora(String horario, long depoisDe) {
        String[] partes = horario.split(":");
        // soma os dias antes de acertar a hora, para a mudança de hora não desviar o resultado
        for (int dias = 0; ; dias++) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(depoisDe);
            c.add(Calendar.DAY_OF_MONTH, dias);
            c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(partes[0]));
            c.set(Calendar.MINUTE, Integer.parseInt(partes[1]));
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() > depoisDe) return c.getTimeInMillis();
        }
    }

    /** medId + "_" + "yyyyMMddHHmm", como está no plano. */
    static String tomaId(String medId, long horaPrevista) {
        return medId + "_" + new SimpleDateFormat("yyyyMMddHHmm", Locale.ROOT).format(new Date(horaPrevista));
    }
}
