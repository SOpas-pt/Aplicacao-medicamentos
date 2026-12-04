package pt.ubi.pdm.lembrete.data;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsHelper {

    public static final String FICHEIRO = "prefs_lembrete";

    public static final String PRIMEIRA_VEZ      = "primeiraVez";
    public static final String PERFIL            = "perfil";            // "TOMA" ou "CUIDADOR"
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

    public boolean isPrimeiraVez()               { return sp.getBoolean(PRIMEIRA_VEZ, true); }
    public void setPrimeiraVezConcluida()        { sp.edit().putBoolean(PRIMEIRA_VEZ, false).apply(); }

    public String getPerfil()                    { return sp.getString(PERFIL, PERFIL_TOMA); }
    public void setPerfil(String perfil)         { sp.edit().putString(PERFIL, perfil).apply(); }
    public boolean isCuidador()                  { return PERFIL_CUIDADOR.equals(getPerfil()); }

    public String getNome()                      { return sp.getString(NOME, ""); }
    public void setNome(String nome)             { sp.edit().putString(NOME, nome).apply(); }

    public String getCuidadorNome()              { return sp.getString(CUIDADOR_NOME, ""); }
    public String getCuidadorTelefone()          { return sp.getString(CUIDADOR_TELEFONE, ""); }
    public void setCuidador(String nome, String telefone) {
        sp.edit().putString(CUIDADOR_NOME, nome).putString(CUIDADOR_TELEFONE, telefone).apply();
    }
    public boolean temCuidador()                 { return !getCuidadorTelefone().isEmpty(); }

    /** "A", "A+" ou "A++" - o mesmo formato que o ecrã 07 (MaisActivity) e o util/Letra usam. */
    public String getTamanhoLetra()              { return sp.getString(TAMANHO_LETRA, "A"); }
}
