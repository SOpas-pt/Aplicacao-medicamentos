package pt.ubi.pdm.lembrete.ui.mais;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.TesteActivity;
import pt.ubi.pdm.lembrete.analise.Stock;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.data.PrefsHelper;
import pt.ubi.pdm.lembrete.databinding.ActivityMaisBinding;
import pt.ubi.pdm.lembrete.ui.BarraNavegacao;
import pt.ubi.pdm.lembrete.ui.registo.PerfisActivity;
import pt.ubi.pdm.lembrete.util.Letra;

/** Ecrã 07: Mais. Histórico, compras, contacto do cuidador, tamanho da letra e trocar de pessoa. */
public class MaisActivity extends AppCompatActivity {

    private ActivityMaisBinding ecra;
    private SharedPreferences prefs;

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityMaisBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());
        prefs = getSharedPreferences(PrefsHelper.FICHEIRO, MODE_PRIVATE);

        BarraNavegacao.configurar(this, ecra.barra, R.id.nav_mais);
        ecra.cartaoHistorico.setOnClickListener(v -> startActivity(new Intent(this, HistoricoActivity.class)));
        ecra.cartaoCompras.setOnClickListener(v -> startActivity(new Intent(this, ComprasActivity.class)));
        ecra.btnAlterar.setOnClickListener(v -> alterarContacto());
        ecra.btnPainelTeste.setOnClickListener(v -> startActivity(new Intent(this, TesteActivity.class)));

        // PESSOA A: trocar de pessoa (volta ao ecrã "Quem está a utilizar?")
        ecra.btnTrocarPerfil.setOnClickListener(v -> {
            new PrefsHelper(this).sairDoPerfil();
            Intent i = new Intent(this, PerfisActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });

        String tamanho = prefs.getString(PrefsHelper.TAMANHO_LETRA, "A");
        ecra.grupoLetra.check("A++".equals(tamanho) ? R.id.btnLetraAmaismais
                : "A+".equals(tamanho) ? R.id.btnLetraAmais : R.id.btnLetraA);
        ecra.grupoLetra.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!marcado) return;
            String novo = id == R.id.btnLetraAmaismais ? "A++" : id == R.id.btnLetraAmais ? "A+" : "A";
            if (!novo.equals(prefs.getString(PrefsHelper.TAMANHO_LETRA, "A"))) {
                prefs.edit().putString(PrefsHelper.TAMANHO_LETRA, novo).apply();
                recreate(); // o ecrã volta a abrir com a letra nova
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarContacto();
        FirestoreRepository.get().obterMedicamentos(medicamentos -> {
            int aAcabar = 0;
            for (Medicamento m : medicamentos) if (m.ativo && Stock.aAcabar(m)) aAcabar++;
            ecra.txtNumeroCompras.setText(String.valueOf(aAcabar));
            ecra.txtNumeroCompras.setVisibility(aAcabar > 0 ? View.VISIBLE : View.GONE);
        });
    }

    private void mostrarContacto() {
        String nome = prefs.getString(PrefsHelper.CUIDADOR_NOME, "").trim();
        String telefone = prefs.getString(PrefsHelper.CUIDADOR_TELEFONE, "").trim();
        ecra.txtNomeCuidador.setText(nome.isEmpty() ? getString(R.string.mais_sem_cuidador) : nome);
        ecra.txtTelemovelCuidador.setText(telefone.isEmpty() ? getString(R.string.mais_sem_telemovel) : telefone);

        // a parte B só envia o SMS aos 45 minutos se houver número
        boolean ligado = !telefone.isEmpty();
        ecra.txtEstadoSms.setText(ligado ? R.string.mais_ligado : R.string.mais_desligado);
        ecra.txtEstadoSms.setBackgroundResource(ligado ? R.drawable.pilula_verde : R.drawable.pilula_cinzenta);
    }

    private void alterarContacto() {
        int margem = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(margem, margem / 2, margem, 0);

        EditText nome = new EditText(this);
        nome.setHint(R.string.mais_dialogo_nome);
        nome.setText(prefs.getString(PrefsHelper.CUIDADOR_NOME, ""));
        EditText telemovel = new EditText(this);
        telemovel.setHint(R.string.mais_dialogo_telemovel);
        telemovel.setInputType(InputType.TYPE_CLASS_PHONE);
        telemovel.setText(prefs.getString(PrefsHelper.CUIDADOR_TELEFONE, ""));
        caixa.addView(nome);
        caixa.addView(telemovel);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mais_alterar)
                .setView(caixa)
                .setPositiveButton(R.string.mais_guardar, (d, w) -> {
                    // PESSOA A: guarda no perfil aberto (telemóvel e Firestore)
                    String n = nome.getText().toString().trim();
                    String t = telemovel.getText().toString().trim();
                    new PrefsHelper(this).atualizarCuidadorDoPerfilAtivo(n, t);
                    FirestoreRepository.get().atualizarCuidadorDoPerfilAtivo(n, t);
                    mostrarContacto();
                })
                .setNegativeButton(R.string.mais_cancelar, null)
                .show();
    }
}