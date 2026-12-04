package pt.ubi.pdm.lembrete.ui.registo;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.PrefsHelper;

/**
 * Ecrãs 02 e 03 - a mesma Activity; só os textos mudam conforme o perfil.
 *  TOMA:     nome de quem toma + pessoa de confiança (opcional)
 *  CUIDADOR: para quem são os medicamentos + dados do cuidador (obrigatório)
 */
public class DadosActivity extends AppCompatActivity {

    private EditText etNome, etCuidadorNome, etTelefone;
    private PrefsHelper prefs;

    // Escolher um contacto: o Android dá acesso só a esse contacto (não precisa de READ_CONTACTS)
    private final ActivityResultLauncher<Intent> escolherContacto =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    lerContacto(result.getData().getData());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dados);

        prefs = new PrefsHelper(this);
        boolean cuidador = PrefsHelper.PERFIL_CUIDADOR.equals(
                getIntent().getStringExtra(InicioActivity.EXTRA_PERFIL));

        etNome = findViewById(R.id.etNome);
        etCuidadorNome = findViewById(R.id.etCuidadorNome);
        etTelefone = findViewById(R.id.etTelefone);

        if (cuidador) {
            // Ecrã 03 - textos para quem cuida
            findViewById(R.id.tvAvisoTelemovel).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvPergunta1)).setText("Para quem são os medicamentos?");
            etNome.setHint("Nome, ex.: Maria");
            ((TextView) findViewById(R.id.tvPergunta2)).setText("Os seus dados");
            etCuidadorNome.setHint("O seu nome, ex.: Ana (filha)");
            etTelefone.setHint("O seu telemóvel");
            findViewById(R.id.btnContactos).setVisibility(View.GONE);
            findViewById(R.id.btnMaisTarde).setVisibility(View.GONE);   // o contacto é obrigatório
        }

        findViewById(R.id.btnContactos).setOnClickListener(v ->
                escolherContacto.launch(new Intent(Intent.ACTION_PICK,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI)));

        findViewById(R.id.btnContinuar).setOnClickListener(v -> guardar(true));
        findViewById(R.id.btnMaisTarde).setOnClickListener(v -> guardar(false));
    }

    private void lerContacto(Uri uri) {
        String[] colunas = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        try (Cursor c = getContentResolver().query(uri, colunas, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                etCuidadorNome.setText(c.getString(0));
                etTelefone.setText(c.getString(1));
            }
        }
    }

    /** @param comContacto false = "Fazer isto mais tarde" (não guarda o contacto) */
    private void guardar(boolean comContacto) {
        String nome = etNome.getText().toString().trim();
        String cNome = etCuidadorNome.getText().toString().trim();
        String tel = etTelefone.getText().toString().replaceAll("[^0-9+]", "");

        if (nome.isEmpty()) {
            etNome.setError("Escreva o nome");
            return;
        }
        if (comContacto && tel.length() < 9) {
            etTelefone.setError("Número de telemóvel inválido");
            return;
        }

        prefs.setNome(nome);
        if (comContacto) prefs.setCuidador(cNome, tel);

        // cópia do perfil no Firestore (os dados ficam também no telemóvel, em SharedPreferences)
        FirestoreRepository.get().guardarPerfil(nome, prefs.getPerfil(),
                prefs.getCuidadorNome(), prefs.getCuidadorTelefone());

        Toast.makeText(this, "Dados guardados", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, PermissoesActivity.class));
    }
}
