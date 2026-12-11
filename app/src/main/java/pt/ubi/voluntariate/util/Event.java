package pt.ubi.voluntariate.util;

/**
 * Embrulha um valor de LiveData que só deve ser consumido uma vez
 * (ex.: mostrar um Snackbar). Sem isto, ao rodar o ecrã a mensagem aparecia outra vez.
 */
public class Event<T> {

    private final T conteudo;
    private boolean tratado = false;

    public Event(T conteudo) {
        this.conteudo = conteudo;
    }

    /** Devolve o valor só na primeira vez; depois devolve null. */
    public T getSeNaoTratado() {
        if (tratado) return null;
        tratado = true;
        return conteudo;
    }
}
