package pt.ubi.pdm.lembrete;

import android.app.Application;
import android.content.Context;

/**
 * Guarda o contexto da app, para o repositório poder ser usado sem o passar de mão em mão
 * (também pelos receivers, que correm com a app fechada).
 */
public class App extends Application {

    private static Context contexto;

    @Override
    public void onCreate() {
        super.onCreate();
        contexto = this;
    }

    public static Context contexto() {
        return contexto;
    }
}
