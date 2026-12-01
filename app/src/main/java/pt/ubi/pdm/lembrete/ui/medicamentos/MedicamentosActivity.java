package pt.ubi.pdm.lembrete.ui.medicamentos;

import android.content.Context;
import android.os.Bundle;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.databinding.ActivityMedicamentosBinding;
import pt.ubi.pdm.lembrete.ui.BarraNavegacao;
import pt.ubi.pdm.lembrete.util.Letra;

/** Ecrã 06: PROVISÓRIO, é da Pessoa A (a lista a sério vem do Firestore). Só serve para o separador funcionar. */
public class MedicamentosActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context novo) {
        super.attachBaseContext(Letra.aplicar(novo));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMedicamentosBinding ecra = ActivityMedicamentosBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());
        BarraNavegacao.configurar(this, ecra.barra, R.id.nav_medicamentos);

        FirestoreRepository.get().obterMedicamentos(medicamentos -> {
            List<String> linhas = new ArrayList<>();
            for (Medicamento m : medicamentos) {
                linhas.add((m.nome + " " + m.dosagem).trim() + "\n" + String.join(", ", m.horarios)
                        + " · restam " + m.stock);
            }
            ecra.lista.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, linhas));
        });
    }
}
