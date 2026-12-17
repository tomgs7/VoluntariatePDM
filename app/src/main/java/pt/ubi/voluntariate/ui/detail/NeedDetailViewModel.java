package pt.ubi.voluntariate.ui.detail;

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
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Event;

/** Detalhe de uma necessidade + inscrever / cancelar inscrição. */
public class NeedDetailViewModel extends ViewModel {

    private final AuthRepository authRepo = new AuthRepository();
    private final NeedRepository needRepo = new NeedRepository();
    private final String uid = authRepo.getUid();

    private final MutableLiveData<Need> need = new MutableLiveData<>();
    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<Signup> minhaInscricao = new MutableLiveData<>();
    private final MutableLiveData<Boolean> offline = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> aProcessar = new MutableLiveData<>(false);
    private final MutableLiveData<Event<String>> mensagem = new MutableLiveData<>();
    private final List<ListenerRegistration> escutas = new ArrayList<>();

    private String needId;

    /** Chamado pela Activity com o id que veio no Intent. Só arranca uma vez. */
    public void iniciar(String needId) {
        if (this.needId != null || needId == null || uid == null) return;
        this.needId = needId;

        escutas.add(needRepo.listenNeed(needId, new DataListener<Need>() {
            @Override
            public void onData(Need n, boolean daCache) {
                need.setValue(n);
                offline.setValue(daCache);
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        }));

        escutas.add(authRepo.listenUser(uid, new DataListener<User>() {
            @Override
            public void onData(User u, boolean daCache) {
                user.setValue(u);
            }

            @Override
            public void onError(String m) {
            }
        }));

        escutas.add(needRepo.listenSignup(needId, uid, new DataListener<Signup>() {
            @Override
            public void onData(Signup s, boolean daCache) {
                minhaInscricao.setValue(s);
            }

            @Override
            public void onError(String m) {
            }
        }));
    }

    public void inscrever() {
        User u = user.getValue();
        if (u == null) return;
        aProcessar.setValue(true);
        needRepo.signUp(needId, u, resultado("Estás inscrito! Até lá."));
    }

    public void checkInQr(String conteudoQr) {
        String codigo = NeedRepository.codigoDoQr(needId, conteudoQr);
        if (codigo == null) mensagem.setValue(new Event<>("Este QR não é o desta ação."));
        else checkIn(codigo);
    }

    /** Check-in com o código escrito à mão (quando não dá para ler o QR). */
    public void checkInCodigo(String texto) {
        String codigo = texto == null ? "" : texto.trim().toUpperCase(java.util.Locale.ROOT);
        if (codigo.length() != 6) mensagem.setValue(new Event<>("O código tem 6 caracteres."));
        else checkIn(codigo);
    }

    private void checkIn(String codigo) {
        Need n = need.getValue();
        if (uid == null || n == null) return;
        aProcessar.setValue(true);
        needRepo.checkIn(n, uid, codigo, resultado("Presença marcada! As horas já contam no teu perfil."));
    }

    public void cancelarInscricao() {
        User u = user.getValue();
        if (u == null) return;
        aProcessar.setValue(true);
        needRepo.cancelSignup(needId, u, resultado("Inscrição cancelada. A vaga ficou livre."));
    }

    private Callback<Void> resultado(String sucesso) {
        return new Callback<Void>() {
            @Override
            public void onSuccess(Void r) {
                aProcessar.setValue(false);
                mensagem.setValue(new Event<>(sucesso));
            }

            @Override
            public void onError(String m) {
                aProcessar.setValue(false);
                mensagem.setValue(new Event<>(m));
            }
        };
    }

    public String getUid() {
        return uid;
    }

    public LiveData<Need> getNeed() {
        return need;
    }

    public LiveData<Signup> getMinhaInscricao() {
        return minhaInscricao;
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Boolean> getOffline() {
        return offline;
    }

    public LiveData<Boolean> getAProcessar() {
        return aProcessar;
    }

    public LiveData<Event<String>> getMensagem() {
        return mensagem;
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration r : escutas) r.remove();
    }
}
