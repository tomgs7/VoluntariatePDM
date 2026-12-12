package pt.ubi.voluntariate.ui.institution;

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
import pt.ubi.voluntariate.data.NotificationRepository;
import pt.ubi.voluntariate.model.AppNotification;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Event;

/**
 * ViewModel do lado da instituição, partilhado pelos 3 fragments
 * (Painel, Publicar, Perfil) — é criado com o âmbito da InstitutionActivity.
 */
public class InstitutionViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final NeedRepository needRepo = new NeedRepository();
    private final String uid = authRepo.getUid();

    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<List<Need>> needs = new MutableLiveData<>();
    private final MutableLiveData<Integer> naoLidas = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> aPublicar = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Boolean>> publicado = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> mensagem = new MutableLiveData<>();
    private final List<ListenerRegistration> escutas = new ArrayList<>();

    public InstitutionViewModel() {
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

        escutas.add(needRepo.listenByInstitution(uid, new DataListener<List<Need>>() {
            @Override
            public void onData(List<Need> lista, boolean daCache) {
                needs.setValue(lista);
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        }));

        escutas.add(new NotificationRepository().listenMine(uid, new DataListener<List<AppNotification>>() {
            @Override
            public void onData(List<AppNotification> lista, boolean daCache) {
                int n = 0;
                for (AppNotification a : lista) if (!a.lida) n++;
                naoLidas.setValue(n);
            }

            @Override
            public void onError(String m) {
            }
        }));
    }

    public void publicar(Need n) {
        User u = user.getValue();
        if (u == null) {
            mensagem.setValue(new Event<>("Ainda a carregar o perfil, tenta outra vez."));
            return;
        }
        n.instituicaoId = uid;
        n.instituicaoNome = u.nome;
        aPublicar.setValue(true);
        needRepo.publish(n, new Callback<String>() {
            @Override
            public void onSuccess(String id) {
                aPublicar.setValue(false);
                publicado.setValue(new Event<>(true));
                mensagem.setValue(new Event<>("Publicado!"));
            }

            @Override
            public void onError(String m) {
                aPublicar.setValue(false);
                mensagem.setValue(new Event<>(m));
            }
        });
    }

    public void terminarSessao() {
        for (ListenerRegistration r : escutas) r.remove();
        escutas.clear();
        authRepo.logout();
    }

    // ----- Estatísticas -----

    /** Voluntários inscritos em ações que ainda não terminaram. */
    public static int aCaminho(List<Need> lista) {
        int n = 0;
        for (Need x : lista) if (!x.isCancelada() && !x.jaTerminou()) n += x.inscritos;
        return n;
    }

    /** Necessidades futuras com vagas por preencher. */
    public static int abertas(List<Need> lista) {
        int n = 0;
        for (Need x : lista) {
            if (!x.isCancelada() && !x.jaTerminou() && !x.isEsgotada()
                    && Need.ESTADO_ABERTA.equals(x.estado)) n++;
        }
        return n;
    }

    public static int totalInscricoes(List<Need> lista) {
        int n = 0;
        for (Need x : lista) if (!x.isCancelada()) n += x.inscritos;
        return n;
    }

    /** % das ações já terminadas (e não canceladas) que ficaram com todas as vagas preenchidas. */
    public static int taxaCheias(List<Need> lista) {
        int total = 0, cheias = 0;
        for (Need x : lista) {
            if (x.isCancelada() || !x.jaTerminou()) continue;
            total++;
            if (x.isEsgotada()) cheias++;
        }
        return total == 0 ? 0 : Math.round(100f * cheias / total);
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<List<Need>> getNeeds() {
        return needs;
    }

    public LiveData<Integer> getNaoLidas() {
        return naoLidas;
    }

    public LiveData<Boolean> getAPublicar() {
        return aPublicar;
    }

    public LiveData<Event<Boolean>> getPublicado() {
        return publicado;
    }

    public LiveData<Event<String>> getMensagem() {
        return mensagem;
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration r : escutas) r.remove();
    }
}
