package pt.ubi.voluntariate.ui.institution;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;

import pt.ubi.voluntariate.data.Callback;
import pt.ubi.voluntariate.databinding.FragmentInstitutionProfileBinding;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.DadosTeste;
import pt.ubi.voluntariate.util.Navegacao;

public class InstitutionProfileFragment extends Fragment {

    private FragmentInstitutionProfileBinding b;
    private InstitutionViewModel vm;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentInstitutionProfileBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(requireActivity()).get(InstitutionViewModel.class);

        vm.getUser().observe(getViewLifecycleOwner(), u -> {
            b.tvAvatar.setText(u.iniciais());
            b.tvNome.setText(u.nome);
            b.tvVerificada.setText(u.verificada ? "Instituição verificada" : "Verificação pendente");
            b.tvMorada.setText(u.morada);
            b.tvDescricao.setText(u.descricao == null || u.descricao.isEmpty() ? "—" : u.descricao);
            b.tvEmail.setText(u.email);
        });

        vm.getNeeds().observe(getViewLifecycleOwner(), lista -> {
            b.tvAvisos.setText(String.valueOf(lista.size()));
            b.tvInscricoesTotal.setText(String.valueOf(InstitutionViewModel.totalInscricoes(lista)));
            b.tvTaxa.setText(InstitutionViewModel.taxaCheias(lista) + "%");
        });

        if (DadosTeste.disponivel(requireContext())) {
            b.btnDadosTeste.setVisibility(View.VISIBLE);
            b.btnDadosTeste.setOnClickListener(v -> criarDadosTeste());
        }

        b.btnTerminarSessao.setOnClickListener(v -> {
            vm.terminarSessao();
            Navegacao.irParaEntrada(requireActivity());
        });
    }

    private void criarDadosTeste() {
        User u = vm.getUser().getValue();
        String uid = FirebaseAuth.getInstance().getUid();
        if (u == null || uid == null) {
            Snackbar.make(b.getRoot(), "Ainda a carregar o perfil, tenta outra vez.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        b.btnDadosTeste.setEnabled(false);
        View raiz = requireActivity().findViewById(android.R.id.content);
        DadosTeste.criar(u, uid, new Callback<Integer>() {
            @Override
            public void onSuccess(Integer n) {
                if (b != null) b.btnDadosTeste.setEnabled(true);
                Snackbar.make(raiz, n + " necessidades de teste publicadas.", Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onError(String m) {
                if (b != null) b.btnDadosTeste.setEnabled(true);
                Snackbar.make(raiz, m, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
