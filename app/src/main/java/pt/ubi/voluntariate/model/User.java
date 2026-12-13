package pt.ubi.voluntariate.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.IgnoreExtraProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Documento users/{uid}.
 * Serve tanto para voluntários como para instituições (campo "tipo").
 * Os campos morada/descricao/verificada só são usados quando tipo = instituicao.
 */
@IgnoreExtraProperties // ex.: ultimaConfirmacao, que só as regras usam
public class User {

    public static final String TIPO_VOLUNTARIO = "voluntario";
    public static final String TIPO_INSTITUICAO = "instituicao";

    @DocumentId
    public String id;

    public String nome;
    public String email;
    public String tipo;

    // Voluntário
    public List<String> causas = new ArrayList<>();
    public double horasConfirmadas;
    public int participacoes;

    // Instituição
    public String morada;
    public String descricao;
    public boolean verificada;

    public User() {
        // Construtor vazio obrigatório para o Firestore
    }

    @Exclude
    public boolean isInstituicao() {
        return TIPO_INSTITUICAO.equals(tipo);
    }

    /** "Rita Marques" -> "RM" (avatar com iniciais, como no protótipo). */
    public String iniciais() {
        return pt.ubi.voluntariate.util.Formatos.iniciais(nome);
    }
}
