package pt.ubi.voluntariate.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivityRegisterBinding;
import pt.ubi.voluntariate.model.Categorias;
import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.util.Navegacao;
import pt.ubi.voluntariate.util.Janela;

/** Registo: escolher "Quero ajudar" ou "Represento uma instituição" e preencher os dados. */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding b;
    private AuthViewModel vm;
    private boolean instituicao = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        for (String c : Categorias.TODAS) {
            Chip chip = new Chip(this);
            chip.setText(c);
            chip.setCheckable(true);
            b.chipsCausas.addView(chip);
        }

        if (savedInstanceState != null) instituicao = savedInstanceState.getBoolean("inst");
        escolherTipo(instituicao);
        b.cardVoluntario.setOnClickListener(v -> escolherTipo(false));
        b.cardInstituicao.setOnClickListener(v -> escolherTipo(true));

        vm = new ViewModelProvider(this).get(AuthViewModel.class);
        vm.getSessao().observe(this, u -> Navegacao.irParaInicio(this, u));
        vm.getACarregar().observe(this, a -> {
            b.progress.setVisibility(a ? View.VISIBLE : View.GONE);
            b.btnCriarConta.setEnabled(!a);
        });
        vm.getErro().observe(this, ev -> {
            String msg = ev.getSeNaoTratado();
            if (msg != null) Snackbar.make(b.getRoot(), msg, Snackbar.LENGTH_LONG).show();
        });

        b.btnVoltar.setOnClickListener(v -> finish());
        b.btnCriarConta.setOnClickListener(v -> criarConta());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("inst", instituicao);
    }

    private void escolherTipo(boolean inst) {
        instituicao = inst;
        marcar(b.cardVoluntario, !inst);
        marcar(b.cardInstituicao, inst);
        b.grupoVoluntario.setVisibility(inst ? View.GONE : View.VISIBLE);
        b.grupoInstituicao.setVisibility(inst ? View.VISIBLE : View.GONE);
        b.tilNome.setHint(inst ? "Nome da instituição" : "O teu nome");
    }

    private void marcar(MaterialCardView card, boolean marcado) {
        card.setChecked(marcado);
        card.setCardBackgroundColor(ContextCompat.getColor(this,
                marcado ? R.color.laranja_claro : R.color.superficie));
    }

    private void criarConta() {
        String nome = LoginActivity.texto(b.etNome.getText());
        String email = LoginActivity.texto(b.etEmail.getText());
        String pass = LoginActivity.texto(b.etPassword.getText());

        b.tilNome.setError(null);
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
        b.tilMorada.setError(null);

        boolean ok = true;
        if (nome.length() < 2) {
            b.tilNome.setError("Escreve o nome");
            ok = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Escreve um email válido");
            ok = false;
        }
        if (pass.length() < 6) {
            b.tilPassword.setError("Pelo menos 6 caracteres");
            ok = false;
        }

        User u = new User();
        u.nome = nome;
        u.email = email;

        if (instituicao) {
            u.tipo = User.TIPO_INSTITUICAO;
            u.morada = LoginActivity.texto(b.etMorada.getText());
            u.descricao = LoginActivity.texto(b.etDescricao.getText());
            u.verificada = false;
            if (u.morada.isEmpty()) {
                b.tilMorada.setError("Escreve a morada");
                ok = false;
            }
        } else {
            u.tipo = User.TIPO_VOLUNTARIO;
            u.causas = causasEscolhidas();
            if (u.causas.isEmpty()) {
                Snackbar.make(b.getRoot(), "Escolhe pelo menos uma causa.", Snackbar.LENGTH_SHORT).show();
                ok = false;
            }
        }

        if (ok) vm.registar(u, pass);
    }

    private List<String> causasEscolhidas() {
        List<String> r = new ArrayList<>();
        for (int i = 0; i < b.chipsCausas.getChildCount(); i++) {
            Chip c = (Chip) b.chipsCausas.getChildAt(i);
            if (c.isChecked()) r.add(c.getText().toString());
        }
        return r;
    }
}
