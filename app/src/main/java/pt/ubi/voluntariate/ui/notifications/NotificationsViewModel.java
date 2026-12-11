package pt.ubi.voluntariate.ui.notifications;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.data.DataListener;
import pt.ubi.voluntariate.data.NotificationRepository;
import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.model.User;

public class NotificationsViewModel extends ViewModel {

    private final NotificationRepository repo = new NotificationRepository();
    private final MutableLiveData<List<AppNotification>> lista = new MutableLiveData<>();
    private final MutableLiveData<User> user = new MutableLiveData<>();
    private ListenerRegistration escuta;
    private ListenerRegistration escutaUser;

    public NotificationsViewModel() {
        AuthRepository auth = new AuthRepository();
        String uid = auth.getUid();
        if (uid == null) return;

        escuta = repo.listenMine(uid, new DataListener<List<AppNotification>>() {
            @Override
            public void onData(List<AppNotification> dados, boolean daCache) {
                lista.setValue(dados);
            }

            @Override
            public void onError(String m) {
            }
        });

        // Para saber se ao tocar num aviso abrimos o detalhe (voluntário) ou os inscritos (instituição)
        escutaUser = auth.listenUser(uid, new DataListener<User>() {
            @Override
            public void onData(User u, boolean daCache) {
                user.setValue(u);
            }

            @Override
            public void onError(String m) {
            }
        });
    }

    public void marcarTodasComoLidas() {
        List<AppNotification> l = lista.getValue();
        if (l != null) repo.markAllRead(l);
    }

    public void marcarComoLida(AppNotification n) {
        if (!n.lida) repo.markRead(n.id);
    }

    public LiveData<List<AppNotification>> getLista() {
        return lista;
    }

    public LiveData<User> getUser() {
        return user;
    }

    @Override
    protected void onCleared() {
        if (escuta != null) escuta.remove();
        if (escutaUser != null) escutaUser.remove();
    }
}
