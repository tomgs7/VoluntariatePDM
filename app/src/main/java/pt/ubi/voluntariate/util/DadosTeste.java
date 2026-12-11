package pt.ubi.voluntariate.util;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import com.google.firebase.Timestamp;

import java.util.Calendar;

import pt.ubi.voluntariate.data.Callback;
import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;

/**
 * Só para testes (builds debug): publica algumas necessidades de exemplo em nome da
 * instituição com sessão iniciada. Usa o NeedRepository normal, por isso os dados
 * passam pelas mesmas regras do Firestore e avisam os voluntários interessados.
 */
public final class DadosTeste {

    private DadosTeste() {
    }

    public static boolean disponivel(Context c) {
        return (c.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    /** {titulo, descricao, categoria, local, dias a partir de hoje, hora início, hora fim, vagas, urgente} */
    private static final Object[][] EXEMPLOS = {
            {"Recolha de alimentos no supermercado", "Ajudar a recolher e separar os donativos à porta do supermercado.",
                    "Alimentar", "Continente da Covilhã", 0, 18, 20, 4, true},
            {"Passeio com cães do canil", "Levar os cães a passear no parque. Traz calçado confortável.",
                    "Animais", "Canil Municipal da Covilhã", 1, 10, 12, 3, false},
            {"Tarde de jogos no lar", "Jogar às cartas e conversar com os utentes do lar.",
                    "Idosos", "Lar de Santo António", 2, 15, 17, 2, false},
            {"Limpeza do Parque da Goldra", "Recolha de lixo no parque. Fornecemos luvas e sacos.",
                    "Ambiente", "Parque da Goldra", 3, 9, 13, 10, false},
            {"Explicações de Matemática", "Apoio ao estudo para alunos do 2.º ciclo.",
                    "Educação", "Escola Básica do Rodrigo", 4, 14, 16, 1, true},
            {"Traduzir folhetos informativos", "Traduzir folhetos de português para inglês, a partir de casa.",
                    "Remoto", "Online", 5, 21, 23, 2, false},
            {"Distribuição de refeições", "Entregar refeições quentes a famílias carenciadas.",
                    "Alimentar", "Cozinha Solidária da Covilhã", 6, 12, 14, 5, false},
            {"Plantação de árvores", "Plantar árvores autóctones na serra.",
                    "Ambiente", "Penhas da Saúde", 9, 9, 12, 8, true},
    };

    /** Publica os exemplos e chama {@code fim} com o número de necessidades publicadas. */
    public static void criar(User instituicao, String uid, Callback<Integer> fim) {
        NeedRepository repo = new NeedRepository();
        final int total = EXEMPLOS.length;
        final int[] feitas = {0};
        final int[] ok = {0};
        final String[] erro = {null};

        for (Object[] e : EXEMPLOS) {
            Need n = new Need();
            n.titulo = (String) e[0];
            n.descricao = (String) e[1];
            n.categoria = (String) e[2];
            n.local = (String) e[3];
            n.inicio = data((int) e[4], (int) e[5]);
            int duracaoHoras = (int) e[6] - (int) e[5];
            n.fim = new Timestamp(new java.util.Date(n.inicio.toDate().getTime() + duracaoHoras * 3_600_000L));
            n.vagas = (int) e[7];
            n.urgente = (boolean) e[8];
            n.instituicaoId = uid;
            n.instituicaoNome = instituicao.nome;

            repo.publish(n, new Callback<String>() {
                @Override
                public void onSuccess(String id) {
                    ok[0]++;
                    terminar();
                }

                @Override
                public void onError(String m) {
                    erro[0] = m;
                    terminar();
                }

                private void terminar() {
                    if (++feitas[0] < total) return;
                    if (ok[0] == 0 && erro[0] != null) fim.onError(erro[0]);
                    else fim.onSuccess(ok[0]);
                }
            });
        }
    }

    /** Hoje + {@code dias}, à hora indicada. Se essa hora já passou, passa para o dia seguinte. */
    private static Timestamp data(int dias, int hora) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, dias);
        c.set(Calendar.HOUR_OF_DAY, hora);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() < System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        return new Timestamp(c.getTime());
    }
}
