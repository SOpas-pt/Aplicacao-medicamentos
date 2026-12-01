package pt.ubi.pdm.lembrete.alarmes;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.format.DateFormat;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Date;

import pt.ubi.pdm.lembrete.R;
import pt.ubi.pdm.lembrete.databinding.ActivityTomaRegistadaBinding;

/** Ecrã 14: a toma ficou registada. Durante 30 segundos ainda se pode desfazer ("Enganei-me"). */
public class TomaRegistadaActivity extends AppCompatActivity {

    private ActivityTomaRegistadaBinding ecra;
    private CountDownTimer contagem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true); // o ecrã 13 pode ter aberto por cima do bloqueio
        ecra = ActivityTomaRegistadaBinding.inflate(getLayoutInflater());
        setContentView(ecra.getRoot());

        ecra.txtTomou.setText(getString(R.string.alarme_tomou,
                getIntent().getStringExtra(Extras.EXTRA_MED_NOME),
                DateFormat.getTimeFormat(this).format(new Date())));

        ecra.btnInicio.setOnClickListener(v -> {
            startActivity(getPackageManager().getLaunchIntentForPackage(getPackageName()));
            finish();
        });
        ecra.btnEnganei.setOnClickListener(v -> {
            AlarmScheduler.desfazer(this, getIntent().getExtras());
            startActivity(new Intent(this, AlarmeActivity.class).putExtras(getIntent()));
            finish();
        });

        contagem = new CountDownTimer(30_000, 1_000) {
            @Override
            public void onTick(long restante) {
                ecra.btnEnganei.setText(getString(R.string.alarme_enganei, (int) Math.ceil(restante / 1000.0)));
            }

            @Override
            public void onFinish() {
                ecra.btnEnganei.setVisibility(View.GONE);
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        contagem.cancel();
        super.onDestroy();
    }
}
