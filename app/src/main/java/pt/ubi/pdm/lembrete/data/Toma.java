package pt.ubi.pdm.lembrete.data;

/**
 * PROVISÓRIA: os campos do contrato do plano. No projeto do grupo apaga-se e usa-se a classe da Pessoa A.
 * Estados: AGENDADA, TOMADA, ATRASADA, ESQUECIDA.
 */
public class Toma {
    public String id;              // medId_yyyyMMddHHmm
    public String medicamentoId;
    public String nomeMedicamento; // "Benuron 400 mg"
    public String estado = "AGENDADA";
    public long horaPrevista;      // milissegundos
    public long horaConfirmada;    // 0 enquanto não for confirmada
    public int desvioMin;

    public Toma() { }

    public Toma(String id, String medicamentoId, String nomeMedicamento, long horaPrevista, String estado) {
        this.id = id;
        this.medicamentoId = medicamentoId;
        this.nomeMedicamento = nomeMedicamento;
        this.horaPrevista = horaPrevista;
        this.estado = estado;
    }
}
