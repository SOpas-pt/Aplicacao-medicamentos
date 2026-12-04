package pt.ubi.pdm.lembrete.ui.registo;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.data.PrefsHelper;

/** Ecrã 01 - escolher quem vai usar a app. */
public class InicioActivity extends AppCompatActivity {

    public static final String EXTRA_PERFIL = "perfil";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inicio);

        PrefsHelper prefs = new PrefsHelper(this);

        findViewById(R.id.btnEuTomo).setOnClickListener(v -> {
            prefs.setPerfil(PrefsHelper.PERFIL_TOMA);
            abrirDados(PrefsHelper.PERFIL_TOMA);
        });

        findViewById(R.id.btnCuido).setOnClickListener(v -> {
            prefs.setPerfil(PrefsHelper.PERFIL_CUIDADOR);
            abrirDados(PrefsHelper.PERFIL_CUIDADOR);
        });
    }

    private void abrirDados(String perfil) {
        Intent i = new Intent(this, DadosActivity.class);
        i.putExtra(EXTRA_PERFIL, perfil);
        startActivity(i);
    }
}