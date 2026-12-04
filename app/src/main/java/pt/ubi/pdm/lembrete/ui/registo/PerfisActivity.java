package pt.ubi.pdm.lembrete.ui.registo;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Perfil;
import pt.ubi.pdm.lembrete.data.PrefsHelper;
import pt.ubi.pdm.lembrete.ui.hoje.MainActivity;
import pt.ubi.pdm.lembrete.util.Letra;

/**
 * Ecrã inicial "Quem está a utilizar?": os perfis criados neste telemóvel e, em baixo, "Nova sessão".
 * Tocar num perfil abre a app (ecrã Hoje) com os dados dessa pessoa.
 * Os alarmes de TODOS os perfis continuam a tocar, esteja qual estiver aberto.
 */
public class PerfisActivity extends AppCompatActivity {

    private final List<Perfil> perfis = new ArrayList<>();
    private ArrayAdapter<Perfil> adaptador;
    private TextView tvVazio;

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfis);

        tvVazio = findViewById(R.id.tvVazio);
        ListView lista = findViewById(R.id.listaPerfis);

        // ListView + ArrayAdapter (como no Lab 8), com um layout próprio para cada linha
        adaptador = new ArrayAdapter<Perfil>(this, R.layout.item_perfil, R.id.tvNomePerfil, perfis) {
            @NonNull
            @Override
            public View getView(int posicao, View reciclada, @NonNull ViewGroup pai) {
                View linha = super.getView(posicao, reciclada, pai);
                Perfil p = getItem(posicao);
                ((TextView) linha.findViewById(R.id.tvInicial)).setText(inicial(p.nome));
                ((TextView) linha.findViewById(R.id.tvNomePerfil)).setText(p.nome);
                ((TextView) linha.findViewById(R.id.tvDetalhePerfil)).setText(detalhe(p));
                return linha;
            }
        };
        lista.setAdapter(adaptador);
        lista.setOnItemClickListener((pai, v, posicao, id) -> abrir(perfis.get(posicao)));

        findViewById(R.id.btnNovaSessao).setOnClickListener(v ->
                startActivity(new Intent(this, InicioActivity.class)));
    }

    /** Volta a ler os perfis sempre que o ecrã aparece (ex.: depois de criar um novo). */
    @Override
    protected void onResume() {
        super.onResume();
        tvVazio.setText("A carregar…");
        tvVazio.setVisibility(View.VISIBLE);
        FirestoreRepository.get().obterPerfis(lista -> {
            perfis.clear();
            perfis.addAll(lista);
            adaptador.notifyDataSetChanged();
            tvVazio.setText("Ainda não há ninguém. Carregue em “Nova sessão”.");
            tvVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void abrir(Perfil p) {
        new PrefsHelper(this).ativarPerfil(p);
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private static String inicial(String nome) {
        return nome == null || nome.trim().isEmpty() ? "?" : nome.trim().substring(0, 1).toUpperCase();
    }

    private static String detalhe(Perfil p) {
        boolean temCuidador = p.cuidadorNome != null && !p.cuidadorNome.isEmpty();
        if (PrefsHelper.PERFIL_CUIDADOR.equals(p.tipo)) {
            return temCuidador ? "Acompanhado por " + p.cuidadorNome : "Acompanhado por um cuidador";
        }
        return temCuidador ? "Pessoa de confiança: " + p.cuidadorNome : "Sem pessoa de confiança";
    }
}