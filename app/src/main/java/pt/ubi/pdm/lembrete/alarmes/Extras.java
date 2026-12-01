package pt.ubi.pdm.lembrete.alarmes;

/** Nomes dos extras dos Intents dos alarmes (secção "Contratos comuns" do plano). */
public final class Extras {

    public static final String EXTRA_TOMA_ID = "pt.ubi.pdm.lembrete.TOMA_ID";             // String
    public static final String EXTRA_MED_ID = "pt.ubi.pdm.lembrete.MED_ID";               // String
    public static final String EXTRA_MED_NOME = "pt.ubi.pdm.lembrete.MED_NOME";           // String
    public static final String EXTRA_DOSE = "pt.ubi.pdm.lembrete.DOSE";                   // String
    public static final String EXTRA_HORA_PREVISTA = "pt.ubi.pdm.lembrete.HORA_PREVISTA"; // long, em milissegundos
    public static final String EXTRA_TIPO_AVISO = "pt.ubi.pdm.lembrete.TIPO_AVISO";       // uma das constantes abaixo

    // só a parte B usa
    static final String EXTRA_PASSO = "pt.ubi.pdm.lembrete.PASSO";     // int: minutos em relação à hora (-20 ... 45)
    static final String EXTRA_HORARIO = "pt.ubi.pdm.lembrete.HORARIO"; // String: "08:00"

    public static final String AVISO_20 = "AVISO_20";
    public static final String AVISO_10 = "AVISO_10";
    public static final String AVISO_5 = "AVISO_5";
    public static final String HORA = "HORA";
    public static final String ATRASO = "ATRASO";

    private Extras() { }
}
