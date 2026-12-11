package pt.ubi.voluntariate.ui.volunteer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.data.Callback;
import pt.ubi.voluntariate.data.DataListener;
import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Event;

public class ProfileViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final String uid = authRepo.getUid();

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<Integer> aCaminho = new MutableLiveData<>(0);
    private final MutableLiveData<Event<String>> mensagem = new MutableLiveData<>();
    private final List<ListenerRegistration> escutas = new ArrayList<>();

    public ProfileViewModel() {
        if (uid == null) return;

        escutas.add(authRepo.listenUser(uid, new DataListener<User>() {
            @Override
            public void onData(User u, boolean daCache) {
                user.setValue(u);
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        }));

        escutas.add(new NeedRepository().listenMySignups(uid, new DataListener<List<Need>>() {
            @Override
            public void onData(List<Need> lista, boolean daCache) {
                int n = 0;
                for (Need x : lista) if (!x.jaTerminou() && !x.isCancelada()) n++;
                aCaminho.setValue(n);
            }

            @Override
            public void onError(String m) {
            }
        }));
    }

    public void guardarCausas(List<String> causas) {
        authRepo.updateCausas(uid, causas, new Callback<Void>() {
            @Override
            public void onSuccess(Void r) {
                mensagem.setValue(new Event<>("Preferências guardadas."));
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        });
    }

    public void terminarSessao() {
        for (ListenerRegistration r : escutas) r.remove();
        escutas.clear();
        authRepo.logout();
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Integer> getACaminho() {
        return aCaminho;
    }

    public LiveData<Event<String>> getMensagem() {
        return mensagem;
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration r : escutas) r.remove();
    }
}
