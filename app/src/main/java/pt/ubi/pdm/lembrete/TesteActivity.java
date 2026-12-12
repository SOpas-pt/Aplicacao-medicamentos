package pt.ubi.pdm.lembrete;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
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
import pt.ubi.pdm.lembrete.alarmes.NotificacaoHelper;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityTesteBinding;
import pt.ubi.pdm.lembrete.ui.hoje.MainActivity;
import pt.ubi.pdm.lembrete.data.Perfil;
import pt.ubi.pdm.lembrete.data.PrefsHelper;

/**
 * Painel só para testar (não vai para o projeto do grupo): cria medicamentos de teste, marca os alarmes
 * (como o ecrã 10 da Pessoa A fará) e deixa abrir o ecrã Hoje.
 */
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
        // volta ao Hoje que já existe (em vez de abrir outro por cima) e fecha o painel
        ecra.btnHoje.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        ecra.btnExemplo.setOnClickListener(v -> carregarExemplo());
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
        FirestoreRepository.get().obterMedicamentos(medicamentos ->
                ecra.txtEstado.setText("Notificações: "
                        + (NotificationManagerCompat.from(this).areNotificationsEnabled() ? "sim" : "não")
                        + "\nAlarmes exatos: " + (exatos ? "sim" : "não")
                        + "\nSMS: " + (sms ? "sim" : "não")
                        + "\nMedicamentos: " + medicamentos.size()));
        ecra.btnExatos.setVisibility(exatos ? View.GONE : View.VISIBLE);
    }

    /** O nome e o contacto que o ecrã 03 da Pessoa A guardaria. Nomes das preferências: os do plano. */
    private void guardarPreferencias() {
        SharedPreferences prefs = getSharedPreferences("prefs_lembrete", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit()
                .putString("nome", "Maria")
                .putString("cuidadorTelefone", ecra.edtTelefone.getText().toString().trim());
        if (prefs.getString("cuidadorNome", "").isEmpty()) editor.putString("cuidadorNome", "Ana (filha)");
        editor.apply();
    }

    /** 4 medicamentos com os últimos 7 dias de tomas; os alarmes ficam marcados a sério. */
    private void carregarExemplo() {
        guardarPreferencias();
        FirestoreRepository.get().obterMedicamentos(antigos -> {
            for (Medicamento m : antigos) AlarmScheduler.cancelarMedicamento(this, m.id);
            for (Medicamento m : FirestoreRepository.get().carregarExemplo()) {
                AlarmScheduler.agendarMedicamento(this, m);
            }
            Toast.makeText(this, "Dados de exemplo carregados", Toast.LENGTH_SHORT).show();
            mostrarEstado();
        });
    }
    /** Cria um medicamento inventado com a toma daqui a "minutos" e marca os alarmes. */
    private void criarTeste(int minutos) {
        guardarPreferencias();

        Medicamento m = new Medicamento();
        m.nome = "Ben-u-ron";
        m.dosagem = "500 mg";
        m.formato = "comprimido";
        m.quantidadePorToma = 1;
        m.instrucao = "depois de comer";
        m.stock = 20;
        String horario = new SimpleDateFormat("HH:mm", Locale.ROOT)
                .format(new Date(System.currentTimeMillis() + minutos * 60_000L));
        m.horarios.add(horario);

        // o que o ecrã 10 da Pessoa A fará: grava o medicamento e chama o AlarmScheduler
        FirestoreRepository.get().adicionarMedicamento(m, id -> { });
        AlarmScheduler.agendarMedicamento(this, m);
        Toast.makeText(this, "Toma marcada para as " + horario, Toast.LENGTH_SHORT).show();
        mostrarEstado();
    }

    /** Cancela os alarmes de todos os medicamentos e só depois apaga os dados. */
    private void apagarTudo() {
        FirestoreRepository.get().obterMedicamentos(medicamentos -> {
            for (Medicamento m : medicamentos) AlarmScheduler.cancelarMedicamento(this, m.id);
            FirestoreRepository.get().apagarTudo();
            Toast.makeText(this, "Apagados: " + medicamentos.size() + " medicamento(s) e os alarmes",
                    Toast.LENGTH_SHORT).show();
            mostrarEstado();
        });
    }


}
