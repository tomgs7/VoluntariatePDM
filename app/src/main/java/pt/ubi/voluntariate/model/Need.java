package pt.ubi.voluntariate.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Documento needs/{id} — uma necessidade publicada por uma instituição.
 */
public class Need {

    public static final String ESTADO_ABERTA = "aberta";
    public static final String ESTADO_FECHADA = "fechada";
    public static final String ESTADO_CANCELADA = "cancelada";

    @DocumentId
    public String id;

    public String titulo;
    public String descricao;
    public String categoria;
    public String local;
    /** Coordenadas GPS do local (opcionais: sem elas o Maps procura pelo local escrito). */
    public Double latitude, longitude;

    public String instituicaoId;
    public String instituicaoNome;

    public Timestamp inicio;
    public Timestamp fim;

    public int vagas;
    public int inscritos;
    /** UIDs dos inscritos — permite a query "as minhas inscrições" com whereArrayContains. */
    public List<String> inscritosUids = new ArrayList<>();

    public boolean urgente;
    public String estado = ESTADO_ABERTA;
    public String motivoCancelamento;
    public Timestamp criadaEm;

    public Need() {
        // Construtor vazio obrigatório para o Firestore
    }

    @Exclude
    public int vagasLivres() {
        return Math.max(0, vagas - inscritos);
    }

    @Exclude
    public boolean isCancelada() {
        return ESTADO_CANCELADA.equals(estado);
    }

    @Exclude
    public boolean isEsgotada() {
        return vagasLivres() == 0;
    }

    @Exclude
    public boolean isInscrito(String uid) {
        return uid != null && inscritosUids != null && inscritosUids.contains(uid);
    }

    @Exclude
    public boolean jaTerminou() {
        return fim != null && fim.toDate().getTime() < System.currentTimeMillis();
    }

    @Exclude
    public boolean jaComecou() {
        return inicio != null && inicio.toDate().getTime() <= System.currentTimeMillis();
    }

    /** O que se procura no Google Maps: as coordenadas, se existirem, senão o local escrito. */
    @Exclude
    public String destinoMapa() {
        if (latitude != null && longitude != null) {
            return String.format(Locale.US, "%.6f,%.6f", latitude, longitude);
        }
        if (local == null || local.trim().isEmpty() || "Remoto".equals(categoria)) return ""; // à distância: sem mapa
        return local + ", Portugal"; // sem o país o Maps pode ir para outro sítio
    }

    /** Porque é que este voluntário não se pode inscrever, ou null se pode. */
    @Exclude
    public String motivoParaNaoInscrever(String uid) {
        if (isCancelada() || !ESTADO_ABERTA.equals(estado)) return "As inscrições estão fechadas.";
        if (jaComecou()) return "Esta ação já começou.";
        if (isInscrito(uid)) return "Já estás inscrito.";
        if (isEsgotada()) return "Já não há vagas.";
        return null;
    }

    /** Duração em horas (ex.: 10h30–13h = 2.5). Usada para as horas confirmadas. */
    @Exclude
    public double duracaoHoras() {
        if (inicio == null || fim == null) return 0;
        long ms = fim.toDate().getTime() - inicio.toDate().getTime();
        return Math.max(0, ms / 3_600_000.0);
    }

    // Usado pelo DiffUtil dos adapters
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Need)) return false;
        Need n = (Need) o;
        return vagas == n.vagas && inscritos == n.inscritos && urgente == n.urgente
                && Objects.equals(id, n.id) && Objects.equals(titulo, n.titulo)
                && Objects.equals(estado, n.estado) && Objects.equals(inicio, n.inicio)
                && Objects.equals(fim, n.fim) && Objects.equals(inscritosUids, n.inscritosUids);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, titulo, estado, inscritos);
    }
}
