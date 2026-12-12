package pt.ubi.pdm.lembrete;

import android.app.Application;
import android.content.Context;

import pt.ubi.pdm.lembrete.data.FirestoreRepository;

/**
 * Guarda o contexto da app e faz logo o login anónimo no Firebase,
 * para os receivers dos alarmes (que correm com a app fechada) já terem utilizador.
 */
public class App extends Application {

    private static Context contexto;

    @Override
    public void onCreate() {
        super.onCreate();
        contexto = this;
        FirestoreRepository.get().garantirLogin(null);
    }

    public static Context contexto() {
        return contexto;
    }
}
