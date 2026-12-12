package pt.ubi.pdm.lembrete.data;

/**
 * Uma toma concreta. Guardada em users/{uid}/tomas/{medId_yyyyMMddHHmm}.
 * As horas são em milissegundos (long).
 */
public class Toma {

    public static final String AGENDADA  = "AGENDADA";
    public static final String TOMADA    = "TOMADA";
    public static final String ATRASADA  = "ATRASADA";
    public static final String ESQUECIDA = "ESQUECIDA";

    public String id;              // medId_yyyyMMddHHmm
    public String perfilId;          // a quem pertence (ecrã "Quem está a utilizar?")
    public String medicamentoId;
    public String nomeMedicamento; // "Benuron 400 mg"
    public String estado = AGENDADA;
    public long horaPrevista;      // milissegundos
    public long horaConfirmada;    // 0 enquanto não for confirmada
    public int desvioMin;

    public Toma() { }              // obrigatório para o Firestore

    public Toma(String id, String medicamentoId, String nomeMedicamento, long horaPrevista, String estado) {
        this.id = id;
        this.medicamentoId = medicamentoId;
        this.nomeMedicamento = nomeMedicamento;
        this.horaPrevista = horaPrevista;
        this.estado = estado;
    }
}