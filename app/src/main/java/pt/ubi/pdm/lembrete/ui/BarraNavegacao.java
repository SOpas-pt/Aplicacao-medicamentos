package pt.ubi.pdm.lembrete.ui;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.ui.hoje.MainActivity;
import pt.ubi.pdm.lembrete.ui.mais.MaisActivity;
import pt.ubi.pdm.lembrete.ui.medicamentos.MedicamentosActivity;

/** A barra de baixo (Hoje · Medicamentos · Mais). Cada separador é uma Activity. */
public final class BarraNavegacao {

    private BarraNavegacao() { }

    public static void configurar(Activity atual, BottomNavigationView barra, int separadorAtual) {
        barra.setSelectedItemId(separadorAtual);
        barra.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == separadorAtual) return true;

            Class<?> destino = id == R.id.nav_hoje ? MainActivity.class
                    : id == R.id.nav_medicamentos ? MedicamentosActivity.class : MaisActivity.class;
            Intent i = new Intent(atual, destino).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            if (id == R.id.nav_hoje) {
                // voltar ao Hoje fecha os outros ecrãs
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            } else if (separadorAtual != R.id.nav_hoje) {
                atual.finish(); // de um separador para outro: o Hoje fica por baixo
            }
            atual.startActivity(i);
            return false; // o ecrã novo marca o seu próprio separador
        });
    }
}
