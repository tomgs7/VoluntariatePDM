package pt.ubi.voluntariate.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.voluntariate.databinding.ItemSignupBinding;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.util.Formatos;

/** Lista de inscritos de uma necessidade, com os botões "Veio" / "Faltou". */
public class SignupAdapter extends ListAdapter<Signup, SignupAdapter.VH> {

    public interface OnPresenca {
        void onPresenca(Signup s, boolean veio);
    }

    private final OnPresenca onPresenca;
    /** Os botões só aparecem depois de a ação começar. */
    private boolean podeConfirmar = false;

    public SignupAdapter(OnPresenca onPresenca) {
        super(DIFF);
        this.onPresenca = onPresenca;
    }

    public void setPodeConfirmar(boolean pode) {
        if (pode != podeConfirmar) {
            podeConfirmar = pode;
            notifyDataSetChanged();
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemSignupBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Signup s = getItem(position);
        ItemSignupBinding b = h.b;

        b.tvNome.setText(s.nome);
        b.tvAvatar.setText(Formatos.iniciais(s.nome));

        boolean pendente = Signup.PRESENCA_PENDENTE.equals(s.presenca);
        if (Signup.PRESENCA_CONFIRMADA.equals(s.presenca)) {
            b.tvInfo.setText("Presença confirmada · " + Formatos.horas(s.horas));
        } else if (Signup.PRESENCA_FALTOU.equals(s.presenca)) {
            b.tvInfo.setText("Faltou");
        } else {
            b.tvInfo.setText("Inscreveu-se " + Formatos.relativo(s.inscritoEm));
        }

        int vis = podeConfirmar && pendente ? View.VISIBLE : View.GONE;
        b.btnVeio.setVisibility(vis);
        b.btnFaltou.setVisibility(vis);
        b.btnVeio.setOnClickListener(v -> onPresenca.onPresenca(s, true));
        b.btnFaltou.setOnClickListener(v -> onPresenca.onPresenca(s, false));
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemSignupBinding b;

        VH(ItemSignupBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<Signup> DIFF = new DiffUtil.ItemCallback<Signup>() {
        @Override
        public boolean areItemsTheSame(@NonNull Signup a, @NonNull Signup b) {
            return a.uid != null && a.uid.equals(b.uid);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Signup a, @NonNull Signup b) {
            return a.equals(b);
        }
    };
}
