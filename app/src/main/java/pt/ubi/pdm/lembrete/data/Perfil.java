package pt.ubi.pdm.lembrete.data;

/**
 * Uma pessoa que usa a app neste telemóvel (ecrã "Quem está a utilizar?").
 * Guardado em users/{uid}/perfis/{id}. Cada medicamento e cada toma têm o perfilId do seu dono.
 */
public class Perfil {
    public String id;
    public String nome;              // quem toma os medicamentos, ex.: "Maria"
    public String tipo;              // "TOMA" (a própria pessoa) ou "CUIDADOR" (configurado por um familiar)
    public String cuidadorNome;      // pessoa de confiança, ex.: "Ana (filha)"
    public String cuidadorTelefone;  // recebe o SMS se a toma for esquecida
    public long criadoEm;

    public Perfil() { }              // obrigatório para o Firestore
}