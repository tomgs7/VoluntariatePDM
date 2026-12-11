package pt.ubi.voluntariate.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

import java.util.Objects;

/**
 * Documento notifications/{id} — aviso mostrado no ecrã do sino.
 */
public class AppNotification {

    @DocumentId
    public String id;

    public String paraUid;
    public String titulo;
    public String texto;
    public String needId;
    public Timestamp criadaEm;
    public boolean lida;

    public AppNotification() {
        // Construtor vazio obrigatório para o Firestore
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppNotification)) return false;
        AppNotification n = (AppNotification) o;
        return lida == n.lida && Objects.equals(id, n.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, lida);
    }
}
