package pt.ubi.pdm.lembrete.alarmes;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.format.DateFormat;
import android.util.Log;

import java.text.Normalizer;
import java.util.Date;

import pt.ubi.pdm.lembrete.data.PrefsHelper;

import pt.ubi.pdm.lembrete.R;

/** SMS ao cuidador quando uma toma fica esquecida. Usa o contacto guardado no ecrã 03. */
final class SmsCuidador {

    private SmsCuidador() { }

    /** "toma" são os extras do aviso (classe Extras). */
    static void enviar(Context ctx, Bundle toma) {
        PrefsHelper prefs = new PrefsHelper(ctx);
        String medId = toma.getString(Extras.EXTRA_MED_ID);
        String telefone = prefs.telefoneDoCuidadorDoMedicamento(medId).trim();
        if (telefone.isEmpty()
                || ctx.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Log.w("Alarmes", "SMS não enviado: falta o número do cuidador ou a permissão");
            return;
        }
        String nome = prefs.nomeDoDonoDoMedicamento(medId);
        // sem acentos: em testes (Android 17), com acentos o divideMessage deu SecurityException
        String texto = Normalizer.normalize(ctx.getString(R.string.alarme_sms,
                nome.isEmpty() ? ctx.getString(R.string.alarme_sms_sem_nome) : nome,
                toma.getString(Extras.EXTRA_MED_NOME),
                DateFormat.getTimeFormat(ctx).format(new Date(toma.getLong(Extras.EXTRA_HORA_PREVISTA)))),
                Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        try {
            SmsManager sms = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ? ctx.getSystemService(SmsManager.class)
                    : SmsManager.getDefault();
            sms.sendMultipartTextMessage(telefone, null, sms.divideMessage(texto), null, null);
            Log.i("Alarmes", "SMS ao cuidador entregue ao sistema para envio");
        } catch (RuntimeException e) { // ex.: aparelho sem rede móvel
            Log.e("Alarmes", "Falhou o SMS ao cuidador", e);
        }
    }
}
