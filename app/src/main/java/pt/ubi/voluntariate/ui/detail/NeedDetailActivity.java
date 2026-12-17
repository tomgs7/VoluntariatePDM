package pt.ubi.voluntariate.ui.detail;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.Timestamp;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivityNeedDetailBinding;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Formatos;
import pt.ubi.voluntariate.util.Janela;

/**
 * Detalhe e inscrição. O mesmo ecrã mostra os estados do protótipo:
 * disponível, inscrito, esgotado, cancelada e sem ligação.
 */
public class NeedDetailActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "needId";

    private ActivityNeedDetailBinding b;
    private NeedDetailViewModel vm;
    /** Volta a desenhar o ecrã quando a ação começa ou acaba (ex.: "Cancelar" passa a "Fazer check-in"). */
    private final Runnable aoMudarDeFase = this::mostrar;

    public static Intent intent(Context c, String needId) {
        return new Intent(c, NeedDetailActivity.class).putExtra(EXTRA_ID, needId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityNeedDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        b.tvLocal.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_place, 0, 0, 0);
        b.btnVoltar.setOnClickListener(v -> finish());

        vm = new ViewModelProvider(this).get(NeedDetailViewModel.class);
        vm.iniciar(getIntent().getStringExtra(EXTRA_ID));

        vm.getNeed().observe(this, n -> mostrar());
        vm.getUser().observe(this, u -> mostrar());
        vm.getMinhaInscricao().observe(this, s -> mostrar());
        vm.getOffline().observe(this, o -> mostrar());
        vm.getAProcessar().observe(this, p -> mostrar());
        vm.getMensagem().observe(this, ev -> {
            String m = ev.getSeNaoTratado();
            if (m != null) Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
        });
    }

    private void mostrar() {
        Need n = vm.getNeed().getValue();
        if (n == null) return;
        agendarProximaFase(n);
        User u = vm.getUser().getValue();
        boolean offline = Boolean.TRUE.equals(vm.getOffline().getValue());
        boolean aProcessar = Boolean.TRUE.equals(vm.getAProcessar().getValue());
        boolean inscrito = n.isInscrito(vm.getUid());

        // Cabeçalho
        b.tvQuando.setText(Formatos.maiuscula(Formatos.diaCurto(n.inicio)));
        b.tvHoraInicio.setText(Formatos.hora(n.inicio));
        b.tvHoraFim.setText("– " + Formatos.hora(n.fim));
        b.tvData.setText(Formatos.dataLonga(n.inicio));
        b.tvTitulo.setText(n.titulo);
        b.tvInstituicao.setText(n.instituicaoNome);
        b.tvInstAvatar.setText(Formatos.iniciais(n.instituicaoNome));
        b.tvLocal.setText(n.local);
        b.btnMapa.setVisibility(n.destinoMapa().isEmpty() ? View.GONE : View.VISIBLE);
        b.btnMapa.setOnClickListener(v -> abrirMapa(n));
        b.tvDescricao.setText(n.descricao);

        int ocupadas = n.inscritos;
        b.tvVagas.setText(n.isEsgotada()
                ? "As " + n.vagas + " vagas estão preenchidas"
                : (n.vagasLivres() == 1 ? "Falta 1 pessoa" : "Faltam " + n.vagasLivres() + " pessoas")
                + " · " + ocupadas + " de " + n.vagas);

        // Etiqueta de estado
        if (n.isCancelada()) etiqueta("Cancelada", R.drawable.bg_badge_escuro, R.color.branco);
        else if (inscrito) etiqueta("Inscrito", R.drawable.bg_badge_escuro, R.color.branco);
        else if (n.isEsgotada()) etiqueta("Esgotado", R.drawable.bg_badge_escuro, R.color.branco);
        else if (n.urgente) etiqueta("Urgente", R.drawable.bg_badge, R.color.laranja);
        else b.tvEstado.setVisibility(View.GONE);

        // Ação cancelada
        b.tvCancelada.setVisibility(n.isCancelada() ? View.VISIBLE : View.GONE);
        if (n.isCancelada()) {
            String motivo = n.motivoCancelamento == null || n.motivoCancelamento.isEmpty()
                    ? "" : "\n\nMensagem da instituição: " + n.motivoCancelamento;
            b.tvCancelada.setText("Esta ação foi cancelada. Não precisas de fazer nada." + motivo);
            b.tvVagas.setVisibility(View.GONE);
        } else {
            b.tvVagas.setVisibility(View.VISIBLE);
        }

        // Botão principal
        b.tvNotaBotao.setVisibility(View.GONE);
        b.btnCodigo.setVisibility(View.GONE);
        boolean souInstituicao = u != null && u.isInstituicao();

        if (souInstituicao || n.isCancelada() || n.jaTerminou()) {
            b.btnAcao.setVisibility(View.GONE);
            return;
        }
        b.btnAcao.setVisibility(View.VISIBLE);

        Signup minha = vm.getMinhaInscricao().getValue();
        if (inscrito && minha != null && Signup.PRESENCA_CONFIRMADA.equals(minha.presenca)) {
            b.btnAcao.setText("Presença marcada");
            b.btnAcao.setEnabled(false);
            nota(Formatos.horas(minha.horas) + " já contam no teu perfil. Obrigado!");
        } else if (inscrito && n.jaComecou()) {
            b.btnAcao.setText(aProcessar ? "A fazer check-in…" : "Fazer check-in");
            b.btnAcao.setEnabled(!aProcessar && !offline);
            b.btnAcao.setOnClickListener(v -> lerQr.launch(new ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt("Aponta para o QR que a instituição te mostra")
                    .setBeepEnabled(false)));
            nota("Já no local, lê o QR que a instituição te mostra: é assim que a tua presença fica marcada.");
            // Alternativa se a câmara não ler o QR: escrever o código que aparece por baixo dele
            b.btnCodigo.setVisibility(View.VISIBLE);
            b.btnCodigo.setEnabled(!aProcessar && !offline);
            b.btnCodigo.setOnClickListener(v -> pedirCodigo());
        } else if (inscrito) {
            b.btnAcao.setText("Cancelar inscrição");
            b.btnAcao.setEnabled(!aProcessar && !offline);
            b.btnAcao.setOnClickListener(v -> confirmarCancelamento());
            nota("Se não puderes ir, cancela para libertar a vaga.");
        } else if (n.isEsgotada() || !Need.ESTADO_ABERTA.equals(n.estado)) {
            b.btnAcao.setText(n.isEsgotada() ? "Sem vagas" : "Inscrições fechadas");
            b.btnAcao.setEnabled(false);
            nota("Às vezes alguém desiste. Se abrir vaga, ela aparece aqui.");
        } else if (n.jaComecou()) {
            b.btnAcao.setText("A ação já começou");
            b.btnAcao.setEnabled(false);
        } else {
            b.btnAcao.setText(aProcessar ? "A inscrever…" : "Inscrever-me");
            b.btnAcao.setEnabled(!aProcessar && !offline && u != null);
            b.btnAcao.setOnClickListener(v -> vm.inscrever());
        }

        if (offline) nota("Sem rede: inscrever, cancelar e fazer check-in precisam de ligação.");
    }

    private void agendarProximaFase(Need n) {
        b.getRoot().removeCallbacks(aoMudarDeFase);
        Timestamp fase = !n.jaComecou() ? n.inicio : !n.jaTerminou() ? n.fim : null;
        if (fase != null) {
            long espera = fase.toDate().getTime() - System.currentTimeMillis() + 1000;
            b.getRoot().postDelayed(aoMudarDeFase, Math.max(1000, espera));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        b.getRoot().removeCallbacks(aoMudarDeFase);
    }

    // Abre a câmara (a biblioteca pede a permissão) e devolve o texto do QR; null se o utilizador voltou atrás
    private final ActivityResultLauncher<ScanOptions> lerQr = registerForActivityResult(new ScanContract(), r -> {
        if (r.getContents() != null) vm.checkInQr(r.getContents());
    });

    /** Abre o sítio na app Google Maps (ou no browser) por Intent implícito, como no Patas de Rua. */
    private void abrirMapa(Need n) {
        Uri uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(n.destinoMapa()));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Snackbar.make(b.getRoot(), "Não há nenhuma app para abrir mapas.", Snackbar.LENGTH_LONG).show();
        }
    }

    /** Check-in sem câmara: o voluntário escreve o código de 6 caracteres que a instituição mostra. */
    private void pedirCodigo() {
        EditText et = new EditText(this);
        et.setHint("Ex.: K7Q9PX");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        et.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new InputFilter.LengthFilter(6)});
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Código de check-in")
                .setMessage("Pede à instituição o código que aparece por baixo do QR.")
                .setView(box)
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Marcar presença", (d, w) -> vm.checkInCodigo(et.getText().toString()))
                .show();
    }

    private void confirmarCancelamento() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancelar inscrição?")
                .setMessage("A vaga fica livre para outra pessoa.")
                .setNegativeButton("Manter", null)
                .setPositiveButton("Cancelar inscrição", (d, w) -> vm.cancelarInscricao())
                .show();
    }

    private void etiqueta(String texto, int fundo, int cor) {
        b.tvEstado.setVisibility(View.VISIBLE);
        b.tvEstado.setText(texto);
        b.tvEstado.setBackgroundResource(fundo);
        b.tvEstado.setTextColor(ContextCompat.getColor(this, cor));
    }

    private void nota(String texto) {
        b.tvNotaBotao.setVisibility(View.VISIBLE);
        b.tvNotaBotao.setText(texto);
    }
}
