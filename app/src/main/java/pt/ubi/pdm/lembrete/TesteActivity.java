package pt.ubi.pdm.lembrete;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import pt.ubi.pdm.lembrete.alarmes.AlarmScheduler;
import pt.ubi.pdm.lembrete.alarmes.Dados;
import pt.ubi.pdm.lembrete.alarmes.NotificacaoHelper;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityTesteBinding;

/** Ecrã só para testar a parte B. Não vai para o projeto do grupo. */
public class TesteActivity extends AppCompatActivity {

    private ActivityTesteBinding ecra;

    // o pedido das duas permissões pode ser reaproveitado no ecrã 04
    private final ActivityResultLauncher<String[]> pedirPermissoes = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), resposta -> mostrarEstado());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityTesteBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());
        NotificacaoHelper.criarCanal(this);

        ecra.edtTelefone.setText(getSharedPreferences("prefs_lembrete", MODE_PRIVATE)
                .getString("cuidadorTelefone", ""));
        ecra.btnPermissoes.setOnClickListener(v -> pedirPermissoes.launch(
                new String[]{Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.SEND_SMS}));
        // o botão só aparece quando falta a permissão, o que só acontece no Android 12+
        ecra.btnExatos.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + getPackageName()))));
        ecra.btn2.setOnClickListener(v -> criarTeste(2));
        ecra.btn21.setOnClickListener(v -> criarTeste(21));
        ecra.btnApagar.setOnClickListener(v -> apagarTudo());
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarEstado(); // atualiza quando se volta das definições
    }

    private void mostrarEstado() {
        boolean exatos = AlarmScheduler.podeAlarmesExatos(this);
        boolean sms = checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        ecra.txtEstado.setText("Notificações: "
                + (NotificationManagerCompat.from(this).areNotificationsEnabled() ? "sim" : "não")
                + "\nAlarmes exatos: " + (exatos ? "sim" : "não")
                + "\nSMS: " + (sms ? "sim" : "não")
                + "\nMedicamentos de teste: " + Dados.medicamentosDeTeste(this).size());
        ecra.btnExatos.setVisibility(exatos ? View.GONE : View.VISIBLE);
    }

    /** Cria um medicamento inventado com a toma daqui a "minutos" e marca os alarmes. */
    private void criarTeste(int minutos) {
        // os nomes das preferências são os do plano
        getSharedPreferences("prefs_lembrete", MODE_PRIVATE).edit()
                .putString("nome", "Maria")
                .putString("cuidadorTelefone", ecra.edtTelefone.getText().toString().trim())
                .apply();

        Medicamento m = new Medicamento();
        m.id = "teste" + System.currentTimeMillis() % 1_000_000;
        m.nome = "Ben-u-ron";
        m.dosagem = "500 mg";
        m.formato = "comprimido";
        m.quantidadePorToma = 1;
        m.instrucao = "depois de comer";
        String horario = new SimpleDateFormat("HH:mm", Locale.ROOT)
                .format(new Date(System.currentTimeMillis() + minutos * 60_000L));
        m.horarios.add(horario);

        Dados.guardarTeste(this, m);
        AlarmScheduler.agendarMedicamento(this, m);
        Toast.makeText(this, "Toma marcada para as " + horario, Toast.LENGTH_SHORT).show();
        mostrarEstado();
    }

    private void apagarTudo() {
        int apagados = 0;
        for (Medicamento m : Dados.medicamentosDeTeste(this)) {
            AlarmScheduler.cancelarMedicamento(this, m.id);
            apagados++;
        }
        Dados.apagarTestes(this);
        Toast.makeText(this, "Apagados: " + apagados + " medicamento(s) e os alarmes", Toast.LENGTH_SHORT).show();
        mostrarEstado();
    }
}
