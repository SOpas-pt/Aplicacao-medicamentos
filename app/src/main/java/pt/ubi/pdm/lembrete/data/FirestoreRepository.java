package pt.ubi.pdm.lembrete.data;

import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import pt.ubi.pdm.lembrete.App;
import pt.ubi.pdm.lembrete.util.Texto;

/**
 * Repositório REAL (Pessoa A): tudo o que a app guarda vai para o Cloud Firestore.
 * Tem os mesmos métodos da versão de teste das partes B e C.
 *
 *   users/{uid}/perfis/{perfilId}            Perfil (ecrã "Quem está a utilizar?" e ecrãs 01-04)
 *   users/{uid}/medicamentos/{medId}         Medicamento (com perfilId)
 *   users/{uid}/tomas/{medId_yyyyMMddHHmm}   Toma (com perfilId)
 *
 * Vários perfis no mesmo telemóvel: os ecrãs mostram só os dados do perfil aberto
 * (obterMedicamentos, ouvirTomasDoDia, obterTomasEntre...), mas os alarmes tocam para todos
 * (a parte B usa obterTodosMedicamentos; confirmar/marcar uma toma funciona pelo id, seja de que perfil for).
 *
 * - Login anónimo: o uid identifica o telemóvel; nenhum dado pessoal é pedido.
 * - Sem internet o Firestore guarda numa cópia local e envia quando houver rede.
 * - As respostas (callbacks) chegam sempre na thread principal.
 */
public final class FirestoreRepository {

    private static final String TAG = "Repo";

    /** O mesmo contrato da versão de teste: um só método, dá para usar com lambdas. */
    public interface Callback<T> { void aoTerminar(T resultado); }

    /** Para deixar de ouvir as mudanças (chamar no onStop). */
    public interface Registo { void remover(); }

    private static FirestoreRepository instancia;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    // pedidos feitos antes de o login anónimo terminar
    private final List<Runnable> aEsperar = new ArrayList<>();
    private final List<Runnable> seFalhar = new ArrayList<>();
    private boolean aEntrar = false;

    public static synchronized FirestoreRepository get() {
        if (instancia == null) instancia = new FirestoreRepository();
        return instancia;
    }

    private FirestoreRepository() { }

    // ==================================================================
    // Login anónimo
    // ==================================================================

    /** Garante que há utilizador (login anónimo) e só depois corre "depois" (pode ser null). */
    public void garantirLogin(Runnable depois) {
        comLogin(depois, null);
    }

    private void comLogin(Runnable depois, Runnable falhou) {
        if (auth.getCurrentUser() != null) {   // o login fica guardado: normalmente entra logo aqui
            if (depois != null) depois.run();
            return;
        }
        if (depois != null) aEsperar.add(depois);
        if (falhou != null) seFalhar.add(falhou);
        if (aEntrar) return;
        aEntrar = true;
        auth.signInAnonymously().addOnCompleteListener(tarefa -> {
            aEntrar = false;
            List<Runnable> ok = new ArrayList<>(aEsperar);
            List<Runnable> erro = new ArrayList<>(seFalhar);
            aEsperar.clear();
            seFalhar.clear();
            if (auth.getCurrentUser() != null) {
                for (Runnable r : ok) r.run();
            } else {
                Log.e(TAG, "Login anónimo falhou (sem internet?)", tarefa.getException());
                for (Runnable r : erro) r.run();
            }
        });
    }

    /** Corre "acao" com o uid; se o login falhar corre "falhou" (pode ser null). */
    private void comUid(Consumer<String> acao, Runnable falhou) {
        comLogin(() -> acao.accept(auth.getCurrentUser().getUid()), falhou);
    }

    private CollectionReference medicamentos(String uid) {
        return db.collection("users").document(uid).collection("medicamentos");
    }

    private CollectionReference tomas(String uid) {
        return db.collection("users").document(uid).collection("tomas");
    }

    private CollectionReference perfis(String uid) {
        return db.collection("users").document(uid).collection("perfis");
    }

