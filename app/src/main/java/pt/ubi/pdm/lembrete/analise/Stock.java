package pt.ubi.pdm.lembrete.analise;

import pt.ubi.pdm.lembrete.data.Medicamento;

/** Contas do stock: para quantos dias chegam os comprimidos. Java puro, testável. */
public final class Stock {

    private Stock() { }

    /** Quantas unidades se tomam por dia. */
    public static double porDia(Medicamento m) {
        return m.quantidadePorToma * m.horarios.size();
    }

    public static double diasRestantes(Medicamento m) {
        double porDia = porDia(m);
        return porDia <= 0 ? Double.MAX_VALUE : m.stock / porDia;
    }

    /** Dá para menos dias do que o aviso que o utilizador escolheu. */
    public static boolean aAcabar(Medicamento m) {
        return diasRestantes(m) <= m.avisoStockDias;
    }
}
