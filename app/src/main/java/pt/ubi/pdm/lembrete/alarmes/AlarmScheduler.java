package pt.ubi.pdm.lembrete.alarmes;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.util.Texto;

/**
 * Marca e cancela os alarmes.
 * Cada toma fica com todos os avisos marcados de uma vez: 20, 10 e 5 minutos antes, à hora
 * e depois de 5 em 5 minutos até aos 45. De cada horário há sempre a próxima toma marcada.
 */
public final class AlarmScheduler {

    // shortcut: 13 alarmes por toma e o Android só aceita 500 por app (cerca de 38 horários);
    // se for preciso mais, marcar um aviso de cada vez
    private static final String CHAVE_ADIAR = "adiar";

    private AlarmScheduler() { }

    /** Android 12+ só deixa marcar alarmes exatos com a permissão ligada. */
    public static boolean podeAlarmesExatos(Context ctx) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ctx.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    // ---- o que os outros ecrãs chamam ----

    /** Chamar ao guardar, alterar ou pausar um medicamento (ecrãs 10 e 11). */
    public static void agendarMedicamento(Context ctx, Medicamento m) {
        agendar(ctx, m, false);
    }

    /**
     * "retomar" (só depois de reiniciar): uma toma que começou há menos de 45 minutos e ainda
     * não foi feita volta a ter os avisos que faltam e o SMS. Ao criar um medicamento não,
     * para não começar logo com avisos de atraso.
     */
    private static void agendar(Context ctx, Medicamento m, boolean retomar) {
        cancelarMedicamento(ctx, m.id); // tira o que estava marcado, com os horários de antes
        if (!m.ativo) return;

        // guarda os horários para os poder cancelar mais tarde
        prefs(ctx).edit().putString("horarios_" + m.id, String.join(",", m.horarios)).apply();
        String nome = Texto.nome(m);
        long agora = System.currentTimeMillis();
        long desde = retomar ? agora - Passos.ESQUECIDA * Passos.MIN : agora;
        for (String horario : m.horarios) {
            long hora = marcarProxima(ctx, m.id, nome, Texto.dose(m), horario, desde);
            // o alarme da hora desta toma já passou e era ele que marcava a seguinte: marca-se já
            if (hora <= agora) marcarProxima(ctx, m.id, nome, Texto.dose(m), horario, hora);
        }
    }

    /** Chamar ao apagar um medicamento (ecrã 11). */
    public static void cancelarMedicamento(Context ctx, String medId) {
        String horarios = prefs(ctx).getString("horarios_" + medId, "");
        long desde = System.currentTimeMillis() - Passos.ESQUECIDA * Passos.MIN;
        if (!horarios.isEmpty()) {
            for (String horario : horarios.split(",")) {
                // de cada horário só há duas tomas marcadas: a que ainda decorre e a seguinte
                long primeira = Passos.proximaHora(horario, desde);
                cancelarToma(ctx, Passos.tomaId(medId, primeira));
                cancelarToma(ctx, Passos.tomaId(medId, Passos.proximaHora(horario, primeira)));
            }
        }
        prefs(ctx).edit().remove("horarios_" + medId).apply();
    }

    /** A toma foi feita ("Já tomei" na notificação ou no ecrã 05): acabam os avisos dela. */
    public static void cancelarAvisos(Context ctx, String tomaId) {
        prefs(ctx).edit().putBoolean("feita_" + tomaId, true).apply();
        NotificacaoHelper.cancelar(ctx, tomaId);
        for (int passo : Passos.TODOS) {
            // o alarme da hora fica: é ele que marca a toma seguinte
            if (passo != 0) cancelar(ctx, tomaId, String.valueOf(passo));
        }
        cancelar(ctx, tomaId, CHAVE_ADIAR);
    }

    /** Volta a marcar tudo (depois de reiniciar ou de dar a permissão). "depois" corre no fim. */
    public static void reagendarTudo(Context ctx, Runnable depois) {
        Dados.obterMedicamentos(ctx, medicamentos -> {
            for (Medicamento m : medicamentos) agendar(ctx, m, true);
            depois.run();
        });
    }

    // ---- só para a parte B. "toma" são os extras do aviso (classe Extras) ----

    static boolean feita(Context ctx, String tomaId) {
        return prefs(ctx).getBoolean("feita_" + tomaId, false);
    }

    /** "Já tomei": regista a toma e acaba os avisos. */
    static void confirmar(Context ctx, Bundle toma) {
        long atraso = System.currentTimeMillis() - toma.getLong(Extras.EXTRA_HORA_PREVISTA);
        Dados.confirmarToma(toma.getString(Extras.EXTRA_TOMA_ID), toma.getString(Extras.EXTRA_MED_ID),
                Math.round(atraso / (float) Passos.MIN));
        cancelarAvisos(ctx, toma.getString(Extras.EXTRA_TOMA_ID));
    }

