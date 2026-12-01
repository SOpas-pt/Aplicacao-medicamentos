package pt.ubi.pdm.lembrete.analise;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import pt.ubi.pdm.lembrete.data.Toma;

/** Contas do histórico: score de aderência, desvio médio e avisos de padrão invulgar. Java puro, testável. */
public final class ScoreCalculator {

    /** Uma toma feita com mais minutos de diferença do que isto conta como atrasada. */
    public static final int LIMITE_ATRASO_MIN = 15;

    public static final int DIA_VAZIO = 0, DIA_OK = 1, DIA_ATRASO = 2, DIA_FALHA = 3;

    /** Uma toma esquecida ou feita com atraso. */
    public static final class Ocorrencia {
        public final Toma toma;
        public final boolean esquecida;
        public final boolean invulgar; // o medicamento costuma ser tomado sempre a horas

        Ocorrencia(Toma toma, boolean esquecida, boolean invulgar) {
            this.toma = toma;
            this.esquecida = esquecida;
            this.invulgar = invulgar;
        }
    }

    public static final class Resumo {
        public int total;              // tomas que já deviam ter sido feitas
        public int tomadas;
        public int score;              // 0 a 100
        public double desvioMedioMin;  // das tomadas, em valor absoluto
        public final List<Ocorrencia> ocorrencias = new ArrayList<>();
    }

    private ScoreCalculator() { }

    public static Resumo calcular(List<Toma> tomas, long agora) {
        List<Toma> devidas = new ArrayList<>();
        for (Toma t : tomas) if (t.horaPrevista <= agora) devidas.add(t);
        Collections.sort(devidas, (a, b) -> Long.compare(a.horaPrevista, b.horaPrevista));

        Resumo r = new Resumo();
        r.total = devidas.size();
        double soma = 0;
        for (Toma t : devidas) {
            if (tomada(t)) {
                r.tomadas++;
                soma += Math.abs(t.desvioMin);
            }
        }
        r.score = r.total == 0 ? 0 : Math.round(100f * r.tomadas / r.total);
        r.desvioMedioMin = r.tomadas == 0 ? 0 : soma / r.tomadas;

        for (Toma t : devidas) {
            boolean esquecida = "ESQUECIDA".equals(t.estado);
            if (esquecida || (tomada(t) && !pontual(t))) {
                r.ocorrencias.add(new Ocorrencia(t, esquecida, costumaSerPontual(t, devidas)));
            }
        }
        return r;
    }

    /** Como correu o dia: VAZIO (nada devido), OK, ATRASO ou FALHA. */
    public static int estadoDoDia(List<Toma> doDia, long agora) {
        int estado = DIA_VAZIO;
        for (Toma t : doDia) {
            if (t.horaPrevista > agora) continue;
            if ("ESQUECIDA".equals(t.estado)) return DIA_FALHA;
            boolean tarde = tomada(t) ? !pontual(t) : true; // ainda por tomar também conta como atraso
            estado = Math.max(estado, tarde ? DIA_ATRASO : DIA_OK);
        }
        return estado;
    }

    /** Segunda-feira às 00:00 da semana em que está "agora". */
    public static long inicioDaSemana(long agora) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(agora);
        int diasDesdeSegunda = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7; // segunda = 0 ... domingo = 6
        c.add(Calendar.DAY_OF_MONTH, -diasDesdeSegunda);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** A segunda-feira seguinte, às 00:00. */
    public static long fimDaSemana(long agora) {
        return inicioDoDia(inicioDaSemana(agora), 7);
    }

    /** O início do dia "indice" (0 = segunda ... 7 = a segunda seguinte) da semana que começa em "inicio". */
    public static long inicioDoDia(long inicioDaSemana, int indice) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(inicioDaSemana);
        c.add(Calendar.DAY_OF_MONTH, indice);
        return c.getTimeInMillis();
    }

    private static boolean tomada(Toma t) {
        return "TOMADA".equals(t.estado);
    }

    private static boolean pontual(Toma t) {
        return Math.abs(t.desvioMin) <= LIMITE_ATRASO_MIN;
    }

    /** As outras tomas do mesmo medicamento foram todas tomadas a horas (e há pelo menos 3). */
    private static boolean costumaSerPontual(Toma esta, List<Toma> devidas) {
        int outras = 0;
        for (Toma t : devidas) {
            if (t == esta || !t.medicamentoId.equals(esta.medicamentoId)) continue;
            if (!tomada(t) || !pontual(t)) return false;
            outras++;
        }
        return outras >= 3;
    }
}