    private static PrefsHelper prefs() {
        return new PrefsHelper(App.contexto());
    }

    /** Id do perfil aberto ("" se nenhum). */
    private static String perfilAtivo() {
        return prefs().getPerfilAtivo();
    }

    /** Um dado sem perfilId (antigo) conta como sendo do perfil aberto. */
    private static boolean doPerfil(String perfilIdDoDado, String perfil) {
        return perfilIdDoDado == null || perfilIdDoDado.isEmpty() || perfilIdDoDado.equals(perfil);
    }

    // ==================================================================
    // Perfis ("Quem está a utilizar?", ecrãs 01-04)
    // ==================================================================

    /** Nova sessão (ecrã 02/03): grava o perfil e devolve-o logo com id. */
    public Perfil criarPerfil(Perfil p) {
        if (p.id == null || p.id.isEmpty()) p.id = novoId();
        if (p.criadoEm == 0) p.criadoEm = System.currentTimeMillis();
        prefs().guardarCopia(p);
        comUid(uid -> perfis(uid).document(p.id).set(p)
                .addOnFailureListener(e -> Log.e(TAG, "criarPerfil", e)), null);
        return p;
    }

    /** Ecrã 07: o contacto do cuidador do perfil aberto mudou. */
    public void atualizarCuidadorDoPerfilAtivo(String cuidadorNome, String cuidadorTelefone) {
        String id = perfilAtivo();
        if (id.isEmpty()) return;
        comUid(uid -> {
            Map<String, Object> upd = new HashMap<>();
            upd.put("cuidadorNome", cuidadorNome);
            upd.put("cuidadorTelefone", cuidadorTelefone);
            perfis(uid).document(id).set(upd, SetOptions.merge());
        }, null);
    }

