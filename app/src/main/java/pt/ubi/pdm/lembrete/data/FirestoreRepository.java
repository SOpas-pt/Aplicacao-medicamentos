package pt.ubi.pdm.lembrete.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import pt.ubi.pdm.lembrete.App;

/**
 * PROVISÓRIA: versão de mentira do repositório da Pessoa A, para testar sem Firestore.
 * Guarda tudo no telemóvel (SharedPreferences) e avisa os ecrãs quando os dados mudam.
 * Tem os métodos do plano. No projeto do grupo apaga-se e usa-se o FirestoreRepository da Pessoa A
 * (ajustar só as chamadas que tiverem assinaturas diferentes).
 */
public final class FirestoreRepository {

    public interface Callback<T> { void aoTerminar(T resultado); }

    /** Para deixar de ouvir as mudanças (chamar no onStop). */
    public interface Registo { void remover(); }

    private static FirestoreRepository instancia;

    private final SharedPreferences prefs;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final List<Runnable> ouvintes = new ArrayList<>();

    public static synchronized FirestoreRepository get() {
        if (instancia == null) instancia = new FirestoreRepository(App.contexto());
        return instancia;
    }

    private FirestoreRepository(Context ctx) {
        prefs = ctx.getSharedPreferences("repositorio_teste", Context.MODE_PRIVATE);
    }

    // ---- medicamentos ----

    public void adicionarMedicamento(Medicamento m, Callback<String> depois) {
        if (m.id == null) m.id = "med" + System.nanoTime() % 1_000_000_000L;
        guardar("m:" + m.id, jsonDe(m));
        if (depois != null) depois.aoTerminar(m.id);
    }

    public void obterMedicamentos(Callback<List<Medicamento>> depois) {
        depois.aoTerminar(medicamentos());
    }

    public Registo ouvirMedicamentos(Callback<List<Medicamento>> ouvinte) {
        return ouvir(() -> ouvinte.aoTerminar(medicamentos()));
    }

    public void atualizarStock(String medId, double delta) {
        Medicamento m = medicamento(medId);
        if (m == null) return;
        m.stock = Math.max(0, m.stock + delta);
        guardar("m:" + medId, jsonDe(m));
    }

    public void apagarMedicamento(String medId) {
        prefs.edit().remove("m:" + medId).apply();
        notificar();
    }

    // ---- tomas ----

    /** Pode correr várias vezes para a mesma toma: não muda uma que já existe. */
    public void criarToma(Toma t) {
        if (prefs.contains("t:" + t.id)) return;
        guardar("t:" + t.id, jsonDe(t));
    }

    /** O stock desce aqui dentro, para o ecrã 05 e a notificação fazerem o mesmo. */
    public void confirmarToma(String tomaId, String medId, int desvioMin) {
        Toma t = toma(tomaId);
        if (t == null || "TOMADA".equals(t.estado)) return;
        t.estado = "TOMADA";
        t.horaConfirmada = System.currentTimeMillis();
        t.desvioMin = desvioMin;
        guardar("t:" + tomaId, jsonDe(t));
        Medicamento m = medicamento(medId);
        if (m != null) atualizarStock(medId, -m.quantidadePorToma);
    }

    /** "Enganei-me": a toma deixa de estar tomada e o stock volta. */
    public void desfazerToma(String tomaId, String medId, String estado) {
        Toma t = toma(tomaId);
        if (t == null) return;
        boolean estavaTomada = "TOMADA".equals(t.estado);
        t.estado = estado;
        t.horaConfirmada = 0;
        t.desvioMin = 0;
        guardar("t:" + tomaId, jsonDe(t));
        Medicamento m = medicamento(medId);
        if (m != null && estavaTomada) atualizarStock(medId, m.quantidadePorToma);
    }

    public void marcarToma(String tomaId, String estado) {
        Toma t = toma(tomaId);
        if (t == null || "TOMADA".equals(t.estado)) return;
        t.estado = estado;
        guardar("t:" + tomaId, jsonDe(t));
    }

    /** As tomas de hoje, por ordem de hora. Avisa outra vez sempre que algo mudar. */
    public Registo ouvirTomasDoDia(Callback<List<Toma>> ouvinte) {
        return ouvir(() -> ouvinte.aoTerminar(tomasEntre(inicioDoDia(0), inicioDoDia(1))));
    }

    public void obterTomasEntre(long inicio, long fim, Callback<List<Toma>> depois) {
        depois.aoTerminar(tomasEntre(inicio, fim));
    }

    // ---- só para testes ----

    public void apagarTudo() {
        prefs.edit().clear().apply();
        notificar();
    }

    /** 4 medicamentos e os últimos 7 dias de tomas (com um esquecimento e um atraso). Devolve os medicamentos. */
    public List<Medicamento> carregarExemplo() {
        apagarTudo();
        List<Medicamento> lista = new ArrayList<>();
        lista.add(exemplo("Benuron", "400 mg", "comprimido", 1, "depois de comer", 11, "06:00", "14:00", "22:00"));
        lista.add(exemplo("Metformina", "500 mg", "comprimido", 1, "à refeição", 4, "09:00", "21:00"));
        lista.add(exemplo("Omeprazol", "20 mg", "cápsula", 1, "em jejum", 18, "22:00"));
        lista.add(exemplo("Vitamina D", "", "gota", 4, "", 80, "08:00"));

        long agora = System.currentTimeMillis();
        int n = 0;
        for (Medicamento m : lista) {
            guardar("m:" + m.id, jsonDe(m));
            for (String horario : m.horarios) {
                for (int dias = 6; dias >= 0; dias--) {
                    long hora = horaDoDia(horario, -dias);
                    if (hora >= agora) continue; // o futuro é o AlarmScheduler que marca
                    criarToma(tomaDoPassado(m, hora, ++n));
                }
            }
        }
        return lista;
    }

