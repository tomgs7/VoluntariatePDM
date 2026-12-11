package pt.ubi.voluntariate.ui.notifications;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.voluntariate.databinding.ActivityNotificationsBinding;
import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.ui.common.NotificationAdapter;
import pt.ubi.voluntariate.ui.detail.NeedDetailActivity;
import pt.ubi.voluntariate.ui.institution.SignupsActivity;
import pt.ubi.voluntariate.util.Janela;

/** Ecrã do sino — serve para voluntários e para instituições. */
public class NotificationsActivity extends AppCompatActivity {

    private ActivityNotificationsBinding b;
    private NotificationsViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        vm = new ViewModelProvider(this).get(NotificationsViewModel.class);

        NotificationAdapter adapter = new NotificationAdapter(this::abrir);
        b.rvNotificacoes.setLayoutManager(new LinearLayoutManager(this));
        b.rvNotificacoes.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        b.rvNotificacoes.setAdapter(adapter);

        b.btnVoltar.setOnClickListener(v -> finish());
        b.btnMarcarLidas.setOnClickListener(v -> vm.marcarTodasComoLidas());

        vm.getLista().observe(this, lista -> {
            adapter.submitList(lista);
            b.tvVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void abrir(AppNotification n) {
        vm.marcarComoLida(n);
        if (n.needId == null) return;
        User u = vm.getUser().getValue();
        if (u != null && u.isInstituicao()) {
            startActivity(SignupsActivity.intent(this, n.needId));
        } else {
            startActivity(NeedDetailActivity.intent(this, n.needId));
        }
    }
}
