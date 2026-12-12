package pt.ubi.pdm.lembrete.ui.mais;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.analise.RelatorioPdf;
import pt.ubi.pdm.lembrete.analise.ScoreCalculator;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Toma;
import pt.ubi.pdm.lembrete.databinding.ActivityHistoricoBinding;
import pt.ubi.pdm.lembrete.databinding.HistoricoCabecalhoBinding;
import pt.ubi.pdm.lembrete.databinding.HistoricoTomadasBinding;
import pt.ubi.pdm.lembrete.databinding.ItemDiaBinding;
import pt.ubi.pdm.lembrete.databinding.ItemOcorrenciaBinding;
import pt.ubi.pdm.lembrete.databinding.ItemTomadaBinding;
import pt.ubi.pdm.lembrete.util.Letra;
import pt.ubi.pdm.lembrete.util.Texto;

/**
 * Ecrã 15: Histórico da semana (score, dias, esquecimentos e atrasos), os medicamentos tomados
 * e o relatório para o médico.
 */
public class HistoricoActivity extends AppCompatActivity {

    private static final String[] DIAS = {"Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"};

    private ActivityHistoricoBinding ecra;
    private HistoricoCabecalhoBinding cabecalho;
    private HistoricoTomadasBinding rodapeTomadas;   // "Medicamentos tomados" (fundo da lista)
    private OcorrenciaAdapter adaptador;
    private long inicio, fim;
    private List<Toma> tomas = new ArrayList<>();
    private ScoreCalculator.Resumo resumo;

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ecra = ActivityHistoricoBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        cabecalho = HistoricoCabecalhoBinding.inflate(getLayoutInflater(), ecra.lista, false);
        ecra.lista.addHeaderView(cabecalho.getRoot(), null, false);
        // lista dos medicamentos tomados, no fim do ecrã
        rodapeTomadas = HistoricoTomadasBinding.inflate(getLayoutInflater(), ecra.lista, false);
        ecra.lista.addFooterView(rodapeTomadas.getRoot(), null, false);
        adaptador = new OcorrenciaAdapter(this);
        ecra.lista.setAdapter(adaptador);

