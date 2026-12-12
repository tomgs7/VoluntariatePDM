package pt.ubi.voluntariate.ui.institution;

import android.content.Intent;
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

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.databinding.FragmentDashboardBinding;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.ui.common.NeedAdapter;
import pt.ubi.voluntariate.ui.notifications.NotificationsActivity;

/** Painel: resumo e lista das necessidades da instituição. */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding b;
    private InstitutionViewModel vm;
    private NeedAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentDashboardBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // requireActivity(): o mesmo ViewModel é partilhado com os outros separadores
        vm = new ViewModelProvider(requireActivity()).get(InstitutionViewModel.class);

        adapter = new NeedAdapter(NeedAdapter.Modo.INSTITUICAO, null,
                n -> startActivity(SignupsActivity.intent(requireContext(), n.id)));
        b.rvNeeds.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvNeeds.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        b.rvNeeds.setAdapter(adapter);

        b.btnSino.setOnClickListener(v -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        vm.getUser().observe(getViewLifecycleOwner(), u -> {
            b.tvNome.setText(u.nome);
            b.tvMorada.setText(u.morada);
            b.tvAvatar.setText(u.iniciais());
        });

        vm.getNeeds().observe(getViewLifecycleOwner(), lista -> {
            // Futuras primeiro (por data), depois as que já terminaram
            List<Need> futuras = new ArrayList<>();
            List<Need> passadas = new ArrayList<>();
            for (Need n : lista) {
                if (n.jaTerminou()) passadas.add(n);
                else futuras.add(n);
            }
            futuras.addAll(passadas);
            adapter.submitList(futuras);

            b.tvACaminho.setText(String.valueOf(InstitutionViewModel.aCaminho(lista)));
            b.tvAbertas.setText(String.valueOf(InstitutionViewModel.abertas(lista)));
            b.tvVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });

        vm.getNaoLidas().observe(getViewLifecycleOwner(),
                n -> b.pontoNaoLidas.setVisibility(n > 0 ? View.VISIBLE : View.GONE));

        vm.getMensagem().observe(getViewLifecycleOwner(), ev -> {
            String m = ev.getSeNaoTratado();
            if (m != null) Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
