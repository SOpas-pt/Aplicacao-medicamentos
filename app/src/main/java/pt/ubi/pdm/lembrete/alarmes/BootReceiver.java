package pt.ubi.pdm.lembrete.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Os alarmes apagam-se quando o telemóvel reinicia: aqui voltam a ser marcados. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        // também corre quando o utilizador liga a permissão dos alarmes exatos
        Log.i("Alarmes", "Reagendar tudo: " + intent.getAction());
        PendingResult emCurso = goAsync(); // a base de dados pode responder só mais tarde
        AlarmScheduler.reagendarTudo(ctx.getApplicationContext(), emCurso::finish);
    }
}
