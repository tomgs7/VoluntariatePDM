package pt.ubi.voluntariate.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ItemNeedBinding;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.util.Formatos;

/**
 * Lista de necessidades, usada em 3 ecrãs com pequenas diferenças (ver {@link Modo}).
 * ListAdapter + DiffUtil: quando o Firestore manda dados novos só as linhas que mudaram
 * são redesenhadas.
 */
public class NeedAdapter extends ListAdapter<Need, NeedAdapter.VH> {

    public enum Modo {
        /** Início do voluntário: "Faltam 2", "Inscrito" */
        VOLUNTARIO,
        /** As minhas inscrições: "Faltam 2 h", "Falta 1 dia" */
        INSCRICOES,
        /** Painel da instituição: "2 de 3 inscritos" */
        INSTITUICAO
    }

    public interface OnNeedClick {
        void onClick(Need need);
    }

    private final Modo modo;
    private final String uidAtual;
    private final OnNeedClick onClick;

    public NeedAdapter(Modo modo, String uidAtual, OnNeedClick onClick) {
        super(DIFF);
        this.modo = modo;
        this.uidAtual = uidAtual;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNeedBinding b = ItemNeedBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Need n = getItem(position);
        ItemNeedBinding b = h.b;

        String dia = Formatos.diaSemana(n.inicio);
        b.tvDiaSemana.setText(dia);
        b.tvDiaSemana.setTextColor(ContextCompat.getColor(b.getRoot().getContext(),
                "hoje".equals(dia) ? R.color.laranja : R.color.cinza_texto));
        b.tvDiaNumero.setText(Formatos.diaNumero(n.inicio));
        b.tvTitulo.setText(n.titulo);

        String info = Formatos.intervalo(n.inicio, n.fim) + " · ";
        info += modo == Modo.INSTITUICAO
                ? n.inscritos + " de " + n.vagas + " inscritos"
                : n.instituicaoNome;
        b.tvInfo.setText(info);

        aplicarBadge(b.tvBadge, n);
        b.getRoot().setOnClickListener(v -> onClick.onClick(n));
    }

    private void aplicarBadge(TextView badge, Need n) {
        String texto;
        int fundo = R.drawable.bg_badge_neutro;
        int cor = R.color.tinta;

        if (n.isCancelada()) {
            texto = "Cancelada";
        } else if (modo == Modo.INSCRICOES) {
            texto = n.jaTerminou() ? "Terminada" : Formatos.faltaTempo(n.inicio);
            if (!n.jaTerminou()) {
                fundo = R.drawable.bg_badge;
                cor = R.color.laranja;
            }
        } else if (modo == Modo.VOLUNTARIO && n.isInscrito(uidAtual)) {
            texto = "Inscrito";
            fundo = R.drawable.bg_badge_escuro;
            cor = R.color.branco;
        } else if (n.jaTerminou()) {
            texto = "Terminada";
        } else if (n.isEsgotada()) {
            texto = "Completa";
        } else if (Need.ESTADO_FECHADA.equals(n.estado)) {
            texto = "Fechada";
        } else {
            texto = n.urgente ? "Urgente · " + Formatos.faltam(n.vagasLivres())
                    : Formatos.faltam(n.vagasLivres());
            if (n.urgente || n.vagasLivres() == 1) {
                fundo = R.drawable.bg_badge;
                cor = R.color.laranja;
            }
        }

        badge.setText(texto);
        badge.setBackgroundResource(fundo);
        badge.setTextColor(ContextCompat.getColor(badge.getContext(), cor));
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemNeedBinding b;

        VH(ItemNeedBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<Need> DIFF = new DiffUtil.ItemCallback<Need>() {
        @Override
        public boolean areItemsTheSame(@NonNull Need a, @NonNull Need b) {
            return a.id != null && a.id.equals(b.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Need a, @NonNull Need b) {
            return a.equals(b);
        }
    };
}
