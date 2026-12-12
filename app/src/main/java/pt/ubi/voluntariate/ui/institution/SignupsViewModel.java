package pt.ubi.voluntariate.ui.institution;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.data.Callback;
import pt.ubi.voluntariate.data.DataListener;
import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.util.Event;

/** Inscritos de uma necessidade (ao vivo) + QR de check-in + fechar/cancelar. */
public class SignupsViewModel extends ViewModel {

    private final NeedRepository repo = new NeedRepository();

    private final MutableLiveData<Need> need = new MutableLiveData<>();
    private final MutableLiveData<List<Signup>> signups = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> mensagem = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> qr = new MutableLiveData<>();
    private final List<ListenerRegistration> escutas = new ArrayList<>();
    private String needId;

    public void iniciar(String needId) {
        if (this.needId != null || needId == null) return;
        this.needId = needId;

        escutas.add(repo.listenNeed(needId, new DataListener<Need>() {
            @Override
            public void onData(Need n, boolean daCache) {
                need.setValue(n);
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        }));

        escutas.add(repo.listenSignups(needId, new DataListener<List<Signup>>() {
            @Override
            public void onData(List<Signup> lista, boolean daCache) {
                signups.setValue(lista);
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        }));
    }

    public void pedirQr() {
        if (needId == null) return;
        repo.getCheckinQr(needId, new Callback<String>() {
            @Override
            public void onSuccess(String conteudo) {
                qr.setValue(new Event<>(conteudo));
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        });
    }

    public LiveData<Event<String>> getQr() {
        return qr;
    }

    public void alternarInscricoes() {
        Need n = need.getValue();
        if (n == null) return;
        boolean aberta = Need.ESTADO_ABERTA.equals(n.estado);
        repo.setEstado(n.id, aberta ? Need.ESTADO_FECHADA : Need.ESTADO_ABERTA,
                callback(aberta ? "Inscrições fechadas." : "Inscrições reabertas."));
    }

    public void cancelar(String motivo) {
        Need n = need.getValue();
        if (n == null) return;
        repo.cancelNeed(n, motivo, callback("Necessidade cancelada."));
    }

    private Callback<Void> callback(String sucesso) {
        return new Callback<Void>() {
            @Override
            public void onSuccess(Void r) {
                mensagem.setValue(new Event<>(sucesso));
            }

            @Override
            public void onError(String m) {
                mensagem.setValue(new Event<>(m));
            }
        };
    }

    public LiveData<Need> getNeed() {
        return need;
    }

    public LiveData<List<Signup>> getSignups() {
        return signups;
    }

    public LiveData<Event<String>> getMensagem() {
        return mensagem;
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration r : escutas) r.remove();
    }
}
