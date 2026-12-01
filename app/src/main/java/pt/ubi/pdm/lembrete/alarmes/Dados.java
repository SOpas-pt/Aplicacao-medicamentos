package pt.ubi.pdm.lembrete.alarmes;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import pt.ubi.pdm.lembrete.data.Medicamento;

/**
 * PROVISÓRIO. Tudo o que a parte B pede à base de dados passa por aqui.
 * No projeto do grupo, este é o ficheiro que muda: cada método passa a chamar o FirestoreRepository (Pessoa A).
 * Por agora escreve no Logcat (filtro "Dados") e guarda os medicamentos de teste no telemóvel.
 *
 * A combinar com a Pessoa A:
 * 1. criarToma pode ser chamado várias vezes para a mesma toma: não pode mudar o estado de uma que já existe.
 * 2. O stock deve ser descontado dentro de confirmarToma (o ecrã 05 também o usa).
 * 3. Se um horário for alterado, a toma AGENDADA antiga fica na base de dados: é preciso apagá-la.
 */
public final class Dados {

    private static final String TAG = "Dados";

    private Dados() { }

    static void criarToma(String tomaId, String medId, String nomeMedicamento, long horaPrevista) {
        Log.i(TAG, "criarToma " + tomaId + " AGENDADA");
    }

    static void confirmarToma(String tomaId, String medId, int desvioMin) {
        Log.i(TAG, "confirmarToma " + tomaId + " desvioMin=" + desvioMin);
    }

    /**
     * NOVO, não está no plano (usado pelo "Enganei-me" do ecrã 14): a Pessoa A tem de repor
     * horaConfirmada = null e desvioMin, pôr o estado e devolver o stock que o confirmarToma descontou.
     */
    static void desfazerToma(String tomaId, String medId, String estado) {
        Log.i(TAG, "desfazerToma " + tomaId + " " + estado);
    }

    static void marcarToma(String tomaId, String estado) {
        Log.i(TAG, "marcarToma " + tomaId + " " + estado);
    }

    static void obterMedicamentos(Context ctx, Consumer<List<Medicamento>> callback) {
        callback.accept(medicamentosDeTeste(ctx));
    }

    // ---- só para o ecrã de teste (não passa para o projeto do grupo) ----

    private static SharedPreferences testes(Context ctx) {
        return ctx.getSharedPreferences("dados_teste", Context.MODE_PRIVATE);
    }

    public static void guardarTeste(Context ctx, Medicamento m) {
        testes(ctx).edit().putString(m.id, String.join("\n", m.nome, m.dosagem, m.formato,
                String.valueOf(m.quantidadePorToma), m.instrucao, String.join(",", m.horarios))).apply();
    }

    public static List<Medicamento> medicamentosDeTeste(Context ctx) {
        List<Medicamento> lista = new ArrayList<>();
        for (Map.Entry<String, ?> e : testes(ctx).getAll().entrySet()) {
            String[] c = ((String) e.getValue()).split("\n", -1);
            Medicamento m = new Medicamento();
            m.id = e.getKey();
            m.nome = c[0];
            m.dosagem = c[1];
            m.formato = c[2];
            m.quantidadePorToma = Double.parseDouble(c[3]);
            m.instrucao = c[4];
            m.horarios = new ArrayList<>(Arrays.asList(c[5].split(",")));
            lista.add(m);
        }
        return lista;
    }

    public static void apagarTestes(Context ctx) {
        testes(ctx).edit().clear().apply();
    }
}
