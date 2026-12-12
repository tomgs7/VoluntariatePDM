package pt.ubi.voluntariate.ui.volunteer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import pt.ubi.voluntariate.databinding.FragmentProfileBinding;
import pt.ubi.voluntariate.model.Categorias;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Chips;
import pt.ubi.voluntariate.util.Formatos;
import pt.ubi.voluntariate.util.Navegacao;

/** O meu perfil: horas confirmadas, marcos e causas preferidas. */
public class ProfileFragment extends Fragment {

    /** Marcos de horas: a barra mostra o progresso até ao próximo. */
    private static final int[] MARCOS = {5, 10, 25, 50, 100};

    private FragmentProfileBinding b;
    private ProfileViewModel vm;
    private boolean causasPreenchidas = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentProfileBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(ProfileViewModel.class);

        Chips.criar(b.chipsCausas, Categorias.TODAS, null);
        // Depois de rodar o ecrã os chips já vêm repostos: não os apagar com os dados do servidor
        causasPreenchidas = savedInstanceState != null;

        vm.getUser().observe(getViewLifecycleOwner(), this::mostrar);
        vm.getACaminho().observe(getViewLifecycleOwner(), n -> b.tvACaminho.setText(String.valueOf(n)));
        vm.getMensagem().observe(getViewLifecycleOwner(), ev -> {
            String m = ev.getSeNaoTratado();
            if (m != null) Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_SHORT).show();
        });

        b.btnGuardarCausas.setOnClickListener(v -> vm.guardarCausas(Chips.escolhidos(b.chipsCausas)));
        b.btnTerminarSessao.setOnClickListener(v -> {
            vm.terminarSessao();
            Navegacao.irParaEntrada(requireActivity());
        });
    }

    private void mostrar(User u) {
        b.tvAvatar.setText(u.iniciais());
        b.tvNome.setText(u.nome);
        b.tvEmail.setText(u.email);

        double h = u.horasConfirmadas;
        b.tvHoras.setText(h == Math.floor(h) ? String.valueOf((long) h) : String.format(Formatos.PT, "%.1f", h));
        b.tvParticipacoes.setText(String.valueOf(u.participacoes));

        int alvo = MARCOS[MARCOS.length - 1];
        for (int m : MARCOS) {
            if (h < m) {
                alvo = m;
                break;
            }
        }
        b.tvMarco.setText(Formatos.horas(h).replace(" h", "") + " de " + alvo + " h");
        b.progressoMarco.setMax(alvo * 10);
        b.progressoMarco.setProgress((int) Math.min(h * 10, alvo * 10));

        // Só preenche os chips na 1.ª vez, para não apagar o que o utilizador está a mudar
        if (!causasPreenchidas) {
            causasPreenchidas = true;
            for (int i = 0; i < b.chipsCausas.getChildCount(); i++) {
                Chip c = (Chip) b.chipsCausas.getChildAt(i);
                c.setChecked(u.causas != null && u.causas.contains(c.getText().toString()));
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
