package pt.ubi.voluntariate.ui.institution;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.Timestamp;

import java.util.Calendar;
import java.util.TimeZone;

import pt.ubi.voluntariate.databinding.FragmentPublishBinding;
import pt.ubi.voluntariate.model.Categorias;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.util.Formatos;

/** Nova necessidade: o que é preciso, quando, onde, quantas pessoas e categoria. */
public class PublishFragment extends Fragment {

    private FragmentPublishBinding b;
    private InstitutionViewModel vm;

    // Estado do formulário (-1 = ainda não escolhido)
    private int ano = -1, mes, dia;
    private int hIni = -1, mIni, hFim = -1, mFim;
    private int vagas = 3;
    private static final String ESTADO = "escolhas";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentPublishBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(requireActivity()).get(InstitutionViewModel.class);

        for (int i = 0; i < Categorias.TODAS.size(); i++) {
            Chip c = new Chip(requireContext());
            c.setText(Categorias.TODAS.get(i));
            c.setCheckable(true);
            c.setId(View.generateViewId());
            b.chipsCategoria.addView(c);
            if (i == 0) c.setChecked(true);
        }

        b.btnData.setOnClickListener(v -> escolherData());
        b.btnHoraInicio.setOnClickListener(v -> escolherHora(true));
        b.btnHoraFim.setOnClickListener(v -> escolherHora(false));
        b.btnMenos.setOnClickListener(v -> mudarVagas(-1));
        b.btnMais.setOnClickListener(v -> mudarVagas(+1));
        b.btnPublicar.setOnClickListener(v -> publicar());

        // Depois de rodar o ecrã: repor o que já tinha sido escolhido e voltar a ligar
        // os seletores que estavam abertos (o Android recria-os, mas sem os listeners)
        if (savedInstanceState != null) {
            int[] e = savedInstanceState.getIntArray(ESTADO);
            if (e != null) {
                ano = e[0]; mes = e[1]; dia = e[2];
                hIni = e[3]; mIni = e[4]; hFim = e[5]; mFim = e[6];
                vagas = e[7];
            }
            mostrarEscolhas();
        }
        @SuppressWarnings("unchecked")
        MaterialDatePicker<Long> data = (MaterialDatePicker<Long>) getChildFragmentManager().findFragmentByTag("data");
        if (data != null) ligarData(data);
        for (boolean inicio : new boolean[]{true, false}) {
            MaterialTimePicker hora = (MaterialTimePicker) getChildFragmentManager().findFragmentByTag(tagHora(inicio));
            if (hora != null) ligarHora(hora, inicio);
        }

        vm.getAPublicar().observe(getViewLifecycleOwner(), a -> {
            b.progress.setVisibility(a ? View.VISIBLE : View.GONE);
            b.btnPublicar.setEnabled(!a);
        });
        vm.getPublicado().observe(getViewLifecycleOwner(), ev -> {
            Boolean ok = ev.getSeNaoTratado();
            if (Boolean.TRUE.equals(ok) && getActivity() instanceof InstitutionActivity) {
                ((InstitutionActivity) getActivity()).irParaPainel();
            }
        });
        vm.getMensagem().observe(getViewLifecycleOwner(), ev -> {
            String m = ev.getSeNaoTratado();
            // Mostrado na Activity (e não no fragment) para não desaparecer
            // quando mudamos para o separador Painel depois de publicar
            if (m != null) {
                Snackbar.make(requireActivity().findViewById(android.R.id.content), m,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putIntArray(ESTADO, new int[]{ano, mes, dia, hIni, mIni, hFim, mFim, vagas});
    }

    private void mostrarEscolhas() {
        if (ano >= 0) b.btnData.setText(Formatos.dataLonga(new Timestamp(montar(0, 0).getTime())));
        if (hIni >= 0) b.btnHoraInicio.setText("Das " + hhmm(hIni, mIni));
        if (hFim >= 0) b.btnHoraFim.setText("Às " + hhmm(hFim, mFim));
        b.tvVagas.setText(String.valueOf(vagas));
    }

    private static String hhmm(int h, int m) {
        return String.format(Formatos.PT, "%02d:%02d", h, m);
    }

    private static String tagHora(boolean inicio) {
        return inicio ? "horaInicio" : "horaFim";
    }

    private void mudarVagas(int delta) {
        vagas = Math.max(1, Math.min(50, vagas + delta));
        b.tvVagas.setText(String.valueOf(vagas));
    }

    private void escolherData() {
        CalendarConstraints limites = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.from(MaterialDatePicker.todayInUtcMilliseconds()))
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Quando?")
                .setCalendarConstraints(limites)
                .build();
        ligarData(picker);
        picker.show(getChildFragmentManager(), "data");
    }

    private void ligarData(MaterialDatePicker<Long> picker) {
        picker.addOnPositiveButtonClickListener(millis -> {
            // O DatePicker devolve a meia-noite em UTC do dia escolhido
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.setTimeInMillis(millis);
            ano = utc.get(Calendar.YEAR);
            mes = utc.get(Calendar.MONTH);
            dia = utc.get(Calendar.DAY_OF_MONTH);
            mostrarEscolhas();
        });
    }

    private void escolherHora(boolean inicio) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(inicio ? 10 : 13)
                .setMinute(0)
                .setTitleText(inicio ? "Das" : "Às")
                .build();
        ligarHora(picker, inicio);
        picker.show(getChildFragmentManager(), tagHora(inicio));
    }

    private void ligarHora(MaterialTimePicker picker, boolean inicio) {
        picker.addOnPositiveButtonClickListener(v -> {
            if (inicio) {
                hIni = picker.getHour();
                mIni = picker.getMinute();
            } else {
                hFim = picker.getHour();
                mFim = picker.getMinute();
            }
            mostrarEscolhas();
        });
    }

    private Calendar montar(int h, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(ano, mes, dia, h, m, 0);
        return c;
    }

    private void publicar() {
        String titulo = texto(b.etTitulo.getText());
        String descricao = texto(b.etDescricao.getText());
        String local = texto(b.etLocal.getText());

        b.tilTitulo.setError(null);
        b.tilLocal.setError(null);

        if (titulo.length() < 3) {
            b.tilTitulo.setError("Diz o que é preciso");
            return;
        }
        if (local.isEmpty()) {
            b.tilLocal.setError("Diz onde é");
            return;
        }
        if (ano < 0 || hIni < 0 || hFim < 0) {
            erro("Escolhe o dia e o horário.");
            return;
        }
        Calendar ini = montar(hIni, mIni);
        Calendar fim = montar(hFim, mFim);
        if (!fim.after(ini)) {
            erro("A hora de fim tem de ser depois da hora de início.");
            return;
        }
        if (ini.getTimeInMillis() < System.currentTimeMillis()) {
            erro("Essa hora já passou.");
            return;
        }

        Need n = new Need();
        n.titulo = titulo;
        n.descricao = descricao;
        n.local = local;
        n.inicio = new Timestamp(ini.getTime());
        n.fim = new Timestamp(fim.getTime());
        n.vagas = vagas;
        n.urgente = b.swUrgente.isChecked();
        Chip escolhido = b.chipsCategoria.findViewById(b.chipsCategoria.getCheckedChipId());
        n.categoria = escolhido != null ? escolhido.getText().toString() : Categorias.TODAS.get(0);

        vm.publicar(n);
    }

    private void erro(String m) {
        Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
