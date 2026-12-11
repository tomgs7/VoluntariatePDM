package pt.ubi.voluntariate.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.data.Callback;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Event;

/** ViewModel partilhado pelos ecrãs de entrada, login e registo. */
public class AuthViewModel extends ViewModel {

    private final AuthRepository repo = new AuthRepository();

    private final MutableLiveData<Boolean> aCarregar = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> erro = new MutableLiveData<>();
    /** Quando tem valor, a Activity navega para o lado certo da app. */
    private final MutableLiveData<User> sessao = new MutableLiveData<>();

    public LiveData<Boolean> getACarregar() {
        return aCarregar;
    }

    public LiveData<Event<String>> getErro() {
        return erro;
    }

    public LiveData<User> getSessao() {
        return sessao;
    }

    public boolean temSessaoAberta() {
        return repo.getCurrentUser() != null;
    }

    /** Se já houver sessão aberta, carrega o perfil e salta o ecrã de entrada. */
    public void verificarSessao() {
        String uid = repo.getUid();
        if (uid == null) return;
        aCarregar.setValue(true);
        repo.getUser(uid, callback());
    }

    public void login(String email, String password) {
        aCarregar.setValue(true);
        repo.login(email, password, callback());
    }

    public void registar(User dados, String password) {
        aCarregar.setValue(true);
        repo.register(dados, password, callback());
    }

    private Callback<User> callback() {
        return new Callback<User>() {
            @Override
            public void onSuccess(User u) {
                aCarregar.setValue(false);
                sessao.setValue(u);
            }

            @Override
            public void onError(String mensagem) {
                aCarregar.setValue(false);
                erro.setValue(new Event<>(mensagem));
            }
        };
    }
}
