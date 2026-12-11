package pt.ubi.voluntariate.data;

/**
 * Erro de regra de negócio lançado dentro de uma transação
 * (ex.: "já não há vagas"). Não é um erro do Firestore, por isso a
 * transação não é repetida — falha logo com esta mensagem.
 */
public class RegraException extends RuntimeException {
    public RegraException(String mensagem) {
        super(mensagem);
    }
}
