package pt.ubi.pdm.lembrete.util;

import android.content.Context;
import android.text.format.DateFormat;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import pt.ubi.pdm.lembrete.data.Medicamento;

/** Textos que se repetem nos ecrãs: horas, dias da semana e a descrição da dose. */
public final class Texto {

    private static final Locale PT = Locale.forLanguageTag("pt-PT");

    private Texto() { }

    /** Ex.: "1 comprimido, depois de comer". */
    public static String dose(Medicamento m) {
        String dose = new DecimalFormat("0.##").format(m.quantidadePorToma) + " "
                + unidade(m.formato, m.quantidadePorToma);
        return m.instrucao == null || m.instrucao.isEmpty() ? dose : dose + ", " + m.instrucao;
    }

    /** "comprimido" -> "comprimidos" quando é mais de 1; "ml" não muda. Sem formato: "unidade". */
    static String unidade(String formato, double quantidade) {
        String f = formato == null || formato.trim().isEmpty() ? "unidade" : formato.trim();
        if (quantidade <= 1 || f.equals("ml") || f.endsWith("s")) return f;
        return f + "s";
    }

    /** Ex.: "Benuron 400 mg" (sem "null" quando não há dosagem). */
    public static String nome(Medicamento m) {
        String nome = m.nome == null ? "" : m.nome;
        String dosagem = m.dosagem == null ? "" : m.dosagem;
        return (nome + " " + dosagem).trim();
    }

    /** A hora no formato do telemóvel (14:00 ou 2:00 PM). */
    public static String hora(Context ctx, long milissegundos) {
        return DateFormat.getTimeFormat(ctx).format(new Date(milissegundos));
    }

    /** Ex.: "quinta". */
    public static String diaDaSemana(long milissegundos) {
        return new SimpleDateFormat("EEEE", PT).format(new Date(milissegundos)).split("-")[0];
    }

    /** Ex.: "Segunda-feira, 23 de novembro". */
    public static String dataLonga(long milissegundos) {
        String texto = new SimpleDateFormat("EEEE, d 'de' MMMM", PT).format(new Date(milissegundos));
        return texto.substring(0, 1).toUpperCase(PT) + texto.substring(1);
    }

    /** Ex.: "23/11". */
    public static String diaEMes(long milissegundos) {
        return new SimpleDateFormat("dd/MM", PT).format(new Date(milissegundos));
    }
}
