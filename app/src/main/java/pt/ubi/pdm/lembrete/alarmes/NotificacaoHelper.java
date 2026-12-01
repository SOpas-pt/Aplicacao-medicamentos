package pt.ubi.pdm.lembrete.alarmes;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.util.Date;

import pt.ubi.pdm.lembrete.R;

/** Canal e notificações dos alarmes (ecrã 12). */
public final class NotificacaoHelper {

    public static final String CANAL_ALARMES = "alarmes_medicamentos";

    private NotificacaoHelper() { }

    /** Pode ser chamado várias vezes. Com minSdk 29 os canais existem sempre. */
    public static void criarCanal(Context ctx) {
        NotificationChannel canal = new NotificationChannel(CANAL_ALARMES,
                ctx.getString(R.string.alarme_canal_nome), NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(ctx.getString(R.string.alarme_canal_desc));
        ctx.getSystemService(NotificationManager.class).createNotificationChannel(canal);
    }

    /** Mostra o aviso só com os extras do Intent: não lê a base de dados, funciona sem internet. */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() é verificado antes de notify()
    static void mostrar(Context ctx, Intent aviso) {
        criarCanal(ctx);
        NotificationManagerCompat nm = NotificationManagerCompat.from(ctx);
        if (!nm.areNotificationsEnabled()) {
            Log.w("Alarmes", "Notificações desligadas: aviso não mostrado");
            return;
        }

        String tipo = aviso.getStringExtra(Extras.EXTRA_TIPO_AVISO);
        String titulo = ctx.getString(titulo(tipo),
                aviso.getStringExtra(Extras.EXTRA_MED_NOME),
                aviso.getIntExtra(Extras.EXTRA_PASSO, 0)); // minutos de atraso
        String hora = DateFormat.getTimeFormat(ctx)
                .format(new Date(aviso.getLongExtra(Extras.EXTRA_HORA_PREVISTA, 0)));

        NotificationCompat.Builder n = new NotificationCompat.Builder(ctx, CANAL_ALARMES)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(titulo)
                .setContentText(aviso.getStringExtra(Extras.EXTRA_DOSE) + " · " + hora)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(abrirApp(ctx))
                .setAutoCancel(true);

        // os pré-avisos não têm botões nem ecrã 13
        if (Extras.HORA.equals(tipo) || Extras.ATRASO.equals(tipo)) {
            PendingIntent ecra13 = ecraAlarme(ctx, aviso);
            n.setContentIntent(ecra13);
            n.addAction(0, ctx.getString(R.string.alarme_ja_tomei), botao(ctx, AcaoReceiver.JA_TOMEI, aviso));
            n.addAction(0, ctx.getString(R.string.alarme_mais_tarde), botao(ctx, AcaoReceiver.MAIS_TARDE, aviso));
            // à hora, com o telemóvel bloqueado, o ecrã 13 abre sozinho por cima do bloqueio
            if (Extras.HORA.equals(tipo)) n.setFullScreenIntent(ecra13, true);
        }

        nm.notify(id(aviso.getStringExtra(Extras.EXTRA_TOMA_ID)), n.build());
    }

    static void cancelar(Context ctx, String tomaId) {
        NotificationManagerCompat.from(ctx).cancel(id(tomaId));
    }

    /** O mesmo ID por toma: o aviso seguinte substitui o anterior. */
    private static int id(String tomaId) {
        return tomaId.hashCode();
    }

    /** Abre o ecrã inicial da app, seja qual for a Activity. */
    static PendingIntent abrirApp(Context ctx) {
        return PendingIntent.getActivity(ctx, 0,
                ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName()),
                PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent ecraAlarme(Context ctx, Intent aviso) {
        Intent i = new Intent(ctx, AlarmeActivity.class)
                .setData(Uri.parse("lembrete://ecra/" + Uri.encode(aviso.getStringExtra(Extras.EXTRA_TOMA_ID))))
                .putExtras(aviso)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent botao(Context ctx, String acao, Intent aviso) {
        Intent i = new Intent(ctx, AcaoReceiver.class)
                .setAction(acao)
                .setData(Uri.parse("lembrete://acao/"
                        + Uri.encode(aviso.getStringExtra(Extras.EXTRA_TOMA_ID))))
                .putExtras(aviso);
        return PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static int titulo(String tipo) {
        switch (tipo) {
            case Extras.AVISO_20: return R.string.alarme_titulo_20;
            case Extras.AVISO_10: return R.string.alarme_titulo_10;
            case Extras.AVISO_5: return R.string.alarme_titulo_5;
            case Extras.ATRASO: return R.string.alarme_titulo_atraso;
            default: return R.string.alarme_titulo_hora;
        }
    }
}
