package pt.ubi.pdm.lembrete.ui.medicamentos;

import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.alarmes.AlarmScheduler;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.util.Letra;

/**
 * Ecrãs 08, 09 e 10 - adicionar medicamento em 3 passos, uma pergunta de cada vez.
 * No fim grava no Firestore (no perfil aberto) e marca os alarmes (parte B).
 */
public class AdicionarActivity extends AppCompatActivity {

    private int passo = 1;
    private View passo1, passo2, passo3;
    private TextView tvPasso, tvResumo;
    private EditText etNome, etDosagem, etOutraQtd, etStock;
    private RadioGroup rgFormato, rgQuantidade, rgInstrucao;
    private CheckBox cbManha, cbAlmoco, cbJantar, cbDeitar;
    private Button btnSeguinte;
    private final List<String> outrasHoras = new ArrayList<>();

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));   // tamanho de letra escolhido no ecrã 07
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_adicionar);

        passo1 = findViewById(R.id.passo1);
        passo2 = findViewById(R.id.passo2);
        passo3 = findViewById(R.id.passo3);
        tvPasso = findViewById(R.id.tvPasso);
        tvResumo = findViewById(R.id.tvResumo);
        etNome = findViewById(R.id.etNome);
        etDosagem = findViewById(R.id.etDosagem);
        etOutraQtd = findViewById(R.id.etOutraQtd);
        etStock = findViewById(R.id.etStock);
        rgFormato = findViewById(R.id.rgFormato);
        rgQuantidade = findViewById(R.id.rgQuantidade);
        rgInstrucao = findViewById(R.id.rgInstrucao);
        cbManha = findViewById(R.id.cbManha);
        cbAlmoco = findViewById(R.id.cbAlmoco);
        cbJantar = findViewById(R.id.cbJantar);
        cbDeitar = findViewById(R.id.cbDeitar);
        btnSeguinte = findViewById(R.id.btnSeguinte);

        findViewById(R.id.btnVoltar).setOnClickListener(v -> voltar());
        btnSeguinte.setOnClickListener(v -> seguinte());

        // "Outro" mostra a caixa para escrever a quantidade
        rgQuantidade.setOnCheckedChangeListener((grupo, escolhido) ->
                etOutraQtd.setVisibility(escolhido == R.id.rbOutra ? View.VISIBLE : View.GONE));

        // o resumo do passo 3 atualiza-se sempre que se escolhe uma hora
        CheckBox[] caixas = {cbManha, cbAlmoco, cbJantar, cbDeitar};
        for (CheckBox cb : caixas) {
            cb.setOnCheckedChangeListener((botao, marcado) -> atualizarResumo());
        }
        findViewById(R.id.btnOutraHora).setOnClickListener(v ->
                new TimePickerDialog(this, (relogio, hora, minuto) -> {
                    String texto = String.format(Locale.ROOT, "%02d:%02d", hora, minuto);
                    if (!outrasHoras.contains(texto)) outrasHoras.add(texto);
                    atualizarResumo();
                }, 12, 0, true).show());

        // o botão "voltar" do telemóvel volta um passo atrás
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                voltar();
            }
        });

        mostrarPasso();
    }

    private void voltar() {
        if (passo > 1) {
            passo--;
            mostrarPasso();
        } else {
            finish();
        }
    }

    private void seguinte() {
        if (!passoValido()) return;
        if (passo < 3) {
            passo++;
            mostrarPasso();
        } else {
            guardar();
        }
    }

    private void mostrarPasso() {
        passo1.setVisibility(passo == 1 ? View.VISIBLE : View.GONE);
        passo2.setVisibility(passo == 2 ? View.VISIBLE : View.GONE);
        passo3.setVisibility(passo == 3 ? View.VISIBLE : View.GONE);
        tvPasso.setText("Passo " + passo + " de 3");
        btnSeguinte.setText(passo == 3 ? "Guardar medicamento" : "Continuar");
        if (passo == 3) atualizarResumo();
    }

    /** Mostra um erro no campo em falta e não deixa avançar. */
    private boolean passoValido() {
        if (passo == 1 && etNome.getText().toString().trim().isEmpty()) {
            etNome.setError("Escreva o nome do medicamento");
            return false;
        }
        if (passo == 2) {
            if (quantidade() <= 0) {
                etOutraQtd.setError("Escreva a quantidade");
                return false;
            }
            if (numero(etStock) < 0) {
                etStock.setError("Escreva quantos tem em casa");
                return false;
            }
        }
        if (passo == 3 && horarios().isEmpty()) {
            Toast.makeText(this, "Escolha pelo menos uma hora", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void atualizarResumo() {
        List<String> horas = horarios();
        tvResumo.setText(horas.isEmpty()
                ? "Escolha pelo menos uma hora."
                : "Vai ser avisado todos os dias às " + String.join(", ", horas) + ".");
    }

    /** As horas escolhidas, sem repetidas e por ordem ("08:00", "13:30"...). */
    private List<String> horarios() {
        TreeSet<String> horas = new TreeSet<>(outrasHoras);
        if (cbManha.isChecked()) horas.add("08:00");
        if (cbAlmoco.isChecked()) horas.add("13:00");
        if (cbJantar.isChecked()) horas.add("20:00");
        if (cbDeitar.isChecked()) horas.add("22:00");
        return new ArrayList<>(horas);
    }

    private double quantidade() {
        int escolhido = rgQuantidade.getCheckedRadioButtonId();
        if (escolhido == R.id.rbMeio) return 0.5;
        if (escolhido == R.id.rbUm) return 1;
        if (escolhido == R.id.rbDois) return 2;
        return numero(etOutraQtd);
    }

    private String formato() {
        int escolhido = rgFormato.getCheckedRadioButtonId();
        if (escolhido == R.id.rbCapsula) return "cápsula";
        if (escolhido == R.id.rbGotas) return "gota";
        if (escolhido == R.id.rbXarope) return "ml";
        return "comprimido";
    }

    private String instrucao() {
        int escolhido = rgInstrucao.getCheckedRadioButtonId();
        if (escolhido == R.id.rbJejum) return "em jejum";
        if (escolhido == R.id.rbTantoFaz) return "";
        return "depois de comer";
    }

    /** Lê um número de um campo; vazio conta como 0, texto inválido como -1. */
    private static double numero(EditText campo) {
        String texto = campo.getText().toString().trim().replace(',', '.');
        if (texto.isEmpty()) return 0;
        try {
            return Double.parseDouble(texto);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Ecrã 10 "Guardar": grava no Firestore e marca os alarmes. */
    private void guardar() {
        Medicamento m = new Medicamento();
        m.nome = etNome.getText().toString().trim();
        m.dosagem = etDosagem.getText().toString().trim();
        m.formato = formato();
        m.quantidadePorToma = quantidade();
        m.instrucao = instrucao();
        m.stock = Math.max(0, numero(etStock));
        m.horarios.addAll(horarios());

        // o id (e o perfil) ficam preenchidos logo, por isso os alarmes podem ser marcados a seguir
        FirestoreRepository.get().adicionarMedicamento(m, novoId -> { });
        AlarmScheduler.agendarMedicamento(this, m);

        Toast.makeText(this, m.nome + " guardado. Avisos às " + String.join(", ", m.horarios),
                Toast.LENGTH_LONG).show();
        finish();
    }
}