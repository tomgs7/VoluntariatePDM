package pt.ubi.voluntariate.data;

/** Resposta de uma operação única (login, publicar, inscrever...). */
public interface Callback<T> {
    void onSuccess(T result);

    void onError(String mensagem);
}
