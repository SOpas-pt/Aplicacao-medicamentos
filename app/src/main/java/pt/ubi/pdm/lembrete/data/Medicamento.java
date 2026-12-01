package pt.ubi.pdm.lembrete.data;

import java.util.ArrayList;
import java.util.List;

/**
 * PROVISÓRIA: os campos do contrato do plano. No projeto do grupo apaga-se e usa-se a classe da Pessoa A.
 */
public class Medicamento {
    public String id;
    public String nome;              // "Benuron"
    public String dosagem;           // "400 mg"
    public String formato;           // "comprimido"
    public double quantidadePorToma; // 0.5, 1, 2...
    public String instrucao;         // "depois de comer"
    public List<String> horarios = new ArrayList<>(); // "08:00"
    public double stock;             // quantas unidades restam
    public int avisoStockDias = 5;   // avisar quando der para menos de tantos dias
    public String fotoLocal;         // caminho da foto no telemóvel
    public boolean ativo = true;
}
