package pt.ubi.voluntariate.ui.volunteer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.data.DataListener;
import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.model.Need;

/** As minhas inscrições, separadas em Próximas e Passadas. */
public class MySignupsViewModel extends ViewModel {

    private final MutableLiveData<List<Need>> proximas = new MutableLiveData<>();
    private final MutableLiveData<List<Need>> passadas = new MutableLiveData<>();
    private final MutableLiveData<String> erro = new MutableLiveData<>();
    private ListenerRegistration escuta;

    public MySignupsViewModel() {
        String uid = new AuthRepository().getUid();
        if (uid == null) return;

        escuta = new NeedRepository().listenMySignups(uid, new DataListener<List<Need>>() {
            @Override
            public void onData(List<Need> lista, boolean daCache) {
                // Lista vazia vinda só da cache = ainda não falámos com o servidor, não "zero inscrições"
                if (daCache && lista.isEmpty()) {
                    erro.setValue("Sem ligação. As tuas inscrições aparecem quando voltares a ter rede.");
                    return;
                }
                erro.setValue(null);
                List<Need> prox = new ArrayList<>();
                List<Need> pass = new ArrayList<>();
                for (Need n : lista) {
                    if (n.isCancelada()) continue; // "Tirámos isto das tuas inscrições"
                    if (n.jaTerminou()) pass.add(n);
                    else prox.add(n);
                }
                Collections.reverse(pass); // passadas: mais recente primeiro
                proximas.setValue(prox);
                passadas.setValue(pass);
            }

            @Override
            public void onError(String m) {
                erro.setValue(m);
            }
        });
    }

    public LiveData<List<Need>> getProximas() {
        return proximas;
    }

    public LiveData<List<Need>> getPassadas() {
        return passadas;
    }

    public LiveData<String> getErro() {
        return erro;
    }

    @Override
    protected void onCleared() {
        if (escuta != null) escuta.remove();
    }
}
