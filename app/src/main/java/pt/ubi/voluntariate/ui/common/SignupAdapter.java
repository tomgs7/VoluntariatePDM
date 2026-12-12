package pt.ubi.voluntariate.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.voluntariate.databinding.ItemSignupBinding;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.util.Formatos;

/** Lista de inscritos de uma necessidade e o estado da presença (marcada pelo QR). */
public class SignupAdapter extends ListAdapter<Signup, SignupAdapter.VH> {

    public SignupAdapter() {
        super(DIFF);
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

        if (Signup.PRESENCA_CONFIRMADA.equals(s.presenca)) {
            b.tvInfo.setText(s.checkinEm != null
                    ? "Presente (check-in às " + Formatos.hora(s.checkinEm) + ") · " + Formatos.horas(s.horas)
                    : "Presença confirmada · " + Formatos.horas(s.horas));
        } else {
            b.tvInfo.setText("Inscreveu-se " + Formatos.relativo(s.inscritoEm));
        }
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
