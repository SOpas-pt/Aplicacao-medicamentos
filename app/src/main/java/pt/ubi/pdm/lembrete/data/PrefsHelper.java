package pt.ubi.pdm.lembrete.data;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsHelper {

    public static final String FICHEIRO = "prefs_lembrete";

    public static final String PRIMEIRA_VEZ      = "primeiraVez";
    public static final String PERFIL_ATIVO      = "perfilAtivo";       // id do perfil aberto
    public static final String PERFIL            = "perfil";            // tipo: "TOMA" ou "CUIDADOR"
    public static final String NOME              = "nome";
    public static final String CUIDADOR_NOME     = "cuidadorNome";
    public static final String CUIDADOR_TELEFONE = "cuidadorTelefone";
    public static final String TAMANHO_LETRA     = "tamanhoLetra";      // "A", "A+" ou "A++" (texto!)

    public static final String PERFIL_TOMA     = "TOMA";
    public static final String PERFIL_CUIDADOR = "CUIDADOR";

    private final SharedPreferences sp;

    public PrefsHelper(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(FICHEIRO, Context.MODE_PRIVATE);
    }

    // ---- perfil aberto ----

    public String getPerfilAtivo()               { return sp.getString(PERFIL_ATIVO, ""); }
    public boolean temPerfilAtivo()              { return !getPerfilAtivo().isEmpty(); }

    /** Abre um perfil: copia os dados dele para as chaves que as partes B e C leem. */
    public void ativarPerfil(Perfil p) {
        sp.edit()
                .putString(PERFIL_ATIVO, p.id)
                .putString(PERFIL, p.tipo == null ? PERFIL_TOMA : p.tipo)
                .putString(NOME, valor(p.nome))
                .putString(CUIDADOR_NOME, valor(p.cuidadorNome))
                .putString(CUIDADOR_TELEFONE, valor(p.cuidadorTelefone))
                .putBoolean(PRIMEIRA_VEZ, false)
                .apply();
        guardarCopia(p);
    }

    /** Fecha o perfil (volta ao ecrã "Quem está a utilizar?"). */
    public void sairDoPerfil() {
        sp.edit().remove(PERFIL_ATIVO).apply();
    }

    /** Cópia por perfil, usada pelo SMS dos alarmes de perfis que não estão abertos. */
    public void guardarCopia(Perfil p) {
        sp.edit()
                .putString(NOME + "_" + p.id, valor(p.nome))
                .putString(CUIDADOR_NOME + "_" + p.id, valor(p.cuidadorNome))
                .putString(CUIDADOR_TELEFONE + "_" + p.id, valor(p.cuidadorTelefone))
                .apply();
    }

    /** Ecrã 07: o contacto do cuidador mudou -> atualiza também a cópia do perfil aberto. */
    public void atualizarCuidadorDoPerfilAtivo(String nome, String telefone) {
        String id = getPerfilAtivo();
        SharedPreferences.Editor e = sp.edit()
                .putString(CUIDADOR_NOME, nome)
                .putString(CUIDADOR_TELEFONE, telefone);
        if (!id.isEmpty()) {
            e.putString(CUIDADOR_NOME + "_" + id, nome).putString(CUIDADOR_TELEFONE + "_" + id, telefone);
        }
        e.apply();
    }

    // ---- a que perfil pertence cada medicamento (para o SMS) ----

    public void lembrarPerfilDoMedicamento(String medId, String perfilId) {
        if (medId != null && perfilId != null) sp.edit().putString("perfilDoMed_" + medId, perfilId).apply();
    }

    /** Telefone do cuidador do dono deste medicamento (se não souber, o do perfil aberto). */
    public String telefoneDoCuidadorDoMedicamento(String medId) {
        String perfilId = sp.getString("perfilDoMed_" + medId, "");
        String tel = perfilId.isEmpty() ? "" : sp.getString(CUIDADOR_TELEFONE + "_" + perfilId, "");
        return tel.isEmpty() ? getCuidadorTelefone() : tel;
    }

    /** Nome do dono deste medicamento (se não souber, o do perfil aberto). */
    public String nomeDoDonoDoMedicamento(String medId) {
        String perfilId = sp.getString("perfilDoMed_" + medId, "");
        String nome = perfilId.isEmpty() ? "" : sp.getString(NOME + "_" + perfilId, "");
        return nome.isEmpty() ? getNome() : nome;
    }

    // ---- dados do perfil aberto ----

    public boolean isPrimeiraVez()               { return sp.getBoolean(PRIMEIRA_VEZ, true); }
    public void setPrimeiraVezConcluida()        { sp.edit().putBoolean(PRIMEIRA_VEZ, false).apply(); }
    public String getPerfil()                    { return sp.getString(PERFIL, PERFIL_TOMA); }
    public void setPerfil(String perfil)         { sp.edit().putString(PERFIL, perfil).apply(); }
    public boolean isCuidador()                  { return PERFIL_CUIDADOR.equals(getPerfil()); }
    public String getNome()                      { return sp.getString(NOME, ""); }
    public String getCuidadorNome()              { return sp.getString(CUIDADOR_NOME, ""); }
    public String getCuidadorTelefone()          { return sp.getString(CUIDADOR_TELEFONE, ""); }
    public boolean temCuidador()                 { return !getCuidadorTelefone().isEmpty(); }

    /** "A", "A+" ou "A++" - o mesmo formato que o ecrã 07 (MaisActivity) e o util/Letra usam. */
    public String getTamanhoLetra()              { return sp.getString(TAMANHO_LETRA, "A"); }

    private static String valor(String s) {
        return s == null ? "" : s;
    }
}