    private static Medicamento exemplo(String nome, String dosagem, String formato, double quantidade,
                                       String instrucao, double stock, String... horarios) {
        Medicamento m = new Medicamento();
        m.id = "ex_" + nome.toLowerCase(Locale.ROOT).replace(" ", "");
        m.nome = nome;
        m.dosagem = dosagem;
        m.formato = formato;
        m.quantidadePorToma = quantidade;
        m.instrucao = instrucao;
        m.stock = stock;
        for (String h : horarios) m.horarios.add(h);
        return m;
    }

    /** A maior parte tomada a horas; de vez em quando uma tomada com atraso ou esquecida. */
    private static Toma tomaDoPassado(Medicamento m, long hora, int n) {
        Toma t = new Toma(idDaToma(m.id, hora), m.id, (m.nome + " " + m.dosagem).trim(), hora, "TOMADA");
        if (n % 11 == 4) {
            t.estado = "ESQUECIDA";
        } else {
            t.desvioMin = n % 7 == 3 ? 21 : n % 4 * 2;
            t.horaConfirmada = hora + t.desvioMin * 60_000L;
        }
        return t;
    }

    // ---- interno ----

    /** medId + "_" + "yyyyMMddHHmm", como no plano. */
    private static String idDaToma(String medId, long hora) {
        return medId + "_" + new SimpleDateFormat("yyyyMMddHHmm", Locale.ROOT).format(new Date(hora));
    }

    /** Hoje (mais "dias") às HH:mm. */
    private static long horaDoDia(String horario, int dias) {
        String[] p = horario.split(":");
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, dias);
        c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(p[0]));
        c.set(Calendar.MINUTE, Integer.parseInt(p[1]));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static long inicioDoDia(int diasDepoisDeHoje) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, diasDepoisDeHoje);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private Registo ouvir(Runnable corpo) {
        ouvintes.add(corpo);
        corpo.run();
        return () -> ouvintes.remove(corpo);
    }

    private void notificar() {
        for (Runnable r : new ArrayList<>(ouvintes)) principal.post(r);
    }

    private void guardar(String chave, String json) {
        prefs.edit().putString(chave, json).apply();
        notificar();
    }

    private List<Medicamento> medicamentos() {
        List<Medicamento> lista = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith("m:")) lista.add(medicamentoDe((String) e.getValue()));
        }
        Collections.sort(lista, (a, b) -> a.nome.compareTo(b.nome));
        return lista;
    }

    private Medicamento medicamento(String id) {
        String json = prefs.getString("m:" + id, null);
        return json == null ? null : medicamentoDe(json);
    }

    private Toma toma(String id) {
        String json = prefs.getString("t:" + id, null);
        return json == null ? null : tomaDe(json);
    }

    private List<Toma> tomasEntre(long inicio, long fim) {
        List<Toma> lista = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (!e.getKey().startsWith("t:")) continue;
            Toma t = tomaDe((String) e.getValue());
            if (t.horaPrevista >= inicio && t.horaPrevista < fim) lista.add(t);
        }
        Collections.sort(lista, (a, b) -> Long.compare(a.horaPrevista, b.horaPrevista));
        return lista;
    }

    // ---- JSON (no Firestore isto seria um documento) ----

    private static String jsonDe(Medicamento m) {
        try {
            return new JSONObject().put("id", m.id).put("nome", m.nome).put("dosagem", m.dosagem)
                    .put("formato", m.formato).put("quantidadePorToma", m.quantidadePorToma)
                    .put("instrucao", m.instrucao).put("horarios", new JSONArray(m.horarios))
                    .put("stock", m.stock).put("avisoStockDias", m.avisoStockDias)
                    .put("fotoLocal", m.fotoLocal).put("ativo", m.ativo).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Medicamento medicamentoDe(String json) {
        try {
            JSONObject j = new JSONObject(json);
            Medicamento m = new Medicamento();
            m.id = j.getString("id");
            m.nome = j.getString("nome");
            m.dosagem = j.optString("dosagem", "");
            m.formato = j.optString("formato", "");
            m.quantidadePorToma = j.optDouble("quantidadePorToma", 1);
            m.instrucao = j.optString("instrucao", "");
            JSONArray h = j.getJSONArray("horarios");
            for (int i = 0; i < h.length(); i++) m.horarios.add(h.getString(i));
            m.stock = j.optDouble("stock", 0);
            m.avisoStockDias = j.optInt("avisoStockDias", 5);
            m.fotoLocal = j.optString("fotoLocal", null);
            m.ativo = j.optBoolean("ativo", true);
            return m;
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String jsonDe(Toma t) {
        try {
            return new JSONObject().put("id", t.id).put("medicamentoId", t.medicamentoId)
                    .put("nomeMedicamento", t.nomeMedicamento).put("estado", t.estado)
                    .put("horaPrevista", t.horaPrevista).put("horaConfirmada", t.horaConfirmada)
                    .put("desvioMin", t.desvioMin).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Toma tomaDe(String json) {
        try {
            JSONObject j = new JSONObject(json);
            Toma t = new Toma(j.getString("id"), j.getString("medicamentoId"),
                    j.optString("nomeMedicamento", ""), j.getLong("horaPrevista"), j.getString("estado"));
            t.horaConfirmada = j.optLong("horaConfirmada", 0);
            t.desvioMin = j.optInt("desvioMin", 0);
            return t;
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
