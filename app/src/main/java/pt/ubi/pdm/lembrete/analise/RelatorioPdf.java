package pt.ubi.pdm.lembrete.analise;

import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import pt.ubi.pdm.lembrete.data.Toma;

/** O relatório para o médico: uma semana de tomas num PDF (extra do plano, com PdfDocument). */
public final class RelatorioPdf {

    private static final Locale PT = Locale.forLanguageTag("pt-PT");
    private static final int LARGURA = 595, ALTURA = 842, MARGEM = 48; // A4 em pontos

    private final PdfDocument documento = new PdfDocument();
    private final Paint normal = new Paint();
    private final Paint negrito = new Paint();
    private final Paint titulo = new Paint();
    private PdfDocument.Page pagina;
    private int numero;
    private float y;

    private RelatorioPdf() {
        normal.setTextSize(11);
        negrito.setTextSize(12);
        negrito.setFakeBoldText(true);
        titulo.setTextSize(20);
        titulo.setFakeBoldText(true);
    }

    /** Escreve o PDF em "saida". "pessoa" pode ser vazio. */
    public static void gerar(String pessoa, long inicio, long fim, ScoreCalculator.Resumo resumo,
                             List<Toma> tomas, OutputStream saida) throws IOException {
        RelatorioPdf r = new RelatorioPdf();
        SimpleDateFormat dia = new SimpleDateFormat("dd/MM/yyyy", PT);
        SimpleDateFormat linhaToma = new SimpleDateFormat("EEE dd/MM HH:mm", PT);

        r.linha("Relatório de adesão à medicação", r.titulo, 28);
        if (!pessoa.isEmpty()) r.linha("Pessoa: " + pessoa, r.normal, 16);
        r.linha("Semana de " + dia.format(new Date(inicio)) + " a " + dia.format(new Date(fim - 1)), r.normal, 24);

        r.linha("Resumo", r.negrito, 18);
        r.linha("Tomas devidas: " + resumo.total + "   Tomadas: " + resumo.tomadas
                + "   Adesão: " + resumo.score + " %", r.normal, 15);
        r.linha("Desvio médio em relação à hora: " + Math.round(resumo.desvioMedioMin) + " min", r.normal, 24);

        r.linha("Esquecimentos e atrasos", r.negrito, 18);
        if (resumo.ocorrencias.isEmpty()) r.linha("Nenhum.", r.normal, 15);
        for (ScoreCalculator.Ocorrencia o : resumo.ocorrencias) {
            String texto = linhaToma.format(new Date(o.toma.horaPrevista)) + "  " + o.toma.nomeMedicamento + "  "
                    + (o.esquecida ? "esquecida" : "tomada " + Math.abs(o.toma.desvioMin) + " min depois");
            r.linha(texto, r.normal, 15);
        }

        r.linha("", r.normal, 9);
        r.linha("Todas as tomas da semana", r.negrito, 18);
        for (Toma t : tomas) {
            String estado = "TOMADA".equals(t.estado) ? "tomada (" + t.desvioMin + " min)"
                    : "ESQUECIDA".equals(t.estado) ? "esquecida" : "por tomar";
            r.linha(linhaToma.format(new Date(t.horaPrevista)) + "  " + t.nomeMedicamento + "  " + estado, r.normal, 15);
        }

        r.fecharPagina();
        r.documento.writeTo(saida);
        r.documento.close();
    }

    /** Escreve uma linha e desce "descida" pontos; muda de página quando acaba o espaço. */
    private void linha(String texto, Paint tinta, int descida) {
        if (pagina == null || y > ALTURA - MARGEM) {
            fecharPagina();
            pagina = documento.startPage(new PdfDocument.PageInfo.Builder(LARGURA, ALTURA, ++numero).create());
            y = MARGEM;
        }
        pagina.getCanvas().drawText(texto, MARGEM, y, tinta);
        y += descida;
    }

    private void fecharPagina() {
        if (pagina != null) documento.finishPage(pagina);
        pagina = null;
    }
}
