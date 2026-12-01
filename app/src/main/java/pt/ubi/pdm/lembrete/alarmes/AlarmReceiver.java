package pt.ubi.pdm.lembrete.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

/** É chamado pelo AlarmManager à hora marcada, mesmo com a app fechada. */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent aviso) {
        Log.i("Alarmes", "Disparou: " + aviso.getData());
        Bundle toma = aviso.getExtras();
        String tomaId = toma.getString(Extras.EXTRA_TOMA_ID);
        int passo = toma.getInt(Extras.EXTRA_PASSO);

        if (passo == 0) AlarmScheduler.marcarSeguinte(ctx, toma); // cadeia: fica já marcada a próxima toma
        if (AlarmScheduler.feita(ctx, tomaId)) return;            // já foi tomada: não avisa

        if (passo >= Passos.ESQUECIDA) {
            // 45 minutos sem resposta
            Dados.marcarToma(tomaId, "ESQUECIDA");
            SmsCuidador.enviar(ctx, toma);
            return;
        }
        if (passo > 0) Dados.marcarToma(tomaId, "ATRASADA");
        NotificacaoHelper.mostrar(ctx, aviso);
    }
}