    /** Todos os perfis deste telemóvel, do mais antigo para o mais recente. Responde sempre. */
    public void obterPerfis(Callback<List<Perfil>> depois) {
        comUid(uid -> perfis(uid).get()
                        .addOnSuccessListener(snap -> {
                            List<Perfil> lista = new ArrayList<>();
                            for (DocumentSnapshot d : snap.getDocuments()) {
                                Perfil p = d.toObject(Perfil.class);
                                if (p == null) continue;
                                if (p.id == null) p.id = d.getId();
                                prefs().guardarCopia(p);
                                lista.add(p);
                            }
                            Collections.sort(lista, (x, y) -> Long.compare(x.criadoEm, y.criadoEm));
                            depois.aoTerminar(lista);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "obterPerfis", e);
                            depois.aoTerminar(new ArrayList<>());
                        }),
                () -> depois.aoTerminar(new ArrayList<>()));
    }

    // ==================================================================
    // Medicamentos
    // ==================================================================

    /**
     * Ecrã 10: grava o medicamento. O id é criado LOGO (sem esperar pela rede), por isso
     * a seguir já se pode chamar AlarmScheduler.agendarMedicamento(ctx, m).
     */
    public void adicionarMedicamento(Medicamento m, Callback<String> depois) {
        if (m.id == null || m.id.isEmpty()) m.id = novoId();
        if (m.perfilId == null || m.perfilId.isEmpty()) m.perfilId = perfilAtivo();
        prefs().lembrarPerfilDoMedicamento(m.id, m.perfilId);
        comUid(uid -> medicamentos(uid).document(m.id).set(m)
                .addOnFailureListener(e -> Log.e(TAG, "adicionarMedicamento", e)), null);
        if (depois != null) depois.aoTerminar(m.id);
    }

    /** Ecrã 11: guardar alterações a um medicamento que já existe. */
    public void atualizarMedicamento(Medicamento m) {
        comUid(uid -> medicamentos(uid).document(m.id).set(m)
                .addOnFailureListener(e -> Log.e(TAG, "atualizarMedicamento", e)), null);
    }

    /**
     * Ecrã 11: pausar (false) ou retomar (true) os lembretes.
     * Ao pausar, as tomas AGENDADAS que ainda não chegaram saem do ecrã Hoje (são apagadas);
     * ao retomar, o AlarmScheduler volta a criar a próxima.
     */
    public void definirAtivo(String medId, boolean ativo) {
        comUid(uid -> {
            medicamentos(uid).document(medId).update("ativo", ativo);
            if (!ativo) apagarTomasFuturas(uid, medId);
        }, null);
    }

    /** Os medicamentos do PERFIL ABERTO (ecrãs). Responde sempre (lista vazia se falhar). */
    public void obterMedicamentos(Callback<List<Medicamento>> depois) {
        String perfil = perfilAtivo();
        comUid(uid -> medicamentos(uid).get()
                        .addOnSuccessListener(snap -> depois.aoTerminar(paraMedicamentos(snap, perfil)))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "obterMedicamentos", e);
                            depois.aoTerminar(new ArrayList<>());
                        }),
                () -> depois.aoTerminar(new ArrayList<>()));
    }

    /** Os medicamentos de TODOS os perfis (parte B: reagendar os alarmes de toda a gente). */
    public void obterTodosMedicamentos(Callback<List<Medicamento>> depois) {
        comUid(uid -> medicamentos(uid).get()
                        .addOnSuccessListener(snap -> {
                            List<Medicamento> lista = paraMedicamentos(snap, null);
                            for (Medicamento m : lista) prefs().lembrarPerfilDoMedicamento(m.id, m.perfilId);
                            depois.aoTerminar(lista);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "obterTodosMedicamentos", e);
                            depois.aoTerminar(new ArrayList<>());
                        }),
                () -> depois.aoTerminar(new ArrayList<>()));
    }

    public Registo ouvirMedicamentos(Callback<List<Medicamento>> ouvinte) {
        String perfil = perfilAtivo();
        RegistoFirestore r = new RegistoFirestore();
        comUid(uid -> {
            if (r.removido) return;
            r.registo = medicamentos(uid).addSnapshotListener((snap, e) -> {
                if (e != null) { Log.e(TAG, "ouvirMedicamentos", e); return; }
                if (snap != null) ouvinte.aoTerminar(paraMedicamentos(snap, perfil));
            });
        }, null);
        return r;
    }

    /** Soma "delta" ao stock (nunca fica abaixo de 0). */
    public void atualizarStock(String medId, double delta) {
        comUid(uid -> {
            DocumentReference ref = medicamentos(uid).document(medId);
            ref.get().addOnSuccessListener(doc -> {
                if (!doc.exists()) return;
                double stock = numero(doc.getDouble("stock"), 0);
                ref.update("stock", Math.max(0, stock + delta));
            });
        }, null);
    }

    /**
     * Quem chama deve também cancelar os alarmes (AlarmScheduler.cancelarMedicamento).
     * O histórico (tomas passadas) fica; as tomas AGENDADAS futuras são apagadas,
     * senão continuavam a aparecer no ecrã Hoje.
     */
    public void apagarMedicamento(String medId) {
        comUid(uid -> {
            medicamentos(uid).document(medId).delete();
            apagarTomasFuturas(uid, medId);
        }, null);
    }

    /** Apaga as tomas deste medicamento ainda AGENDADAS e com hora no futuro. */
    private void apagarTomasFuturas(String uid, String medId) {
        long agora = System.currentTimeMillis();
        // filtro só por um campo: não precisa de índice composto no Firestore
        tomas(uid).whereEqualTo("medicamentoId", medId).get()
                .addOnSuccessListener(snap -> {
                    WriteBatch lote = db.batch();
                    int n = 0;
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Long hora = d.getLong("horaPrevista");
                        if (Toma.AGENDADA.equals(d.getString("estado")) && hora != null && hora > agora) {
                            lote.delete(d.getReference());
                            n++;
                        }
                    }
                    if (n > 0) lote.commit().addOnFailureListener(e -> Log.e(TAG, "apagarTomasFuturas", e));
                })
                .addOnFailureListener(e -> Log.e(TAG, "apagarTomasFuturas", e));
    }

    // ==================================================================
    // Tomas
    // ==================================================================

    /** Pode correr várias vezes para a mesma toma: não muda uma que já existe. */
    public void criarToma(Toma t) {
        comUid(uid -> {
            DocumentReference ref = tomas(uid).document(t.id);
            ref.get().addOnCompleteListener(tarefa -> {
                if (tarefa.isSuccessful() && tarefa.getResult().exists()) return;
                // não existe (ou sem rede e sem cópia local): grava, com o perfil do dono do medicamento
                medicamentos(uid).document(t.medicamentoId).get().addOnCompleteListener(mt -> {
                    if (t.perfilId == null || t.perfilId.isEmpty()) {
                        String dono = mt.isSuccessful() ? mt.getResult().getString("perfilId") : null;
                        t.perfilId = dono != null ? dono : perfilAtivo();
                    }
                    ref.set(t).addOnFailureListener(e -> Log.e(TAG, "criarToma", e));
                });
            });
        }, null);
    }

    /**
     * "Já tomei" (cartão do ecrã 05, notificação ou ecrã 13). Marca TOMADA e desconta o stock.
     * Se a toma já estava TOMADA não faz nada (assim o stock nunca desce duas vezes).
     */
    public void confirmarToma(String tomaId, String medId, int desvioMin) {
        comUid(uid -> {
            DocumentReference tRef = tomas(uid).document(tomaId);
            DocumentReference mRef = medicamentos(uid).document(medId);
            tRef.get().addOnCompleteListener(tt -> {
                if (tt.isSuccessful() && Toma.TOMADA.equals(tt.getResult().getString("estado"))) return;
                mRef.get().addOnCompleteListener(mt -> {
                    WriteBatch lote = db.batch();
                    Map<String, Object> upd = new HashMap<>();
                    upd.put("estado", Toma.TOMADA);
                    upd.put("horaConfirmada", System.currentTimeMillis());
                    upd.put("desvioMin", desvioMin);
                    lote.set(tRef, upd, SetOptions.merge());
                    if (mt.isSuccessful() && mt.getResult().exists()) {
                        double q = numero(mt.getResult().getDouble("quantidadePorToma"), 1);
                        double stock = numero(mt.getResult().getDouble("stock"), 0);
                        lote.update(mRef, "stock", Math.max(0, stock - q));
                    }
                    lote.commit().addOnFailureListener(e -> Log.e(TAG, "confirmarToma", e));
                });
            });
        }, null);
    }

    /** "Enganei-me" (ecrã 14): a toma volta a "estado" e o stock que tinha descido volta. */
    public void desfazerToma(String tomaId, String medId, String estado) {
        comUid(uid -> {
            DocumentReference tRef = tomas(uid).document(tomaId);
            DocumentReference mRef = medicamentos(uid).document(medId);
            tRef.get().addOnCompleteListener(tt -> {
                boolean estavaTomada = tt.isSuccessful()
                        && Toma.TOMADA.equals(tt.getResult().getString("estado"));
                Map<String, Object> upd = new HashMap<>();
                upd.put("estado", estado);
                upd.put("horaConfirmada", 0L);
                upd.put("desvioMin", 0);
                tRef.set(upd, SetOptions.merge());
                if (!estavaTomada) return;
                mRef.get().addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    double q = numero(doc.getDouble("quantidadePorToma"), 1);
                    double stock = numero(doc.getDouble("stock"), 0);
                    mRef.update("stock", stock + q);
                });
            });
        }, null);
    }

    /** ATRASADA ou ESQUECIDA. Uma toma já TOMADA não é alterada. */
    public void marcarToma(String tomaId, String estado) {
        comUid(uid -> {
            DocumentReference ref = tomas(uid).document(tomaId);
            ref.get().addOnCompleteListener(tarefa -> {
                if (tarefa.isSuccessful() && Toma.TOMADA.equals(tarefa.getResult().getString("estado"))) return;
                Map<String, Object> upd = new HashMap<>();
                upd.put("estado", estado);
                ref.set(upd, SetOptions.merge());
            });
        }, null);
    }

    /** As tomas de hoje, por ordem de hora. Avisa outra vez sempre que alguma mudar. */
    public Registo ouvirTomasDoDia(Callback<List<Toma>> ouvinte) {
        long inicio = inicioDoDia(0);
        long fim = inicioDoDia(1);
        String perfil = perfilAtivo();
        RegistoFirestore r = new RegistoFirestore();
        comUid(uid -> {
            if (r.removido) return;
            r.registo = tomas(uid)
                    .whereGreaterThanOrEqualTo("horaPrevista", inicio)
                    .whereLessThan("horaPrevista", fim)
                    .addSnapshotListener((snap, e) -> {
                        if (e != null) { Log.e(TAG, "ouvirTomasDoDia", e); return; }
                        if (snap != null) ouvinte.aoTerminar(paraTomas(snap, perfil));
                    });
        }, null);
        return r;
    }

    /** Tomas com horaPrevista em [inicio, fim[, por ordem de hora. Responde sempre. */
    public void obterTomasEntre(long inicio, long fim, Callback<List<Toma>> depois) {
        String perfil = perfilAtivo();
        comUid(uid -> tomas(uid)
                        .whereGreaterThanOrEqualTo("horaPrevista", inicio)
                        .whereLessThan("horaPrevista", fim)
                        .get()
                        .addOnSuccessListener(snap -> depois.aoTerminar(paraTomas(snap, perfil)))
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "obterTomasEntre", e);
                            depois.aoTerminar(new ArrayList<>());
                        }),
                () -> depois.aoTerminar(new ArrayList<>()));
    }

    // ==================================================================
    // Dados de exemplo (Painel de teste / avaliação pelo docente)
    // ==================================================================

    /** Apaga os medicamentos e as tomas do PERFIL ABERTO (os outros perfis ficam). */
    public void apagarTudo() {
        String perfil = perfilAtivo();
        comUid(uid -> apagarDoPerfil(uid, perfil, null), null);
    }

    /**
     * Apaga os dados do perfil aberto e cria 4 medicamentos fictícios + 7 dias de tomas passadas
     * (com um esquecimento e um atraso). Devolve logo os medicamentos (já com id),
     * para quem chama poder marcar os alarmes.
     */
    public List<Medicamento> carregarExemplo() {
        String perfil = perfilAtivo();
        List<Medicamento> lista = new ArrayList<>();
        lista.add(exemplo("Benuron", "400 mg", "comprimido", 1, "depois de comer", 11, "06:00", "14:00", "22:00"));
        lista.add(exemplo("Metformina", "500 mg", "comprimido", 1, "à refeição", 4, "09:00", "21:00"));
        lista.add(exemplo("Omeprazol", "20 mg", "cápsula", 1, "em jejum", 18, "22:00"));
        lista.add(exemplo("Vitamina D", "", "gota", 4, "", 80, "08:00"));

        List<Toma> passadas = new ArrayList<>();
        long agora = System.currentTimeMillis();
        int n = 0;
        for (Medicamento m : lista) {
            m.id = m.id + "_" + perfil;   // ids diferentes em cada perfil
            m.perfilId = perfil;
            prefs().lembrarPerfilDoMedicamento(m.id, perfil);
            for (String horario : m.horarios) {
                for (int dias = 6; dias >= 0; dias--) {
                    long hora = horaDoDia(horario, -dias);
                    if (hora >= agora) continue;   // o futuro é o AlarmScheduler que marca
                    Toma t = tomaDoPassado(m, hora, ++n);
                    t.perfilId = perfil;
                    passadas.add(t);
                }
            }
        }

        // primeiro apaga, só depois escreve (senão o apagar podia levar os novos)
        comUid(uid -> apagarDoPerfil(uid, perfil, () -> {
            WriteBatch lote = db.batch();
            for (Medicamento m : lista) lote.set(medicamentos(uid).document(m.id), m);
            for (Toma t : passadas) lote.set(tomas(uid).document(t.id), t);
            lote.commit().addOnFailureListener(e -> Log.e(TAG, "carregarExemplo", e));
        }), null);
        return lista;
    }

    private void apagarDoPerfil(String uid, String perfil, Runnable depois) {
        medicamentos(uid).get().addOnCompleteListener(tm ->
                tomas(uid).get().addOnCompleteListener(tt -> {
                    List<DocumentReference> refs = new ArrayList<>();
                    if (tm.isSuccessful()) for (DocumentSnapshot d : tm.getResult()) {
                        if (doPerfil(d.getString("perfilId"), perfil)) refs.add(d.getReference());
                    }
                    if (tt.isSuccessful()) for (DocumentSnapshot d : tt.getResult()) {
                        if (doPerfil(d.getString("perfilId"), perfil)) refs.add(d.getReference());
                    }
                    // um lote do Firestore aceita no máximo 500 operações
                    for (int i = 0; i < refs.size(); i += 450) {
                        WriteBatch lote = db.batch();
                        for (DocumentReference ref : refs.subList(i, Math.min(refs.size(), i + 450))) {
                            lote.delete(ref);
                        }
                        lote.commit();
                    }
                    if (depois != null) depois.run();
                }));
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
        Collections.addAll(m.horarios, horarios);
        return m;
    }

    private static Toma tomaDoPassado(Medicamento m, long hora, int n) {
        Toma t = new Toma(idDaToma(m.id, hora), m.id, Texto.nome(m), hora, Toma.TOMADA);
        if (n % 11 == 4) {
            t.estado = Toma.ESQUECIDA;
        } else {
            t.desvioMin = n % 7 == 3 ? 21 : n % 4 * 2;
            t.horaConfirmada = hora + t.desvioMin * 60_000L;
        }
        return t;
    }

    // ==================================================================
    // Auxiliares
    // ==================================================================

    /** Id aleatório criado no telemóvel (não precisa de rede). */
    private String novoId() {
        return db.collection("ids").document().getId();
    }

    /** medId + "_" + "yyyyMMddHHmm", como no plano. */
    private static String idDaToma(String medId, long hora) {
        return medId + "_" + new SimpleDateFormat("yyyyMMddHHmm", Locale.ROOT).format(new Date(hora));
    }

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

    private static double numero(Double valor, double seNulo) {
        return valor == null ? seNulo : valor;
    }

    /** perfil = null: todos os perfis. */
    private static List<Medicamento> paraMedicamentos(QuerySnapshot snap, String perfil) {
        List<Medicamento> lista = new ArrayList<>();
        for (DocumentSnapshot d : snap.getDocuments()) {
            Medicamento m = d.toObject(Medicamento.class);
            if (m == null) continue;
            if (perfil != null && !doPerfil(m.perfilId, perfil)) continue;
            if (m.id == null) m.id = d.getId();
            lista.add(m);
        }
        Collections.sort(lista, (a, b) -> String.valueOf(a.nome).compareToIgnoreCase(String.valueOf(b.nome)));
        return lista;
    }

    private static List<Toma> paraTomas(QuerySnapshot snap, String perfil) {
        List<Toma> lista = new ArrayList<>();
        for (DocumentSnapshot d : snap.getDocuments()) {
            Toma t = d.toObject(Toma.class);
            if (t == null) continue;
            if (perfil != null && !doPerfil(t.perfilId, perfil)) continue;
            if (t.id == null) t.id = d.getId();
            lista.add(t);
        }
        Collections.sort(lista, (a, b) -> Long.compare(a.horaPrevista, b.horaPrevista));
        return lista;
    }

    /** Liga o Registo dos ecrãs a um ListenerRegistration do Firestore (que pode chegar depois do login). */
    private static final class RegistoFirestore implements Registo {
        ListenerRegistration registo;
        boolean removido;

        @Override
        public void remover() {
            removido = true;
            if (registo != null) registo.remove();
        }
    }
}