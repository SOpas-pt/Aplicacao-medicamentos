package pt.ubi.pdm.lembrete.ui.mais;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.analise.Stock;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityComprasBinding;
import pt.ubi.pdm.lembrete.databinding.ComprasCabecalhoBinding;
import pt.ubi.pdm.lembrete.databinding.ComprasRodapeBinding;
import pt.ubi.pdm.lembrete.databinding.ItemCompraBinding;
import pt.ubi.pdm.lembrete.util.Letra;

/** Ecrã 16: Compras. Os medicamentos que estão a acabar e a lista para enviar por WhatsApp ou SMS. */
public class ComprasActivity extends AppCompatActivity {

    private ActivityComprasBinding ecra;
    private ComprasCabecalhoBinding cabecalho;
    private ComprasRodapeBinding rodape;
    private CompraAdapter adaptador;
    private final List<Medicamento> aAcabar = new ArrayList<>();

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityComprasBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        cabecalho = ComprasCabecalhoBinding.inflate(getLayoutInflater(), ecra.lista, false);
        rodape = ComprasRodapeBinding.inflate(getLayoutInflater(), ecra.lista, false);
        ecra.lista.addHeaderView(cabecalho.getRoot(), null, false);
        ecra.lista.addFooterView(rodape.getRoot(), null, false);
        adaptador = new CompraAdapter(this);
        ecra.lista.setAdapter(adaptador);

        ecra.txtVoltar.setOnClickListener(v -> finish());
        ecra.btnWhatsapp.setOnClickListener(v -> porWhatsapp());
        ecra.btnSms.setOnClickListener(v -> porSms());
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirestoreRepository.get().obterMedicamentos(medicamentos -> {
            aAcabar.clear();
            List<Medicamento> outros = new ArrayList<>();
            for (Medicamento m : medicamentos) {
                if (!m.ativo) continue;
                if (Stock.aAcabar(m)) aAcabar.add(m);
                else outros.add(m);
            }
            Collections.sort(aAcabar, (a, b) -> Double.compare(Stock.diasRestantes(a), Stock.diasRestantes(b)));

            adaptador.clear();
            adaptador.addAll(aAcabar);
            cabecalho.txtSubtitulo.setText(aAcabar.isEmpty() ? R.string.compras_nenhum : R.string.compras_subtitulo);
            ecra.btnWhatsapp.setEnabled(!aAcabar.isEmpty());
            ecra.btnSms.setEnabled(!aAcabar.isEmpty());
            mostrarOutros(outros);
        });
    }

    /** "Os outros 2 ainda chegam para mais de 2 semanas". */
    private void mostrarOutros(List<Medicamento> outros) {
        if (outros.isEmpty()) {
            rodape.txtOutros.setText("");
            return;
        }
        double minimo = Double.MAX_VALUE;
        for (Medicamento m : outros) minimo = Math.min(minimo, Stock.diasRestantes(m));
        rodape.txtOutros.setText(minimo >= 14
                ? getString(R.string.compras_outros_semanas, outros.size(), (int) (minimo / 7))
                : getString(R.string.compras_outros_dias, outros.size(), (int) minimo));
    }

    private String texto() {
        StringBuilder lista = new StringBuilder(getString(R.string.compras_lista_titulo));
        for (Medicamento m : aAcabar) {
            lista.append("\n- ").append((m.nome + " " + m.dosagem).trim())
                    .append(" (restam ").append(new DecimalFormat("0.##").format(m.stock)).append(")");
        }
        return lista.toString();
    }

    /** ACTION_SEND dirigido ao WhatsApp; sem ele instalado, deixa escolher a app. */
    private void porWhatsapp() {
        Intent envio = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto());
        try {
            startActivity(new Intent(envio).setPackage("com.whatsapp"));
        } catch (ActivityNotFoundException e) {
            startActivity(Intent.createChooser(envio, getString(R.string.compras_enviar)));
        }
    }

    private void porSms() {
        Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", texto());
        try {
            startActivity(sms);
        } catch (ActivityNotFoundException e) {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, texto()), getString(R.string.compras_enviar)));
        }
    }

    /** Os medicamentos a acabar (ListView + ArrayAdapter, como no Lab 8). */
    private static class CompraAdapter extends ArrayAdapter<Medicamento> {

        CompraAdapter(Context ctx) {
            super(ctx, 0);
        }

        @Override
        public View getView(int posicao, View reaproveitada, ViewGroup pai) {
            ItemCompraBinding item = reaproveitada == null
                    ? ItemCompraBinding.inflate(LayoutInflater.from(getContext()), pai, false)
                    : ItemCompraBinding.bind(reaproveitada);
            Medicamento m = getItem(posicao);
            double dias = Stock.diasRestantes(m);
            String stock = new DecimalFormat("0.##").format(m.stock);
            item.txtNome.setText((m.nome + " " + m.dosagem).trim());
            item.txtRestam.setText(dias < 1 ? getContext().getString(R.string.compras_restam_pouco, stock)
                    : getContext().getString(R.string.compras_restam, stock, Math.round(dias)));
            return item.getRoot();
        }
    }
}
