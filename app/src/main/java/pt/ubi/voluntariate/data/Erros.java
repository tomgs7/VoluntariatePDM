package pt.ubi.voluntariate.data;

import android.util.Log;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/** Converte exceções do Firebase em mensagens simples, em português. */
public final class Erros {

    private Erros() {
    }

    public static String traduzir(Exception e) {
        if (e instanceof RegraException) {
            return e.getMessage();
        }
        if (e.getCause() instanceof RegraException) {
            return e.getCause().getMessage();
        }
        if (e instanceof FirebaseNetworkException) {
            return "Sem ligação à Internet. Tenta outra vez.";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "A palavra-passe tem de ter pelo menos 6 caracteres.";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Já existe uma conta com este email.";
        }
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email ou palavra-passe errados.";
        }
        if (e instanceof FirebaseAuthException
                && "ERROR_OPERATION_NOT_ALLOWED".equals(((FirebaseAuthException) e).getErrorCode())) {
            return "O registo com email e palavra-passe não está ativo no Firebase.";
        }
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code c = ((FirebaseFirestoreException) e).getCode();
            if (c == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Não tens permissão para fazer isto.";
            }
            if (c == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Sem ligação à Internet. Tenta outra vez.";
            }
        }
        Log.w("Erros", "Erro não traduzido", e);
        return "Ocorreu um erro. Tenta outra vez.";
    }
}
