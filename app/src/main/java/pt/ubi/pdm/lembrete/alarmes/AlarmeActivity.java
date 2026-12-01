package pt.ubi.pdm.lembrete.alarmes;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.format.DateFormat;
import android.text.style.ImageSpan;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Date;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.databinding.ActivityAlarmeBinding;

/** Ecrã 13: o alarme em ecrã inteiro. Abre sozinho por cima do bloqueio. */
public class AlarmeActivity extends AppCompatActivity {

    private ActivityAlarmeBinding ecra;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true); // aparece por cima do bloqueio e acende o ecrã
        setTurnScreenOn(true);
        ecra = ActivityAlarmeBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        // visto à frente do texto, junto a ele (com drawableStart ficava encostado à margem)
        SpannableString jaTomei = new SpannableString("  " + getString(R.string.alarme_ja_tomei));
        jaTomei.setSpan(new ImageSpan(this, R.drawable.alarme_ic_check), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ecra.btnJaTomei.setText(jaTomei);

        ecra.btnJaTomei.setOnClickListener(v -> {
            AlarmScheduler.confirmar(this, getIntent().getExtras());
            startActivity(new Intent(this, TomaRegistadaActivity.class).putExtras(getIntent()));
            finish();
        });
        ecra.btnMaisTarde.setOnClickListener(v -> {
            AlarmScheduler.adiar(this, getIntent().getExtras());
            finish();
        });
        mostrar();
    }

    /** Chega um aviso novo (ex.: o de atraso) enquanto o ecrã está aberto. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        mostrar();
    }

    private void mostrar() {
        Intent i = getIntent();
        int atraso = i.getIntExtra(Extras.EXTRA_PASSO, 0);

        ecra.txtHora.setText(DateFormat.getTimeFormat(this)
                .format(new Date(i.getLongExtra(Extras.EXTRA_HORA_PREVISTA, 0))));
        ecra.txtNome.setText(i.getStringExtra(Extras.EXTRA_MED_NOME));
        ecra.txtDose.setText(i.getStringExtra(Extras.EXTRA_DOSE));
        ecra.txtAtraso.setVisibility(atraso > 0 ? View.VISIBLE : View.GONE);
        ecra.txtAtraso.setText(getString(R.string.alarme_atrasada_min, atraso));
    }
}
