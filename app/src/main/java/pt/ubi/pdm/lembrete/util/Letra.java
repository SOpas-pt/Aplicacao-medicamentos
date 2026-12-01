package pt.ubi.pdm.lembrete.util;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Aplica o tamanho da letra escolhido no ecrã 07 ("tamanhoLetra" em prefs_lembrete: "A", "A+" ou "A++").
 * Cada Activity chama-o no attachBaseContext: super.attachBaseContext(Letra.aplicar(novo)).
 */
public final class Letra {

    private Letra() { }

    public static Context aplicar(Context base) {
        String tamanho = base.getSharedPreferences("prefs_lembrete", Context.MODE_PRIVATE)
                .getString("tamanhoLetra", "A");
        float fator = "A++".equals(tamanho) ? 1.3f : "A+".equals(tamanho) ? 1.15f : 1f;
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.fontScale *= fator;
        return base.createConfigurationContext(c);
    }
}
