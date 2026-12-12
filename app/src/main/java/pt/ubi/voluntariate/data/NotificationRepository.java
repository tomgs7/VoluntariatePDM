package pt.ubi.voluntariate.data;

import android.util.Log;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Formatos;

/**
 * Avisos dentro da app (coleção "notifications").
 *
 * Decisão: não usamos Firebase Cloud Messaging porque enviar push a partir do
 * servidor exige Cloud Functions (plano pago Blaze). Em vez disso, cada aviso é
 * um documento no Firestore, escrito pela própria app, e o ecrã do sino escuta-os
 * em tempo real.
 */
public class NotificationRepository {

    /** Limite de escritas por WriteBatch no Firestore é 500. */
    private static final int MAX_BATCH = 450;
    private static final String TAG = "Avisos";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private CollectionReference col() {
        return db.collection("notifications");
    }

    public ListenerRegistration listenMine(String uid, DataListener<List<AppNotification>> l) {
        return col().whereEqualTo("paraUid", uid).addSnapshotListener((snap, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (snap == null) return;
            List<AppNotification> lista = new ArrayList<>(snap.toObjects(AppNotification.class));
            // Mais recentes primeiro
            Collections.sort(lista, (a, b) -> {
                if (a.criadaEm == null || b.criadaEm == null) return 0;
                return b.criadaEm.compareTo(a.criadaEm);
            });
            l.onData(lista, snap.getMetadata().isFromCache());
        });
    }

    public void notifyUser(String uid, String titulo, String texto, String needId) {
        List<String> um = new ArrayList<>();
        um.add(uid);
        notifyUsers(um, titulo, texto, needId);
    }

    public void notifyUsers(List<String> uids, String titulo, String texto, String needId) {
        if (uids == null || uids.isEmpty()) return;
        WriteBatch batch = db.batch();
        int n = 0;
        for (String uid : uids) {
            if (n >= MAX_BATCH) break;
            AppNotification a = new AppNotification();
            a.paraUid = uid;
            a.titulo = titulo;
            a.texto = texto;
            a.needId = needId;
            a.criadaEm = Timestamp.now();
            a.lida = false;
            batch.set(col().document(), a);
            n++;
        }
        // Os avisos são secundários: se falharem, a ação principal já foi feita, por isso só registamos
        batch.commit().addOnFailureListener(e -> Log.w(TAG, "Falhou o envio de avisos", e));
    }

    /** Avisa os voluntários que escolheram a causa desta necessidade. */
    public void notifyInterestedVolunteers(Need need) {
        db.collection("users")
                .whereArrayContains("causas", need.categoria)
                .get()
                .addOnSuccessListener(snap -> {
                    List<String> uids = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        User u = d.toObject(User.class);
                        if (u != null && !u.isInstituicao()) uids.add(d.getId());
                    }
                    String titulo = need.urgente ? "Urgente perto de ti" : "Novo aviso perto de ti";
                    String texto = need.instituicaoNome + " precisa de " + Formatos.pessoas(need.vagas)
                            + ": " + need.titulo + ", " + Formatos.diaCurto(need.inicio)
                            + " às " + Formatos.hora(need.inicio) + ".";
                    notifyUsers(uids, titulo, texto, need.id);
                })
                .addOnFailureListener(e -> Log.w(TAG, "Falhou a procura de voluntários a avisar", e));
    }

    public void markAllRead(List<AppNotification> lista) {
        WriteBatch batch = db.batch();
        int n = 0;
        for (AppNotification a : lista) {
            if (a.lida || n >= MAX_BATCH) continue;
            batch.update(col().document(a.id), "lida", true);
            n++;
        }
        if (n > 0) batch.commit();
    }

    public void markRead(String id) {
        col().document(id).update("lida", true);
    }
}
