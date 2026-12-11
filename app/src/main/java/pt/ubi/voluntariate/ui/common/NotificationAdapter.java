package pt.ubi.voluntariate.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.voluntariate.databinding.ItemNotificationBinding;
import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.util.Formatos;

public class NotificationAdapter extends ListAdapter<AppNotification, NotificationAdapter.VH> {

    public interface OnNotificationClick {
        void onClick(AppNotification n);
    }

    private final OnNotificationClick onClick;

    public NotificationAdapter(OnNotificationClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AppNotification n = getItem(position);
        h.b.tvTitulo.setText(n.titulo);
        h.b.tvTexto.setText(n.texto);
        h.b.tvQuando.setText(Formatos.relativo(n.criadaEm));
        h.b.pontoNaoLida.setVisibility(n.lida ? View.INVISIBLE : View.VISIBLE);
        h.b.getRoot().setOnClickListener(v -> onClick.onClick(n));
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemNotificationBinding b;

        VH(ItemNotificationBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    private static final DiffUtil.ItemCallback<AppNotification> DIFF =
            new DiffUtil.ItemCallback<AppNotification>() {
                @Override
                public boolean areItemsTheSame(@NonNull AppNotification a, @NonNull AppNotification b) {
                    return a.id != null && a.id.equals(b.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull AppNotification a, @NonNull AppNotification b) {
                    return a.equals(b);
                }
            };
}
