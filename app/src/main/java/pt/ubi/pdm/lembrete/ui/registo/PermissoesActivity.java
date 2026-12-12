package pt.ubi.pdm.lembrete.ui.registo;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.alarmes.AlarmScheduler;
import pt.ubi.pdm.lembrete.alarmes.NotificacaoHelper;
import pt.ubi.pdm.lembrete.data.PrefsHelper;
import pt.ubi.pdm.lembrete.ui.hoje.MainActivity;

/** Ecrã 04 - pede as permissões e termina a primeira abertura. */
public class PermissoesActivity extends AppCompatActivity {

    // 1) notificações e SMS (o Android mostra uma janela para cada)
    private final ActivityResultLauncher<String[]> pedirPermissoes =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> pedirAlarmesExatos());

    // 2) alarmes exatos: no Android 12+ pode ser preciso ir às definições
    private final ActivityResultLauncher<Intent> abrirDefinicoesAlarmes =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    r -> terminar());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permissoes);
        NotificacaoHelper.criarCanal(this);// canal das notificações da parte B
        findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());

        findViewById(R.id.btnPermitir).setOnClickListener(v -> {
            List<String> lista = new ArrayList<>();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lista.add(Manifest.permission.POST_NOTIFICATIONS);   // só existe no Android 13+
            }
            lista.add(Manifest.permission.SEND_SMS);
            pedirPermissoes.launch(lista.toArray(new String[0]));
        });
    }

    private void pedirAlarmesExatos() {
        if (!AlarmScheduler.podeAlarmesExatos(this)) {   // método da parte B
            abrirDefinicoesAlarmes.launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        terminar();
    }

    private void terminar() {
        new PrefsHelper(this).setPrimeiraVezConcluida();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);   // limpa o histórico: o botão "voltar" já não regressa ao registo
        finish();
    }
}
