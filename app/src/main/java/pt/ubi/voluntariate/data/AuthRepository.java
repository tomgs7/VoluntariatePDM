package pt.ubi.voluntariate.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import pt.ubi.voluntariate.model.User;

/**
 * Única classe que fala com o Firebase Authentication e com a coleção "users".
 */
public class AuthRepository {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public String getUid() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? null : u.getUid();
    }

    private DocumentReference userRef(String uid) {
        return db.collection("users").document(uid);
    }

    public void login(String email, String password, Callback<User> cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> getUser(r.getUser().getUid(), cb))
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /**
     * Cria a conta no Firebase Auth e depois o documento users/{uid}.
     * Se o perfil não puder ser gravado, apaga a conta acabada de criar: senão ficava
     * uma conta sem perfil e o email deixava de poder ser usado num novo registo.
     */
    public void register(User dados, String password, Callback<User> cb) {
        auth.createUserWithEmailAndPassword(dados.email, password)
                .addOnSuccessListener(r -> {
                    FirebaseUser novo = r.getUser();
                    String uid = novo.getUid();
                    userRef(uid).set(dados)
                            .addOnSuccessListener(v -> {
                                dados.id = uid;
                                cb.onSuccess(dados);
                            })
                            .addOnFailureListener(e -> {
                                String msg = Erros.traduzir(e);
                                novo.delete().addOnCompleteListener(t -> {
                                    // Se nem apagar foi possível, pelo menos não fica com sessão aberta
                                    if (!t.isSuccessful()) auth.signOut();
                                    cb.onError(msg);
                                });
                            });
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    public void getUser(String uid, Callback<User> cb) {
        userRef(uid).get()
                .addOnSuccessListener(doc -> {
                    User u = doc.toObject(User.class);
                    if (u == null) cb.onError("Não encontrámos o teu perfil.");
                    else cb.onSuccess(u);
                })
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    /** Perfil em tempo real (as horas sobem quando a instituição confirma a presença). */
    public ListenerRegistration listenUser(String uid, DataListener<User> l) {
        return userRef(uid).addSnapshotListener((doc, e) -> {
            if (e != null) {
                l.onError(Erros.traduzir(e));
                return;
            }
            if (doc != null && doc.exists()) {
                l.onData(doc.toObject(User.class), doc.getMetadata().isFromCache());
            }
        });
    }

    public void updateCausas(String uid, java.util.List<String> causas, Callback<Void> cb) {
        userRef(uid).update("causas", causas)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(Erros.traduzir(e)));
    }

    public void logout() {
        auth.signOut();
    }
}
