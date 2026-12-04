package pt.ubi.pdm.lembrete.ui.medicamentos;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DecimalFormat;

import pt.ubi.pdm.lembrete.alarmes.AlarmScheduler;
import pt.ubi.pdm.lembrete.analise.Stock;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityDetalheBinding;
import pt.ubi.pdm.lembrete.util.Letra;
import pt.ubi.pdm.lembrete.util.Texto;

/**
 * Ecrã 11: detalhe de um medicamento (Pessoa A).
 *  - "Comprei uma caixa nova": soma ao stock
 *  - "Pausar / Retomar lembretes": muda o campo ativo e desmarca/marca os alarmes (parte B)
 *  - "Apagar medicamento": cancela os alarmes e apaga do Firestore
 * Abre-se com o id do medicamento no extra EXTRA_MED_ID.
 */
public class DetalheActivity extends AppCompatActivity {

    public static final String EXTRA_MED_ID = "medId";

    private ActivityDetalheBinding ecra;
    private String medId;
    private Medicamento med;          // a versão mais recente (vem do snapshot listener)
    private FirestoreRepository.Registo registo;
    private final DecimalFormat numero = new DecimalFormat("0.##");

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityDetalheBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        medId = getIntent().getStringExtra(EXTRA_MED_ID);
        if (medId == null) {
            finish();
            return;
        }

        ecra.txtVoltar.setOnClickListener(v -> finish());
        ecra.btnCaixaNova.setOnClickListener(v -> caixaNova());
        ecra.btnPausar.setOnClickListener(v -> pausarOuRetomar());
        ecra.btnApagar.setOnClickListener(v -> apagar());
        ativarBotoes(false);   // só depois de carregar
    }

    /** Ouve o medicamento: o ecrã atualiza-se sozinho depois de cada alteração. */
    @Override
    protected void onStart() {
        super.onStart();
        registo = FirestoreRepository.get().ouvirMedicamentos(lista -> {
            Medicamento encontrado = null;
            for (Medicamento m : lista) if (medId.equals(m.id)) encontrado = m;
            if (encontrado == null) {
                // foi apagado (aqui ou noutro sítio)
                if (med != null) finish();
                else ecra.txtNome.setText("Medicamento não encontrado");
                return;
            }
            med = encontrado;
            mostrar();
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (registo != null) registo.remover();
        registo = null;
    }

    private void mostrar() {
        ecra.txtNome.setText((med.nome + " " + (med.dosagem == null ? "" : med.dosagem)).trim());
        ecra.txtDose.setText(Texto.dose(med));
        ecra.txtHoras.setText(med.horarios.isEmpty() ? "Sem horas marcadas" : String.join("  ·  ", med.horarios));

        String stock = numero.format(med.stock);
        double dias = Stock.diasRestantes(med);
        String texto = dias == Double.MAX_VALUE ? "Restam " + stock
                : "Restam " + stock + " · dá para " + Math.round(Math.floor(dias)) + " dias";
        if (med.ativo && Stock.aAcabar(med)) texto += "\nEstá a acabar: compre uma caixa nova.";
        ecra.txtStock.setText(texto);

        ecra.txtPausa.setVisibility(med.ativo ? View.GONE : View.VISIBLE);
        ecra.btnPausar.setText(med.ativo ? "Pausar lembretes" : "Retomar lembretes");
        ativarBotoes(true);
    }

    private void ativarBotoes(boolean ativos) {
        ecra.btnCaixaNova.setEnabled(ativos);
        ecra.btnPausar.setEnabled(ativos);
        ecra.btnApagar.setEnabled(ativos);
    }

    /** Pergunta quantos vêm na caixa e soma ao stock. */
    private void caixaNova() {
        EditText quantidade = new EditText(this);
        quantidade.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        quantidade.setHint("Ex.: 20");
        quantidade.setTextSize(22);
        FrameLayout caixa = new FrameLayout(this);
        int margem = (int) (20 * getResources().getDisplayMetrics().density);
        caixa.setPadding(margem, margem / 2, margem, 0);
        caixa.addView(quantidade);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Quantos vêm na caixa?")
                .setView(caixa)
                .setPositiveButton("Somar", (d, w) -> {
                    double q;
                    try {
                        q = Double.parseDouble(quantidade.getText().toString().trim().replace(',', '.'));
                    } catch (NumberFormatException e) {
                        q = 0;
                    }
                    if (q <= 0) {
                        Toast.makeText(this, "Escreva um número maior que 0", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    FirestoreRepository.get().atualizarStock(med.id, q);
                    Toast.makeText(this, "Somados " + numero.format(q), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Pausar: deixa de haver alarmes. Retomar: voltam a ser marcados. */
    private void pausarOuRetomar() {
        boolean ativo = !med.ativo;
        med.ativo = ativo;
        FirestoreRepository.get().definirAtivo(med.id, ativo);
        // agendarMedicamento tira os alarmes antigos e, se estiver ativo, marca os novos
        AlarmScheduler.agendarMedicamento(this, med);
        mostrar();
        Toast.makeText(this, ativo ? "Lembretes retomados" : "Lembretes em pausa", Toast.LENGTH_SHORT).show();
    }

    /** Pede confirmação, cancela os alarmes e apaga. */
    private void apagar() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Apagar " + med.nome + "?")
                .setMessage("Deixa de receber lembretes deste medicamento. O histórico das tomas fica guardado.")
                .setPositiveButton("Apagar", (d, w) -> {
                    AlarmScheduler.cancelarMedicamento(this, med.id);
                    FirestoreRepository.get().apagarMedicamento(med.id);
                    Toast.makeText(this, med.nome + " apagado", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}