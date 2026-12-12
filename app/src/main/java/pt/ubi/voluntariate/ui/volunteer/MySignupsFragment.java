package pt.ubi.voluntariate.ui.volunteer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;

import java.util.Collections;
import java.util.List;

import pt.ubi.voluntariate.data.AuthRepository;
import pt.ubi.voluntariate.databinding.FragmentMySignupsBinding;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.ui.common.NeedAdapter;
import pt.ubi.voluntariate.ui.detail.NeedDetailActivity;

public class MySignupsFragment extends Fragment {

    private FragmentMySignupsBinding b;
    private MySignupsViewModel vm;
    private NeedAdapter adapter;
    private int tab = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentMySignupsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(MySignupsViewModel.class);

        adapter = new NeedAdapter(NeedAdapter.Modo.INSCRICOES, new AuthRepository().getUid(),
                n -> startActivity(NeedDetailActivity.intent(requireContext(), n.id)));
        b.rvInscricoes.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvInscricoes.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        b.rvInscricoes.setAdapter(adapter);

        b.tabs.addTab(b.tabs.newTab().setText("Próximas"));
        b.tabs.addTab(b.tabs.newTab().setText("Passadas"));
        b.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab t) {
                tab = t.getPosition();
                atualizar();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab t) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab t) {
            }
        });

        vm.getProximas().observe(getViewLifecycleOwner(), l -> atualizar());
        vm.getPassadas().observe(getViewLifecycleOwner(), l -> atualizar());
        vm.getErro().observe(getViewLifecycleOwner(), m -> atualizar());
    }

    private void atualizar() {
        List<Need> prox = vm.getProximas().getValue();
        List<Need> pass = vm.getPassadas().getValue();
        String erro = vm.getErro().getValue();
        // Até à 1.ª resposta (ou a um erro) mostra-se o "a carregar"
        b.progress.setVisibility(erro == null && (prox == null || pass == null) ? View.VISIBLE : View.GONE);
        if (erro != null && (prox == null || pass == null)) {
            b.tvVazio.setVisibility(View.VISIBLE);
            b.tvVazio.setText(erro);
            return;
        }
        if (prox == null || pass == null) return;

        b.tabs.getTabAt(0).setText("Próximas · " + prox.size());
        b.tabs.getTabAt(1).setText("Passadas · " + pass.size());

        List<Need> lista = tab == 0 ? prox : pass;
        adapter.submitList(lista == null ? Collections.emptyList() : lista);
        b.tvVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvVazio.setText(tab == 0
                ? "Ainda não tens inscrições.\nVai ao Início e inscreve-te com um toque."
                : "Ainda não participaste em nenhuma ação.");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