        ecra.txtVoltar.setOnClickListener(v -> finish());
        ecra.btnPdf.setOnClickListener(v -> gerarPdf());
        ecra.btnResumo.setOnClickListener(v -> enviarResumo());
    }

    @Override
    protected void onStart() {
        super.onStart();
        long agora = System.currentTimeMillis();
        inicio = ScoreCalculator.inicioDaSemana(agora);
        fim = ScoreCalculator.fimDaSemana(agora);
        FirestoreRepository.get().obterTomasEntre(inicio, fim, lista -> {
            tomas = lista;
            resumo = ScoreCalculator.calcular(lista, agora);
            mostrar(agora);
        });
    }

    private void mostrar(long agora) {
        cabecalho.txtDeTomas.setText(getString(R.string.hist_de, resumo.tomadas, resumo.total));
        cabecalho.txtScore.setText(getString(R.string.hist_score, resumo.score));
        cabecalho.txtDesvio.setVisibility(resumo.tomadas == 0 ? View.GONE : View.VISIBLE);
        cabecalho.txtDesvio.setText(getString(R.string.hist_desvio, Math.round(resumo.desvioMedioMin)));

        // faixa Seg ... Dom: ✓ tudo a horas, ! atraso, ✕ esquecimento
        cabecalho.faixaDias.removeAllViews();
        for (int i = 0; i < 7; i++) {
            long diaInicio = ScoreCalculator.inicioDoDia(inicio, i);
            long diaFim = ScoreCalculator.inicioDoDia(inicio, i + 1);
            List<Toma> doDia = new ArrayList<>();
            for (Toma t : tomas) if (t.horaPrevista >= diaInicio && t.horaPrevista < diaFim) doDia.add(t);
            ItemDiaBinding dia = ItemDiaBinding.inflate(getLayoutInflater(), cabecalho.faixaDias, false);
            dia.txtDia.setText(DIAS[i]);
            pintar(dia.txtCirculo, diaInicio > agora ? ScoreCalculator.DIA_VAZIO
                    : ScoreCalculator.estadoDoDia(doDia, agora));
            cabecalho.faixaDias.addView(dia.getRoot());
        }

        adaptador.clear();
        adaptador.addAll(resumo.ocorrencias);
        cabecalho.txtSemOcorrencias.setVisibility(resumo.ocorrencias.isEmpty() ? View.VISIBLE : View.GONE);

        mostrarTomadas();
    }

    /** "Medicamentos tomados": as tomas feitas esta semana, do dia mais recente para o mais antigo. */
    private void mostrarTomadas() {
        LinearLayout lista = rodapeTomadas.listaTomadas;
        lista.removeAllViews();

        List<Toma> tomadas = new ArrayList<>();
        for (Toma t : tomas) if ("TOMADA".equals(t.estado)) tomadas.add(t);
        Collections.sort(tomadas, (a, b) -> Long.compare(b.horaPrevista, a.horaPrevista));
        rodapeTomadas.txtNenhumaTomada.setVisibility(tomadas.isEmpty() ? View.VISIBLE : View.GONE);

        int dp = (int) getResources().getDisplayMetrics().density;
        String diaAnterior = "";
        for (Toma t : tomadas) {
            // título do dia, ex.: "Quinta-feira, 11 de dezembro"
            String dia = Texto.dataLonga(t.horaPrevista);
            if (!dia.equals(diaAnterior)) {
                TextView titulo = new TextView(this);
                titulo.setText(dia);
                titulo.setTextSize(19);
                titulo.setTypeface(null, Typeface.BOLD);
                titulo.setTextColor(0xFF17181C);
                titulo.setPadding(0, 16 * dp, 0, 4 * dp);
                lista.addView(titulo);
                diaAnterior = dia;
            }
            // uma linha por toma
            ItemTomadaBinding linha = ItemTomadaBinding.inflate(getLayoutInflater(), lista, false);
            linha.txtHora.setText(Texto.hora(this, t.horaPrevista));
            linha.txtNome.setText(t.nomeMedicamento);
            linha.txtQuando.setText(quandoFoiTomado(t));
            lista.addView(linha.getRoot());
        }
    }

    /** Ex.: "Tomado às 09:32 · 32 min depois" ou "Tomado às 14:05 · a horas". */
    private String quandoFoiTomado(Toma t) {
        String texto = t.horaConfirmada > 0 ? "Tomado às " + Texto.hora(this, t.horaConfirmada) : "Tomado";
        int d = t.desvioMin;
        if (Math.abs(d) <= ScoreCalculator.LIMITE_ATRASO_MIN) return texto + " · a horas";
        return texto + (d > 0 ? " · " + d + " min depois" : " · " + (-d) + " min antes");
    }

    private static void pintar(TextView circulo, int estado) {
        switch (estado) {
            case ScoreCalculator.DIA_OK:
                circulo.setBackgroundResource(R.drawable.dia_ok);
                circulo.setTextColor(0xFFFFFFFF);
                circulo.setText("✓");
                break;
            case ScoreCalculator.DIA_ATRASO:
                circulo.setBackgroundResource(R.drawable.dia_atraso);
                circulo.setTextColor(0xFF17181C);
                circulo.setText("!");
                break;
            case ScoreCalculator.DIA_FALHA:
                circulo.setBackgroundResource(R.drawable.dia_falha);
                circulo.setTextColor(0xFFB3261E);
                circulo.setText("✕");
                break;
            default:
                circulo.setBackgroundResource(R.drawable.dia_vazio);
                circulo.setText("");
        }
    }

    /** Resumo por texto para o cuidador (ACTION_SEND: a pessoa escolhe a app). */
    private void enviarResumo() {
        int esquecidas = 0;
        for (ScoreCalculator.Ocorrencia o : resumo.ocorrencias) if (o.esquecida) esquecidas++;
        String texto = getString(R.string.hist_resumo_texto, resumo.tomadas, resumo.total, resumo.score,
                esquecidas, Math.round(resumo.desvioMedioMin));
        startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto),
                getString(R.string.hist_enviar)));
    }

    /** Guarda o PDF nas Transferências e oferece-o para enviar. */
    private void gerarPdf() {
        String nome = "Relatorio_Lembrete_" + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(new Date()) + ".pdf";
        ContentValues valores = new ContentValues();
        valores.put(MediaStore.Downloads.DISPLAY_NAME, nome);
        valores.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores);
        try (OutputStream saida = getContentResolver().openOutputStream(uri)) {
            String pessoa = getSharedPreferences("prefs_lembrete", MODE_PRIVATE).getString("nome", "");
            RelatorioPdf.gerar(pessoa, inicio, fim, resumo, tomas, saida);
        } catch (IOException | RuntimeException e) {
            Toast.makeText(this, R.string.hist_pdf_erro, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, getString(R.string.hist_pdf_guardado, nome), Toast.LENGTH_LONG).show();
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("application/pdf")
                        .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                getString(R.string.hist_enviar)));
    }

    /** Os esquecimentos e atrasos da semana (ListView + ArrayAdapter, como no Lab 8). */
    private static class OcorrenciaAdapter extends ArrayAdapter<ScoreCalculator.Ocorrencia> {

        OcorrenciaAdapter(Context ctx) {
            super(ctx, 0);
        }

        @Override
        public View getView(int posicao, View reaproveitada, ViewGroup pai) {
            ItemOcorrenciaBinding item = reaproveitada == null
                    ? ItemOcorrenciaBinding.inflate(LayoutInflater.from(getContext()), pai, false)
                    : ItemOcorrenciaBinding.bind(reaproveitada);
            ScoreCalculator.Ocorrencia o = getItem(posicao);
            Toma t = o.toma;
            int cor = o.esquecida ? 0xFFB3261E : 0xFFB54708;

            item.cartao.setStrokeColor(cor);
            item.txtTitulo.setTextColor(cor);
            item.txtTitulo.setText(getContext().getString(o.esquecida ? R.string.hist_esqueceu : R.string.hist_atrasado,
                    Texto.diaDaSemana(t.horaPrevista), Texto.hora(getContext(), t.horaPrevista)));
            item.txtNome.setText(o.esquecida ? t.nomeMedicamento
                    : getContext().getString(R.string.hist_tomada_depois, t.nomeMedicamento, Math.abs(t.desvioMin)));
            item.txtNota.setText(R.string.hist_invulgar);
            item.txtNota.setVisibility(o.invulgar ? View.VISIBLE : View.GONE);
            return item.getRoot();
        }
    }
}