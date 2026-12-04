package pt.ubi.pdm.lembrete.ui.medicamentos;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;
import java.util.List;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.analise.Stock;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityMedicamentosBinding;
import pt.ubi.pdm.lembrete.databinding.ItemMedicamentoBinding;
import pt.ubi.pdm.lembrete.ui.BarraNavegacao;
import pt.ubi.pdm.lembrete.util.Letra;
import pt.ubi.pdm.lembrete.util.Texto;

/**
 * Ecrã 06: Medicamentos (Pessoa A).
 * Um cartão por medicamento do perfil aberto: nome, dose, horas e quantos restam.
 * A lista atualiza-se sozinha (snapshot listener do Firestore), por exemplo quando uma toma desconta o stock.
 */
public class MedicamentosActivity extends AppCompatActivity {

    private ActivityMedicamentosBinding ecra;
    private MedicamentoAdapter adaptador;
    private FirestoreRepository.Registo registo;

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityMedicamentosBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());
        BarraNavegacao.configurar(this, ecra.barra, R.id.nav_medicamentos);

        adaptador = new MedicamentoAdapter(this);
        ecra.lista.setAdapter(adaptador);
        ecra.lista.setOnItemClickListener((pai, v, posicao, id) -> abrirDetalhe(adaptador.getItem(posicao)));

        // ecrãs 08-10
        ecra.btnAdicionar.setOnClickListener(v ->
                startActivity(new Intent(this, AdicionarActivity.class)));
    }

    /** Começa a ouvir as mudanças quando o ecrã aparece... */
    @Override
    protected void onStart() {
        super.onStart();
        registo = FirestoreRepository.get().ouvirMedicamentos(this::mostrar);
    }

    /** ...e deixa de ouvir quando sai (não gasta rede nem bateria em segundo plano). */
    @Override
    protected void onStop() {
        super.onStop();
        if (registo != null) registo.remover();
        registo = null;
    }

    private void mostrar(List<Medicamento> medicamentos) {
        adaptador.clear();
        adaptador.addAll(medicamentos);

        int aAcabar = 0;
        for (Medicamento m : medicamentos) if (m.ativo && Stock.aAcabar(m)) aAcabar++;

        if (medicamentos.isEmpty()) {
            ecra.txtResumo.setText("");
        } else {
            String texto = medicamentos.size() == 1 ? "1 medicamento" : medicamentos.size() + " medicamentos";
            if (aAcabar > 0) texto += " · " + aAcabar + " a acabar";
            ecra.txtResumo.setText(texto);
        }
        ecra.txtVazio.setVisibility(medicamentos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Ecrã 11: detalhe do medicamento. */
    private void abrirDetalhe(Medicamento m) {
        Intent i = new Intent(this, DetalheActivity.class);
        i.putExtra(DetalheActivity.EXTRA_MED_ID, m.id);
        startActivity(i);
    }

    /** Os cartões dos medicamentos (ListView + ArrayAdapter, como no Lab 8). */
    private static class MedicamentoAdapter extends ArrayAdapter<Medicamento> {

        MedicamentoAdapter(Context ctx) {
            super(ctx, 0);
        }

        @NonNull
        @Override
        public View getView(int posicao, View reaproveitada, @NonNull ViewGroup pai) {
            ItemMedicamentoBinding item = reaproveitada == null
                    ? ItemMedicamentoBinding.inflate(LayoutInflater.from(getContext()), pai, false)
                    : ItemMedicamentoBinding.bind(reaproveitada);
            Medicamento m = getItem(posicao);

            item.txtNome.setText((m.nome + " " + (m.dosagem == null ? "" : m.dosagem)).trim());
            item.txtDose.setText(Texto.dose(m));
            item.txtHoras.setText(m.horarios.isEmpty() ? "Sem horas marcadas" : String.join("  ·  ", m.horarios));

            String stock = new DecimalFormat("0.##").format(m.stock);
            if (!m.ativo) {
                // lembretes em pausa (ecrã 11)
                item.txtStock.setText("Em pausa · restam " + stock);
                item.txtStock.setBackgroundResource(R.drawable.pilula_cinzenta);
            } else if (Stock.aAcabar(m)) {
                double dias = Stock.diasRestantes(m);
                item.txtStock.setText(dias < 1 ? "A acabar · restam " + stock
                        : "A acabar · restam " + stock + " (" + Math.round(dias) + " dias)");
                item.txtStock.setBackgroundResource(R.drawable.pilula_laranja);
            } else {
                double dias = Stock.diasRestantes(m);
                item.txtStock.setText(dias == Double.MAX_VALUE ? "Restam " + stock
                        : "Restam " + stock + " · dá para " + Math.round(dias) + " dias");
                item.txtStock.setBackgroundResource(R.drawable.pilula_verde);
            }

            // em pausa: cartão mais apagado
            item.cartao.setAlpha(m.ativo ? 1f : 0.6f);
            return item.getRoot();
        }
    }
}