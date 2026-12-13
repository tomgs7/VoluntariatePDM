package pt.ubi.voluntariate.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.security.SecureRandom;

import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Formatos;

/**
 * Única classe que fala com a coleção "needs" e as subcoleções "signups".
 *
 * Nota sobre índices: todas as queries usam no máximo UM campo em filtros/ordenação,
 * por isso não é preciso criar índices compostos na consola do Firebase.
 * A ordenação final é feita na app.
 */
public class NeedRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final NotificationRepository notifications = new NotificationRepository();

    private CollectionReference needs() {
        return db.collection("needs");
    }

    private CollectionReference signups(String needId) {
        return needs().document(needId).collection("signups");
    }

    // ---------------------------------------------------------------------
    // Leituras em tempo real
    // ---------------------------------------------------------------------

    /** Necessidades que ainda não terminaram (ecrã Início do voluntário). */
    public ListenerRegistration listenUpcoming(DataListener<List<Need>> l) {
        Query q = needs().whereGreaterThan("fim", Timestamp.now());
        return listenList(q, l);
    }

    /** Necessidades em que o voluntário está inscrito (ecrã Inscrições). */
    public ListenerRegistration listenMySignups(String uid, DataListener<List<Need>> l) {
        Query q = needs().whereArrayContains("inscritosUids", uid);
        return listenList(q, l);
    }

    /** Necessidades publicadas por uma instituição (Painel). */
    public ListenerRegistration listenByInstitution(String instituicaoId, DataListener<List<Need>> l) {
        Query q = needs().whereEqualTo("instituicaoId", instituicaoId);
        return listenList(q, l);
    }

    public ListenerRegistration listenNeed(String needId, DataListener<Need> l) {
        return needs().document(needId).addSnapshotListener(MetadataChanges.INCLUDE, (doc, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (doc == null) return;
            if (doc.exists()) {
                l.onData(doc.toObject(Need.class), doc.getMetadata().isFromCache());
            } else if (!doc.getMetadata().isFromCache()) {
                // Só o servidor pode dizer que não existe; a cache pode apenas não a ter ainda
                l.onError("Esta ação já não existe.");
            }
        });
    }

    public ListenerRegistration listenSignups(String needId, DataListener<List<Signup>> l) {
        return signups(needId).orderBy("inscritoEm").addSnapshotListener((snap, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (snap != null) {
                l.onData(snap.toObjects(Signup.class), snap.getMetadata().isFromCache());
            }
        });
    }

    /** A minha inscrição nesta necessidade (null se não estiver inscrito). */
    public ListenerRegistration listenSignup(String needId, String uid, DataListener<Signup> l) {
        return signups(needId).document(uid).addSnapshotListener((doc, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (doc != null) l.onData(doc.toObject(Signup.class), doc.getMetadata().isFromCache());
        });
    }

    private ListenerRegistration listenList(Query q, DataListener<List<Need>> l) {
        // INCLUDE: sem isto, se a 1.ª resposta vier da cache e o servidor confirmar os mesmos
        // dados, não chega novo evento e o aviso "Sem ligação" ficava sempre visível.
        return q.addSnapshotListener(MetadataChanges.INCLUDE, (snap, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (snap == null) return;
            List<Need> lista = new ArrayList<>(snap.toObjects(Need.class));
            // Ordena pela data de início (a mais próxima primeiro)
            Collections.sort(lista, (a, b) -> {
                if (a.inicio == null || b.inicio == null) return 0;
                return a.inicio.compareTo(b.inicio);
            });
            l.onData(lista, snap.getMetadata().isFromCache());
        });
    }

    // ---------------------------------------------------------------------
    // Instituição
    // ---------------------------------------------------------------------

    /** Publica uma necessidade e avisa os voluntários interessados nessa causa. */
    public void publish(Need need, Callback<String> cb) {
        need.criadaEm = Timestamp.now();
        need.inscritos = 0;
        need.inscritosUids = new ArrayList<>();
        need.estado = Need.ESTADO_ABERTA;

        needs().add(need)
                .addOnSuccessListener(ref -> {
                    need.id = ref.getId();
                    notifications.notifyInterestedVolunteers(need);
                    cb.onSuccess(ref.getId());
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /** Cancela a necessidade e avisa todos os inscritos. */
    public void cancelNeed(Need need, String motivo, Callback<Void> cb) {
        needs().document(need.id)
                .update("estado", Need.ESTADO_CANCELADA, "motivoCancelamento", motivo)
                .addOnSuccessListener(v -> {
                    notifications.notifyUsers(need.inscritosUids, "Ação cancelada",
                            need.titulo + " foi cancelada. " + motivo, need.id);
                    cb.onSuccess(null);
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /** Prefixo do conteúdo do QR: "voluntariate:<needId>:<código>". */
    private static final String QR_PREFIXO = "voluntariate:";
    /** Caracteres do código secreto que vai dentro do QR. */
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /**
     * Código secreto de check-in desta necessidade (vai dentro do QR). Fica em
     * needs/{id}/privado/qr, que só a instituição dona lê; é criado na 1.ª vez que se pede.
     */
    public void getCodigoCheckin(String needId, Callback<String> cb) {
        DocumentReference ref = needs().document(needId).collection("privado").document("qr");
        ref.get()
                .addOnSuccessListener(doc -> {
                    String token = doc.getString("token");
                    if (token != null) {
                        cb.onSuccess(token);
                        return;
                    }
                    String novo = novoCodigo();
                    ref.set(Collections.singletonMap("token", novo))
                            .addOnSuccessListener(v -> cb.onSuccess(novo))
                            .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /** 6 caracteres aleatórios, ex.: "K7Q9PX". */
    public static String novoCodigo() {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(LETRAS.charAt(r.nextInt(LETRAS.length())));
        return sb.toString();
    }

    public static String conteudoQr(String needId, String codigo) {
        return QR_PREFIXO + needId + ":" + codigo;
    }

    /** O código que vem dentro do QR, ou null se o QR não for desta necessidade. */
    public static String codigoDoQr(String needId, String conteudoQr) {
        String p = QR_PREFIXO + needId + ":";
        return conteudoQr != null && conteudoQr.startsWith(p) ? conteudoQr.substring(p.length()) : null;
    }

    /**
     * Check-in: o voluntário lê o QR que a instituição mostra no local e
     * a presença fica marcada. Numa TRANSAÇÃO, a inscrição passa a 'confirmada' e as horas da ação são somadas
     * ao perfil; só escreve se a presença ainda estiver pendente, para não contar duas vezes.
     * As regras confirmam o código do QR, que a ação está a decorrer e as horas.
     */
    public void checkIn(Need need, String uid, String codigo, Callback<Void> cb) {
        double horas = need.duracaoHoras();
        DocumentReference signupRef = signups(need.id).document(uid);
        DocumentReference userRef = db.collection("users").document(uid);

        db.runTransaction((Transaction.Function<Void>) tx -> {
                    Signup atual = tx.get(signupRef).toObject(Signup.class);
                    if (atual == null) throw new RegraException("Não estás inscrito nesta ação.");
                    if (!Signup.PRESENCA_PENDENTE.equals(atual.presenca)) {
                        throw new RegraException("A tua presença já está marcada.");
                    }
                    tx.update(signupRef,
                            "presenca", Signup.PRESENCA_CONFIRMADA,
                            "horas", horas,
                            "checkinEm", FieldValue.serverTimestamp(),
                            "qrToken", codigo);
                    tx.update(userRef,
                            "horasConfirmadas", FieldValue.increment(horas),
                            "participacoes", FieldValue.increment(1),
                            // As regras usam isto para confirmar que as horas vêm desta inscrição
                            "ultimaConfirmacao", need.id);
                    return null;
                })
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> {
                    boolean recusado = e instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) e).getCode()
                            == FirebaseFirestoreException.Code.PERMISSION_DENIED;
                    cb.onError(recusado ? "Código errado, ou a ação não está a decorrer." : Erros.traduzir(e));
                });
    }

    /** Fecha (ou reabre) as inscrições. */
    public void setEstado(String needId, String estado, Callback<Void> cb) {
        needs().document(needId).update("estado", estado)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    // ---------------------------------------------------------------------
    // Voluntário
    // ---------------------------------------------------------------------

    /**
     * Inscrição com um toque.
     *
     * Usa uma TRANSAÇÃO: lê o nº de inscritos e só escreve se ainda houver vaga.
     * Se dois voluntários tocarem em "Inscrever-me" ao mesmo tempo para a última vaga,
     * o Firestore repete a transação de um deles, que já vê a vaga ocupada e falha.
     */
    public void signUp(String needId, User voluntario, Callback<Void> cb) {
        DocumentReference needRef = needs().document(needId);
        DocumentReference signupRef = signups(needId).document(voluntario.id);

        db.runTransaction((Transaction.Function<Need>) tx -> {
                    DocumentSnapshot snap = tx.get(needRef);
                    Need n = snap.toObject(Need.class);
                    if (n == null) throw new RegraException("Esta ação já não existe.");
                    String motivo = n.motivoParaNaoInscrever(voluntario.id);
                    if (motivo != null) throw new RegraException(motivo);

                    Signup s = new Signup();
                    s.nome = voluntario.nome;
                    s.inscritoEm = Timestamp.now();

                    tx.update(needRef,
                            "inscritos", FieldValue.increment(1),
                            "inscritosUids", FieldValue.arrayUnion(voluntario.id));
                    tx.set(signupRef, s);
                    return n;
                })
                .addOnSuccessListener(n -> {
                    int faltam = n.vagas - n.inscritos - 1;
                    notifications.notifyUser(n.instituicaoId, "Nova inscrição",
                            voluntario.nome + " inscreveu-se em " + n.titulo + ". "
                                    + Formatos.faltam(faltam) + ".", n.id);
                    cb.onSuccess(null);
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /**
     * Cancela a inscrição e liberta a vaga (também numa transação).
     * Depois de a instituição marcar a presença já não é possível cancelar
     * (as regras do Firestore também o impedem).
     */
    public void cancelSignup(String needId, User voluntario, Callback<Void> cb) {
        DocumentReference needRef = needs().document(needId);
        DocumentReference signupRef = signups(needId).document(voluntario.id);

        db.runTransaction((Transaction.Function<Need>) tx -> {
                    Need n = tx.get(needRef).toObject(Need.class);
                    DocumentSnapshot signupSnap = tx.get(signupRef);
                    if (n == null) throw new RegraException("Esta ação já não existe.");
                    if (!n.isInscrito(voluntario.id)) throw new RegraException("Não estás inscrito.");
                    Signup s = signupSnap.toObject(Signup.class);
                    if (s != null && !Signup.PRESENCA_PENDENTE.equals(s.presenca)) {
                        throw new RegraException("A tua presença já foi marcada.");
                    }

                    tx.update(needRef,
                            "inscritos", FieldValue.increment(-1),
                            "inscritosUids", FieldValue.arrayRemove(voluntario.id));
                    if (signupSnap.exists()) tx.delete(signupRef);
                    return n;
                })
                .addOnSuccessListener(n -> {
                    notifications.notifyUser(n.instituicaoId, "Desistência",
                            voluntario.nome + " cancelou em " + n.titulo
                                    + ". A vaga voltou a estar aberta.", n.id);
                    cb.onSuccess(null);
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }
}
