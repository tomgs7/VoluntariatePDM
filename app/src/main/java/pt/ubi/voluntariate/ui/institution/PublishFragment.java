package pt.ubi.voluntariate.ui.institution;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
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
import pt.ubi.voluntariate.util.Chips;
import pt.ubi.voluntariate.util.Formatos;

/** Nova necessidade: o que é preciso, quando, onde, quantas pessoas e categoria. */
public class PublishFragment extends Fragment {

    private FragmentPublishBinding b;
    private InstitutionViewModel vm;

    // Estado do formulário (-1 = ainda não escolhido)
    private int ano = -1, mes, dia;
    private int hIni = -1, mIni, hFim = -1, mFim;
    private int vagas = 3;
    private Double latitude, longitude; // do botão de localização (opcional)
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

        Chips.criar(b.chipsCategoria, Categorias.TODAS, Categorias.TODAS.subList(0, 1));

        b.btnData.setOnClickListener(v -> escolherData());
        b.btnHoraInicio.setOnClickListener(v -> escolherHora(true));
        b.btnHoraFim.setOnClickListener(v -> escolherHora(false));
        b.btnMenos.setOnClickListener(v -> mudarVagas(-1));
        b.btnMais.setOnClickListener(v -> mudarVagas(+1));
        b.btnPublicar.setOnClickListener(v -> publicar());
        b.btnGps.setOnClickListener(v -> usarLocalizacao());

        // Depois de rodar o ecrã: repor o que já tinha sido escolhido e voltar a ligar
        // os seletores que estavam abertos (o Android recria-os, mas sem os listeners)
        if (savedInstanceState != null) {
            int[] e = savedInstanceState.getIntArray(ESTADO);
            if (e != null) {
                ano = e[0]; mes = e[1]; dia = e[2];
                hIni = e[3]; mIni = e[4]; hFim = e[5]; mFim = e[6];
                vagas = e[7];
            }
            if (savedInstanceState.containsKey("lat")) {
                latitude = savedInstanceState.getDouble("lat");
                longitude = savedInstanceState.getDouble("lon");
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
        if (latitude != null) {
            out.putDouble("lat", latitude);
            out.putDouble("lon", longitude);
        }
    }

    private void mostrarEscolhas() {
        if (ano >= 0) b.btnData.setText(Formatos.dataLonga(new Timestamp(montar(0, 0).getTime())));
        if (hIni >= 0) b.btnHoraInicio.setText("Das " + hhmm(hIni, mIni));
        if (hFim >= 0) b.btnHoraFim.setText("Às " + hhmm(hFim, mFim));
        b.tvVagas.setText(String.valueOf(vagas));
        if (latitude != null) {
            b.btnGps.setText(String.format(Formatos.PT, "Localização: %.5f, %.5f (atualizar)", latitude, longitude));
        }
    }

    // ----- Localização (como no Patas de Rua: GPS do telemóvel, sem a biblioteca do Maps) -----

    private final ActivityResultLauncher<String[]> pedirPermissao = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), r -> {
                if (temPermissao()) obterLocalizacao();
                else erro("Sem autorização, não é possível usar a localização.");
            });

    private boolean temPermissao() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void usarLocalizacao() {
        if (temPermissao()) obterLocalizacao();
        else pedirPermissao.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    @SuppressLint("MissingPermission") // só é chamado depois de temPermissao()
    private void obterLocalizacao() {
        LocationManager lm = requireContext().getSystemService(LocationManager.class);
        String fonte = lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER
                : lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
        if (fonte == null) {
            erro("Liga a localização nas definições do telemóvel.");
            return;
        }
        b.btnGps.setText("A obter a localização…");
        // Pede UMA posição e desliga logo o GPS (não gasta bateria)
        LocationManagerCompat.getCurrentLocation(lm, fonte, (CancellationSignal) null,
                ContextCompat.getMainExecutor(requireContext()), local -> {
                    if (b == null) return;
                    if (local == null) {
                        b.btnGps.setText("Usar a minha localização atual");
                        mostrarEscolhas(); // se já havia uma localização, continua a mostrá-la
                        erro("Não foi possível obter a localização.");
                        return;
                    }
                    latitude = local.getLatitude();
                    longitude = local.getLongitude();
                    mostrarEscolhas();
                });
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
        String titulo = Formatos.texto(b.etTitulo.getText());
        String descricao = Formatos.texto(b.etDescricao.getText());
        String local = Formatos.texto(b.etLocal.getText());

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
        if (fim.equals(ini)) {
            erro("A hora de fim tem de ser diferente da de início.");
            return;
        }
        if (!fim.after(ini)) fim.add(Calendar.DAY_OF_MONTH, 1); // ex.: 22h–2h acaba no dia seguinte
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
        n.latitude = latitude;
        n.longitude = longitude;
        Chip escolhido = b.chipsCategoria.findViewById(b.chipsCategoria.getCheckedChipId());
        n.categoria = escolhido != null ? escolhido.getText().toString() : Categorias.TODAS.get(0);

        vm.publicar(n);
    }

    private void erro(String m) {
        Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
