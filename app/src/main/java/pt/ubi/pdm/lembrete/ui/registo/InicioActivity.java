package pt.ubi.pdm.lembrete.ui.registo;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.TesteActivity;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Perfil;
import pt.ubi.pdm.lembrete.data.PrefsHelper;

/** Ecrã 01 ("Nova sessão") - quem vai usar a app: eu tomo / cuido de alguém / demonstração. */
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

        findViewById(R.id.btnDemo).setOnClickListener(v -> abrirDemonstracao());
    }

    /** Modo de demonstração (docente / testes): abre o perfil "Maria (demonstração)" e o Painel de teste. */
    private void abrirDemonstracao() {
        Perfil demo = new Perfil();
        demo.id = "demo";
        demo.nome = "Maria (demonstração)";
        demo.tipo = PrefsHelper.PERFIL_TOMA;
        demo.cuidadorNome = "Ana (filha)";
        FirestoreRepository.get().criarPerfil(demo);
        new PrefsHelper(this).ativarPerfil(demo);
        startActivity(new Intent(this, TesteActivity.class));
    }

    private void abrirDados(String perfil) {
        Intent i = new Intent(this, DadosActivity.class);
        i.putExtra(EXTRA_PERFIL, perfil);
        startActivity(i);
    }
}