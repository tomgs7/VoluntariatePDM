package pt.ubi.voluntariate.ui.institution;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivitySignupsBinding;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.model.Signup;
import pt.ubi.voluntariate.ui.common.SignupAdapter;
import pt.ubi.voluntariate.util.Formatos;
import pt.ubi.voluntariate.util.Janela;

/**
 * Ecrãs "Inscritos" e "Confirmar presenças" do protótipo, juntos:
 * antes da ação vê-se quem vem (ao vivo); depois de começar aparecem os botões Veio/Faltou.
 */
public class SignupsActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "needId";

    private ActivitySignupsBinding b;
    private SignupsViewModel vm;
    private SignupAdapter adapter;

    public static Intent intent(Context c, String needId) {
        return new Intent(c, SignupsActivity.class).putExtra(EXTRA_ID, needId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivitySignupsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        vm = new ViewModelProvider(this).get(SignupsViewModel.class);
        vm.iniciar(getIntent().getStringExtra(EXTRA_ID));

        // A marcação não se desfaz, por isso pede confirmação
        adapter = new SignupAdapter((s, veio) -> new MaterialAlertDialogBuilder(this)
                .setTitle(veio ? "Confirmar a presença de " + s.nome + "?" : "Marcar falta a " + s.nome + "?")
                .setMessage("Depois de marcada, a presença já não pode ser alterada.")
                .setNegativeButton("Voltar", null)
                .setPositiveButton(veio ? "Veio" : "Faltou", (d, w) -> vm.confirmar(s, veio))
                .show());
        b.rvInscritos.setLayoutManager(new LinearLayoutManager(this));
        b.rvInscritos.setAdapter(adapter);

        b.btnVoltar.setOnClickListener(v -> finish());
        b.btnFecharInscricoes.setOnClickListener(v -> vm.alternarInscricoes());
        b.btnCancelarNecessidade.setOnClickListener(v -> pedirMotivoECancelar());

        vm.getNeed().observe(this, this::mostrarNeed);
        vm.getSignups().observe(this, this::mostrarSignups);
        vm.getMensagem().observe(this, ev -> {
            String m = ev.getSeNaoTratado();
            if (m != null) Snackbar.make(b.getRoot(), m, Snackbar.LENGTH_LONG).show();
        });
    }

    private void mostrarNeed(Need n) {
        b.tvTitulo.setText(n.titulo);
        b.tvData.setText(Formatos.diaCurto(n.inicio) + " · " + Formatos.intervalo(n.inicio, n.fim));
        b.tvContagem.setText(n.inscritos + " de " + n.vagas + " inscritos"
                + (n.jaTerminou() || n.isCancelada() ? "" : " · ao vivo"));

        String estado;
        int fundo = R.drawable.bg_badge;
        int cor = R.color.laranja;
        if (n.isCancelada()) {
            estado = "Cancelada";
            fundo = R.drawable.bg_badge_escuro;
            cor = R.color.branco;
        } else if (n.jaTerminou()) {
            estado = "Terminada";
            fundo = R.drawable.bg_badge_neutro;
            cor = R.color.tinta;
        } else if (n.isEsgotada()) {
            estado = "Completa";
        } else if (Need.ESTADO_FECHADA.equals(n.estado)) {
            estado = "Fechada";
            fundo = R.drawable.bg_badge_neutro;
            cor = R.color.tinta;
        } else {
            estado = "Aberta";
        }
        b.tvEstado.setText(estado);
        b.tvEstado.setBackgroundResource(fundo);
        b.tvEstado.setTextColor(ContextCompat.getColor(this, cor));

        boolean podeConfirmar = n.jaComecou() && !n.isCancelada();
        adapter.setPodeConfirmar(podeConfirmar);
        b.tvAjuda.setText(podeConfirmar
                ? "Marca quem veio. Só as horas confirmadas contam para o perfil do voluntário ("
                + Formatos.horas(n.duracaoHoras()) + " cada)."
                : "Vês aqui, em tempo real, quem se inscreve.");

        // Fechar/cancelar só faz sentido antes de a ação começar
        boolean editavel = !n.isCancelada() && !n.jaComecou();
        b.acoes.setVisibility(editavel ? View.VISIBLE : View.GONE);
        b.btnFecharInscricoes.setText(Need.ESTADO_ABERTA.equals(n.estado)
                ? "Fechar inscrições" : "Reabrir inscrições");
    }

    private void mostrarSignups(List<Signup> lista) {
        adapter.submitList(lista);
        b.tvVazio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void pedirMotivoECancelar() {
        EditText et = new EditText(this);
        et.setHint("Ex.: A entrega foi adiada para a semana que vem.");
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancelar esta necessidade?")
                .setMessage("Os inscritos recebem um aviso com a tua mensagem.")
                .setView(box)
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Cancelar necessidade",
                        (d, w) -> vm.cancelar(et.getText().toString().trim()))
                .show();
    }
}
