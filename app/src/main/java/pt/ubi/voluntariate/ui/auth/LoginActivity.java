package pt.ubi.voluntariate.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;

import pt.ubi.voluntariate.databinding.ActivityLoginBinding;
import pt.ubi.voluntariate.util.Navegacao;
import pt.ubi.voluntariate.util.Janela;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;
    private AuthViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        vm = new ViewModelProvider(this).get(AuthViewModel.class);
        vm.getSessao().observe(this, u -> Navegacao.irParaInicio(this, u));
        vm.getACarregar().observe(this, a -> {
            b.progress.setVisibility(a ? View.VISIBLE : View.GONE);
            b.btnEntrar.setEnabled(!a);
        });
        vm.getErro().observe(this, ev -> {
            String msg = ev.getSeNaoTratado();
            if (msg != null) Snackbar.make(b.getRoot(), msg, Snackbar.LENGTH_LONG).show();
        });

        b.btnVoltar.setOnClickListener(v -> finish());
        b.btnCriarConta.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });
        b.btnEntrar.setOnClickListener(v -> entrar());
    }

    private void entrar() {
        String email = texto(b.etEmail.getText());
        String pass = texto(b.etPassword.getText());

        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
        boolean ok = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Escreve um email válido");
            ok = false;
        }
        if (pass.isEmpty()) {
            b.tilPassword.setError("Escreve a palavra-passe");
            ok = false;
        }
        if (ok) vm.login(email, pass);
    }

    static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
