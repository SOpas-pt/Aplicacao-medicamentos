package pt.ubi.pdm.lembrete.alarmes;

import android.content.Context;
import android.util.Log;

import java.util.List;
import java.util.function.Consumer;

import pt.ubi.pdm.lembrete.data.FirestoreRepository;
import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.data.Toma;

/**
 * Tudo o que a parte B pede à base de dados passa por aqui (e escreve no Logcat, filtro "Dados").
 * Agora chama o repositório de mentira; no projeto do grupo passa a chamar o FirestoreRepository da Pessoa A.
 *
 * A combinar com a Pessoa A:
 * 1. criarToma pode ser chamado várias vezes para a mesma toma: não pode mudar o estado de uma que já existe.
 * 2. O stock deve ser descontado dentro de confirmarToma (o ecrã 05 também o usa).
 * 3. Se um horário for alterado, a toma AGENDADA antiga fica na base de dados: é preciso apagá-la.
 */
public final class Dados {

    private static final String TAG = "Dados";

    private Dados() { }

    private static FirestoreRepository repo() {
        return FirestoreRepository.get();
    }

    static void criarToma(String tomaId, String medId, String nomeMedicamento, long horaPrevista) {
        Log.i(TAG, "criarToma " + tomaId + " AGENDADA");
        repo().criarToma(new Toma(tomaId, medId, nomeMedicamento, horaPrevista, "AGENDADA"));
    }

    static void confirmarToma(String tomaId, String medId, int desvioMin) {
        Log.i(TAG, "confirmarToma " + tomaId + " desvioMin=" + desvioMin);
        repo().confirmarToma(tomaId, medId, desvioMin);
    }

    /**
     * NOVO, não está no plano (usado pelo "Enganei-me" do ecrã 14): a Pessoa A tem de repor
     * horaConfirmada = null e desvioMin, pôr o estado e devolver o stock que o confirmarToma descontou.
     */
    static void desfazerToma(String tomaId, String medId, String estado) {
        Log.i(TAG, "desfazerToma " + tomaId + " " + estado);
        repo().desfazerToma(tomaId, medId, estado);
    }

    static void marcarToma(String tomaId, String estado) {
        Log.i(TAG, "marcarToma " + tomaId + " " + estado);
        repo().marcarToma(tomaId, estado);
    }

    static void obterMedicamentos(Context ctx, Consumer<List<Medicamento>> callback) {
        repo().obterTodosMedicamentos(callback::accept);   // alarmes de todos os perfis
    }
}
