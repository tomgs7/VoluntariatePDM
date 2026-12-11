package pt.ubi.voluntariate.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

import java.util.Objects;

/**
 * Documento needs/{needId}/signups/{uid} — a inscrição de um voluntário numa necessidade.
 * O id do documento é o uid do voluntário (impede inscrições duplicadas).
 */
public class Signup {

    public static final String PRESENCA_PENDENTE = "pendente";
    public static final String PRESENCA_CONFIRMADA = "confirmada";
    public static final String PRESENCA_FALTOU = "faltou";

    @DocumentId
    public String uid;

    public String nome;
    public Timestamp inscritoEm;
    public String presenca = PRESENCA_PENDENTE;
    public double horas;

    public Signup() {
        // Construtor vazio obrigatório para o Firestore
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Signup)) return false;
        Signup s = (Signup) o;
        return Objects.equals(uid, s.uid) && Objects.equals(presenca, s.presenca)
                && Objects.equals(nome, s.nome);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uid, presenca);
    }
}
