package pt.ubi.pdm.lembrete.ui.hoje;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.alarmes.AlarmScheduler;
import pt.ubi.pdm.lembrete.analise.ScoreCalculator;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.data.Toma;
import pt.ubi.pdm.lembrete.databinding.ActivityHojeBinding;
import pt.ubi.pdm.lembrete.databinding.HojeCabecalhoBinding;
import pt.ubi.pdm.lembrete.databinding.HojeRodapeBinding;
import pt.ubi.pdm.lembrete.ui.BarraNavegacao;
import pt.ubi.pdm.lembrete.ui.mais.HistoricoActivity;
import pt.ubi.pdm.lembrete.util.Letra;
import pt.ubi.pdm.lembrete.util.Texto;
import pt.ubi.pdm.lembrete.data.PrefsHelper;
import pt.ubi.pdm.lembrete.ui.registo.PerfisActivity;

/** Ecrã 05: Hoje. A toma de agora, as que faltam, a semana e o botão para ligar ao cuidador. */
public class MainActivity extends AppCompatActivity {

    private ActivityHojeBinding ecra;
    private HojeCabecalhoBinding cabecalho;
    private HojeRodapeBinding rodape;
    private TomaAdapter adaptador;
    private FirestoreRepository.Registo registo;
    private Toma tomaAgora; // a que está no cartão
    private String letraAplicada;

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!new PrefsHelper(this).temPerfilAtivo()) {
            startActivity(new Intent(this, PerfisActivity.class));
            finish();
            return;
        }
        letraAplicada = tamanhoDaLetra();
        ecra = ActivityHojeBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        // a lista leva o cartão em cima e a semana no fim
        cabecalho = HojeCabecalhoBinding.inflate(getLayoutInflater(), ecra.lista, false);
        rodape = HojeRodapeBinding.inflate(getLayoutInflater(), ecra.lista, false);
        ecra.lista.addHeaderView(cabecalho.getRoot(), null, false);
        ecra.lista.addFooterView(rodape.getRoot(), null, false);
        adaptador = new TomaAdapter(this);
        ecra.lista.setAdapter(adaptador);

        BarraNavegacao.configurar(this, ecra.barra, R.id.nav_hoje);
        cabecalho.btnJaTomei.setOnClickListener(v -> jaTomei());
        rodape.getRoot().setOnClickListener(v -> startActivity(new Intent(this, HistoricoActivity.class)));
    }

    /** Em tempo real: o ecrã atualiza-se sempre que uma toma muda (alarme, notificação ou este botão). */
    @Override
    protected void onStart() {
        super.onStart();
        // o Hoje fica aberto por baixo dos outros ecrãs: se a letra mudou no ecrã 07, volta a abrir com a nova
        if (!letraAplicada.equals(tamanhoDaLetra())) {
            recreate();
            return;
        }
        registo = FirestoreRepository.get().ouvirTomasDoDia(this::mostrar);
        mostrarCuidador();
    }

    @Override
    protected void onStop() {
        if (registo != null) registo.remover();
        super.onStop();
    }

    private String tamanhoDaLetra() {
        return getSharedPreferences("prefs_lembrete", MODE_PRIVATE).getString("tamanhoLetra", "A");
    }

    private void mostrar(List<Toma> tomas) {
        FirestoreRepository.get().obterMedicamentos(medicamentos -> {
            Map<String, Medicamento> porId = new HashMap<>();
            for (Medicamento m : medicamentos) porId.put(m.id, m);
            aplicar(tomas, porId);
        });
    }

    private void aplicar(List<Toma> tomas, Map<String, Medicamento> medicamentos) {
        long agora = System.currentTimeMillis();
        cabecalho.txtSaudacao.setText(saudacao());
        cabecalho.txtData.setText(Texto.dataLonga(agora));

        // a primeira por tomar que já está na hora (ou a menos de 20 min) vai para o cartão; as outras para a lista
        tomaAgora = null;
        List<Toma> faltam = new ArrayList<>();
        for (Toma t : tomas) {
            boolean porTomar = "AGENDADA".equals(t.estado) || "ATRASADA".equals(t.estado);
            if (!porTomar) continue;
            if (tomaAgora == null && t.horaPrevista <= agora + 20 * 60_000L) tomaAgora = t;
            else faltam.add(t);
        }

        if (tomaAgora == null) {
            cabecalho.cartaoAgora.setVisibility(View.GONE);
        } else {
            int etiqueta = "ATRASADA".equals(tomaAgora.estado) ? R.string.hoje_atrasada
                    : tomaAgora.horaPrevista > agora ? R.string.hoje_em_breve : R.string.hoje_agora;
            Medicamento m = medicamentos.get(tomaAgora.medicamentoId);
            cabecalho.txtEtiqueta.setText(getString(etiqueta, Texto.hora(this, tomaAgora.horaPrevista)));
            cabecalho.txtNomeAgora.setText(tomaAgora.nomeMedicamento);
            cabecalho.txtDoseAgora.setText(m == null ? "" : Texto.dose(m));
            cabecalho.cartaoAgora.setVisibility(View.VISIBLE);
        }
        cabecalho.txtAindaFalta.setVisibility(faltam.isEmpty() ? View.GONE : View.VISIBLE);
        cabecalho.txtSemTomas.setVisibility(tomaAgora == null && faltam.isEmpty() ? View.VISIBLE : View.GONE);
        adaptador.definir(faltam, medicamentos);

        FirestoreRepository.get().obterTomasEntre(ScoreCalculator.inicioDaSemana(agora),
                ScoreCalculator.fimDaSemana(agora), semana -> {
                    ScoreCalculator.Resumo r = ScoreCalculator.calcular(semana, agora);
                    rodape.txtSemana.setText(getString(R.string.hoje_semana, r.tomadas, r.total));
                });
    }

    /** "Já tomei": regista a toma (parte da Pessoa A) e acaba os avisos dela (parte B). */
    private void jaTomei() {
        if (tomaAgora == null) return;
        int desvioMin = Math.round((System.currentTimeMillis() - tomaAgora.horaPrevista) / 60_000f);
        FirestoreRepository.get().confirmarToma(tomaAgora.id, tomaAgora.medicamentoId, desvioMin);
        AlarmScheduler.cancelarAvisos(this, tomaAgora.id);
    }

    private void mostrarCuidador() {
        SharedPreferences prefs = getSharedPreferences("prefs_lembrete", MODE_PRIVATE);
        String telefone = prefs.getString("cuidadorTelefone", "").trim();
        String nome = prefs.getString("cuidadorNome", "").trim();
        if (telefone.isEmpty()) {
            ecra.btnLigar.setVisibility(View.GONE);
            return;
        }
        ecra.btnLigar.setText(nome.isEmpty() ? getString(R.string.hoje_ligar_cuidador)
                : getString(R.string.hoje_ligar, nome));
        ecra.btnLigar.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + telefone))));
        ecra.btnLigar.setVisibility(View.VISIBLE);
    }

    private String saudacao() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return getString(hora < 12 ? R.string.hoje_bom_dia : hora < 20 ? R.string.hoje_boa_tarde : R.string.hoje_boa_noite);
    }
}
