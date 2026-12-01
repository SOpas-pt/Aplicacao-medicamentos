package pt.ubi.pdm.lembrete.data;

import java.util.ArrayList;
import java.util.List;

/**
 * PROVISÓRIA: só os campos que a parte B usa, com os nomes do plano.
 * No projeto do grupo apaga-se e usa-se a classe da Pessoa A.
 */
public class Medicamento {
    public String id;
    public String nome;              // "Ben-u-ron"
    public String dosagem;           // "500 mg"
    public String formato;           // "comprimido"
    public double quantidadePorToma; // 0.5, 1, 2...
    public String instrucao;         // "depois de comer"
    public List<String> horarios = new ArrayList<>(); // "08:00"
    public boolean ativo = true;
}
