package pt.ubi.voluntariate.data;

/**
 * Resposta de uma escuta em tempo real (addSnapshotListener).
 * É chamada de novo sempre que os dados mudam no Firestore.
 *
 * @param <T> tipo dos dados
 */
public interface DataListener<T> {
    /**
     * @param dados     dados atuais
     * @param daCache   true quando os dados vêm da cache local (sem ligação à Internet)
     */
    void onData(T dados, boolean daCache);

    void onError(String mensagem);
}