    /** "Enganei-me": a toma volta a ficar por tomar, com os avisos que ainda faltam. */
    static void desfazer(Context ctx, Bundle toma) {
        String tomaId = toma.getString(Extras.EXTRA_TOMA_ID);
        long hora = toma.getLong(Extras.EXTRA_HORA_PREVISTA);
        prefs(ctx).edit().remove("feita_" + tomaId).apply();
        marcarAlarmes(ctx, toma);
        Dados.desfazerToma(tomaId, toma.getString(Extras.EXTRA_MED_ID),
                System.currentTimeMillis() > hora ? "ATRASADA" : "AGENDADA");
    }

    /** "Mais tarde": cala os avisos durante 10 minutos. O SMS dos 45 minutos mantém-se. */
    static void adiar(Context ctx, Bundle toma) {
        String tomaId = toma.getString(Extras.EXTRA_TOMA_ID);
        long hora = toma.getLong(Extras.EXTRA_HORA_PREVISTA);
        long novo = System.currentTimeMillis() + Passos.ADIAR * Passos.MIN;

        NotificacaoHelper.cancelar(ctx, tomaId);
        for (int passo : Passos.TODOS) {
            if (passo != Passos.ESQUECIDA && hora + passo * Passos.MIN <= novo) {
                cancelar(ctx, tomaId, String.valueOf(passo));
            }
        }
        if (novo < hora + Passos.ESQUECIDA * Passos.MIN) {
            marcarAlarme(ctx, toma, (int) ((novo - hora) / Passos.MIN), CHAVE_ADIAR, novo);
        }
    }

    /** Marca a toma seguinte do mesmo horário. */
    static void marcarSeguinte(Context ctx, Bundle toma) {
        marcarProxima(ctx, toma.getString(Extras.EXTRA_MED_ID), toma.getString(Extras.EXTRA_MED_NOME),
                toma.getString(Extras.EXTRA_DOSE), toma.getString(Extras.EXTRA_HORARIO),
                toma.getLong(Extras.EXTRA_HORA_PREVISTA));
    }

    // ---- interno ----

    /** Devolve a hora da toma que ficou marcada. */
    private static long marcarProxima(Context ctx, String medId, String nome, String dose,
                                      String horario, long depoisDe) {
        long hora = Passos.proximaHora(horario, depoisDe);
        while (feita(ctx, Passos.tomaId(medId, hora))) { // ex.: tomada antes da hora
            hora = Passos.proximaHora(horario, hora);
        }

        Bundle toma = new Bundle();
        toma.putString(Extras.EXTRA_TOMA_ID, Passos.tomaId(medId, hora));
        toma.putString(Extras.EXTRA_MED_ID, medId);
        toma.putString(Extras.EXTRA_MED_NOME, nome);
        toma.putString(Extras.EXTRA_DOSE, dose);
        toma.putLong(Extras.EXTRA_HORA_PREVISTA, hora);
        toma.putString(Extras.EXTRA_HORARIO, horario);
        Dados.criarToma(Passos.tomaId(medId, hora), medId, nome, hora);
        marcarAlarmes(ctx, toma);
        return hora;
    }

    private static void marcarAlarmes(Context ctx, Bundle toma) {
        long hora = toma.getLong(Extras.EXTRA_HORA_PREVISTA);
        for (int passo : Passos.TODOS) {
            long quando = hora + passo * Passos.MIN;
            // um alarme no passado tocava logo: não se marca
            if (quando > System.currentTimeMillis()) {
                marcarAlarme(ctx, toma, passo, String.valueOf(passo), quando);
            }
        }
    }

    private static void marcarAlarme(Context ctx, Bundle toma, int passo, String chave, long quando) {
        Intent i = intentDoAviso(ctx, toma.getString(Extras.EXTRA_TOMA_ID), chave)
                .putExtras(toma)
                .putExtra(Extras.EXTRA_TIPO_AVISO, Passos.tipo(passo))
                .putExtra(Extras.EXTRA_PASSO, passo);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (podeAlarmesExatos(ctx)) {
            // setAlarmClock em vez de setExactAndAllowWhileIdle: em repouso, este só toca
            // 1 vez em cada 9 minutos, e os nossos avisos estão a 5 minutos uns dos outros
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(quando, NotificacaoHelper.abrirApp(ctx)), pi);
        } else {
            // sem permissão: alarme aproximado, para a app não dar SecurityException
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pi);
        }
    }

    /** Cancela todos os alarmes e a notificação de uma toma. */
    private static void cancelarToma(Context ctx, String tomaId) {
        for (int passo : Passos.TODOS) cancelar(ctx, tomaId, String.valueOf(passo));
        cancelar(ctx, tomaId, CHAVE_ADIAR);
        NotificacaoHelper.cancelar(ctx, tomaId);
    }

    private static void cancelar(Context ctx, String tomaId, String chave) {
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, intentDoAviso(ctx, tomaId, chave),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            ctx.getSystemService(AlarmManager.class).cancel(pi);
            pi.cancel();
        }
    }

    private static Intent intentDoAviso(Context ctx, String tomaId, String chave) {
        // o URI distingue os PendingIntent entre si: sem ele, um aviso substituía o outro
        return new Intent(ctx, AlarmReceiver.class)
                .setData(Uri.parse("lembrete://aviso/" + Uri.encode(tomaId) + "/" + chave));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("alarmes_b", Context.MODE_PRIVATE);
    }
}
