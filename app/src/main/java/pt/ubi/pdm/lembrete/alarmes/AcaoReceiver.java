package pt.ubi.pdm.lembrete.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Botões "Já tomei" e "Mais tarde" da notificação. */
public class AcaoReceiver extends BroadcastReceiver {

    static final String JA_TOMEI = "pt.ubi.pdm.lembrete.JA_TOMEI";
    static final String MAIS_TARDE = "pt.ubi.pdm.lembrete.MAIS_TARDE";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (MAIS_TARDE.equals(intent.getAction())) {
            AlarmScheduler.adiar(ctx, intent.getExtras());
        } else if (JA_TOMEI.equals(intent.getAction())) {
            AlarmScheduler.confirmar(ctx, intent.getExtras());
        }
    }
}
