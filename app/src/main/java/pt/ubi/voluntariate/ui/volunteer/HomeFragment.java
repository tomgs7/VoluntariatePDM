package pt.ubi.voluntariate.ui.volunteer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.databinding.FragmentHomeBinding;
import pt.ubi.voluntariate.model.Categorias;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.ui.common.NeedAdapter;
import pt.ubi.voluntariate.ui.detail.NeedDetailActivity;
import pt.ubi.voluntariate.ui.notifications.NotificationsActivity;
import pt.ubi.voluntariate.util.Formatos;

/** Início do voluntário: filtros por causa, "a tua próxima ação" e a lista de avisos. */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding b;
    private HomeViewModel vm;
    private NeedAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentHomeBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(HomeViewModel.class);

        adapter = new NeedAdapter(NeedAdapter.Modo.VOLUNTARIO, vm.getUid(), this::abrir);
        b.rvNeeds.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvNeeds.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        b.rvNeeds.setAdapter(adapter);

        criarChips();

        b.btnSino.setOnClickListener(v -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        b.btnVerTodas.setOnClickListener(v -> selecionarChip(HomeViewModel.FILTRO_TUDO));

        vm.getUser().observe(getViewLifecycleOwner(), this::mostrarUser);
        vm.getVisiveis().observe(getViewLifecycleOwner(), this::mostrarLista);
        vm.getProxima().observe(getViewLifecycleOwner(), this::mostrarProxima);
        vm.getOffline().observe(getViewLifecycleOwner(),
                off -> b.tvOffline.setVisibility(off ? View.VISIBLE : View.GONE));
        vm.getNaoLidas().observe(getViewLifecycleOwner(),
                n -> b.pontoNaoLidas.setVisibility(n > 0 ? View.VISIBLE : View.GONE));
        vm.getErro().observe(getViewLifecycleOwner(), ev -> {
            String m = ev.getSeNaoTratado();
            if (m != null) Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
        });
    }

    private void criarChips() {
        List<String> filtros = new ArrayList<>();
        filtros.add(HomeViewModel.FILTRO_PARA_TI);
        filtros.add(HomeViewModel.FILTRO_TUDO);
        filtros.addAll(Categorias.TODAS);

        String atual = vm.getFiltro().getValue();
        for (String f : filtros) {
            Chip c = new Chip(requireContext());
            c.setText(f);
            c.setCheckable(true);
            c.setId(View.generateViewId());
            b.chipsFiltro.addView(c);
            if (f.equals(atual)) c.setChecked(true);
        }
        b.chipsFiltro.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            Chip c = group.findViewById(ids.get(0));
            vm.setFiltro(c.getText().toString());
        });
    }

    private void selecionarChip(String texto) {
        for (int i = 0; i < b.chipsFiltro.getChildCount(); i++) {
            Chip c = (Chip) b.chipsFiltro.getChildAt(i);
            if (c.getText().toString().equals(texto)) c.setChecked(true);
        }
    }

    private void mostrarUser(User u) {
        String primeiro = u.nome == null ? "" : u.nome.split(" ")[0];
        b.tvOla.setText("Olá, " + primeiro);
    }

    private void mostrarLista(List<Need> lista) {
        b.progress.setVisibility(View.GONE);
        adapter.submitList(lista);

        String f = vm.getFiltro().getValue();
        User u = vm.getUser().getValue();
        if (HomeViewModel.FILTRO_PARA_TI.equals(f) && u != null && u.causas != null && !u.causas.isEmpty()) {
            b.tvSeccao.setText("Para ti · " + TextUtils.join(", ", u.causas));
        } else {
            b.tvSeccao.setText("Esta semana e próximas");
        }

        boolean vazio = lista.isEmpty();
        b.vazio.setVisibility(vazio ? View.VISIBLE : View.GONE);
        if (vazio) {
            b.tvVazioTitulo.setText(HomeViewModel.FILTRO_TUDO.equals(f) || HomeViewModel.FILTRO_PARA_TI.equals(f)
                    ? "Nada por agora"
                    : "Nada em " + f + ", por agora");
            b.btnVerTodas.setVisibility(HomeViewModel.FILTRO_TUDO.equals(f) ? View.GONE : View.VISIBLE);
        }
    }

    private void mostrarProxima(Need n) {
        if (n == null) {
            b.cardProxima.setVisibility(View.GONE);
            return;
        }
        b.cardProxima.setVisibility(View.VISIBLE);
        b.tvProximaLabel.setText("A tua próxima ação · " + Formatos.faltaTempo(n.inicio).toLowerCase());
        String dia = Formatos.diaCurto(n.inicio);
        if (!dia.isEmpty()) dia = dia.substring(0, 1).toUpperCase() + dia.substring(1);
        b.tvProximaTitulo.setText(dia + ", " + Formatos.hora(n.inicio) + " · " + n.titulo);
        b.tvProximaLocal.setText(n.instituicaoNome + " · " + n.local);
        b.cardProxima.setOnClickListener(v -> abrir(n));
    }

    private void abrir(Need n) {
        startActivity(NeedDetailActivity.intent(requireContext(), n.id));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
