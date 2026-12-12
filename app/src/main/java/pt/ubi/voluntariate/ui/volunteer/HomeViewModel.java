package pt.ubi.voluntariate.ui.volunteer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.data.DataListener;
import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.data.NotificationRepository;
import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Event;

/**
 * Ecrã Início do voluntário.
 * Escuta em tempo real: o perfil, as necessidades futuras e as notificações.
 * A lista visível é calculada a partir de (necessidades + filtro escolhido + causas do utilizador).
 */
public class HomeViewModel extends ViewModel {

    public static final String FILTRO_PARA_TI = "Para ti";
    public static final String FILTRO_TUDO = "Tudo";

    private final AuthRepository authRepo = new AuthRepository();
    private final NeedRepository needRepo = new NeedRepository();
    private final NotificationRepository notifRepo = new NotificationRepository();

    private final String uid = authRepo.getUid();

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<List<Need>> todas = new MutableLiveData<>();
    private final MutableLiveData<String> filtro = new MutableLiveData<>(FILTRO_PARA_TI);
    private final MediatorLiveData<List<Need>> visiveis = new MediatorLiveData<>();
    private final MediatorLiveData<Need> proxima = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> offline = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> naoLidas = new MutableLiveData<>(0);
    private final MutableLiveData<Event<String>> erro = new MutableLiveData<>();

    private final List<ListenerRegistration> escutas = new ArrayList<>();

    public HomeViewModel() {
        visiveis.addSource(todas, x -> recalcular());
        visiveis.addSource(filtro, x -> recalcular());
        visiveis.addSource(user, x -> recalcular());
        proxima.addSource(todas, this::calcularProxima);

        if (uid == null) return;

        escutas.add(authRepo.listenUser(uid, new DataListener<User>() {
            @Override
            public void onData(User u, boolean daCache) {
                user.setValue(u);
            }

            @Override
            public void onError(String m) {
                erro.setValue(new Event<>(m));
            }
        }));

        escutas.add(needRepo.listenUpcoming(new DataListener<List<Need>>() {
            @Override
            public void onData(List<Need> lista, boolean daCache) {
                todas.setValue(lista);
                offline.setValue(daCache);
            }

            @Override
            public void onError(String m) {
                erro.setValue(new Event<>(m));
            }
        }));

        escutas.add(notifRepo.listenMine(uid, new DataListener<List<AppNotification>>() {
            @Override
            public void onData(List<AppNotification> lista, boolean daCache) {
                int n = 0;
                for (AppNotification a : lista) if (!a.lida) n++;
                naoLidas.setValue(n);
            }

            @Override
            public void onError(String m) {
                // Não é crítico: o ponto do sino simplesmente não aparece
            }
        }));
    }

    private void recalcular() {
        List<Need> base = todas.getValue();
        User u = user.getValue();
        if (base != null) visiveis.setValue(filtrar(base, filtro.getValue(), u == null ? null : u.causas));
    }

    /** Necessidades a mostrar com este filtro ("Para ti", "Tudo" ou uma causa). Canceladas nunca. */
    public static List<Need> filtrar(List<Need> base, String filtro, List<String> causas) {
        // Sem causas escolhidas, "Para ti" mostra tudo
        boolean semCausas = causas == null || causas.isEmpty();
        List<Need> r = new ArrayList<>();
        for (Need n : base) {
            if (n.isCancelada()) continue;
            if (FILTRO_TUDO.equals(filtro)
                    || (FILTRO_PARA_TI.equals(filtro) && (semCausas || causas.contains(n.categoria)))
                    || (filtro != null && filtro.equals(n.categoria))) {
                r.add(n);
            }
        }
        return r;
    }

    /** "A tua próxima ação": a primeira necessidade futura em que estou inscrito. */
    private void calcularProxima(List<Need> lista) {
        Need p = null;
        if (lista != null) {
            for (Need n : lista) {
                if (n.isInscrito(uid) && !n.isCancelada()) {
                    p = n;
                    break;
                }
            }
        }
        proxima.setValue(p);
    }

    public void setFiltro(String f) {
        filtro.setValue(f);
    }

    public String getUid() {
        return uid;
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<List<Need>> getVisiveis() {
        return visiveis;
    }

    public LiveData<String> getFiltro() {
        return filtro;
    }

    public LiveData<Need> getProxima() {
        return proxima;
    }

    public LiveData<Boolean> getOffline() {
        return offline;
    }

    public LiveData<Integer> getNaoLidas() {
        return naoLidas;
    }

    public LiveData<Event<String>> getErro() {
        return erro;
    }

    @Override
    protected void onCleared() {
        // Muito importante: parar as escutas para não gastar dados nem bateria
        for (ListenerRegistration r : escutas) r.remove();
        escutas.clear();
    }
}
