package pt.ubi.pdm.lembrete.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Um medicamento. Guardado em users/{uid}/medicamentos/{id}.
 * Campos públicos + construtor vazio: o Firestore converte o documento diretamente neste objeto.
 */
public class Medicamento {
    public String id;
    public String perfilId;          // a quem pertence (ecrã "Quem está a utilizar?")
    public String nome;              // "Benuron"
    public String dosagem;           // "400 mg"
    public String formato;           // "comprimido"
    public double quantidadePorToma = 1; // 0.5, 1, 2...
    public String instrucao;         // "depois de comer"
    public List<String> horarios = new ArrayList<>(); // "08:00"
    public double stock;             // quantas unidades restam
    public int avisoStockDias = 5;   // avisar quando der para menos de tantos dias
    public String fotoLocal;         // caminho da foto (não usado: a foto ficou de fora)
    public boolean ativo = true;     // false = lembretes em pausa

    public Medicamento() { }         // obrigatório para o Firestore
}