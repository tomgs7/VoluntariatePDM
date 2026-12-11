package pt.ubi.voluntariate.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivityStartBinding;
import pt.ubi.voluntariate.util.Navegacao;
import pt.ubi.voluntariate.util.Janela;

/** Primeiro ecrã (Splash). Se já houver sessão, vai direto para o Início. */
public class StartActivity extends AppCompatActivity {

    private ActivityStartBinding b;
    private AuthViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityStartBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        // Logótipo: visto laranja + "Voluntaria-te"
        b.tvLogo.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_check, 0, 0, 0);
        b.tvLogo.getCompoundDrawablesRelative()[0].setTint(ContextCompat.getColor(this, R.color.laranja));

        // "Ajuda perto de ti, quando te dá jeito." com a segunda parte a laranja
        String hero = "Ajuda perto de ti, quando te dá jeito.";
        SpannableString s = new SpannableString(hero);
        int i = hero.indexOf("quando");
        s.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.laranja)),
                i, hero.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.tvHero.setText(s);

        vm = new ViewModelProvider(this).get(AuthViewModel.class);
        vm.getSessao().observe(this, u -> Navegacao.irParaInicio(this, u));
        vm.getACarregar().observe(this, a -> {
            b.progress.setVisibility(a ? View.VISIBLE : View.GONE);
            b.btnComecar.setEnabled(!a);
            b.btnJaTenhoConta.setEnabled(!a);
        });
        vm.getErro().observe(this, ev -> {
            String msg = ev.getSeNaoTratado();
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        });

        b.btnComecar.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        b.btnJaTenhoConta.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));

        if (savedInstanceState == null) vm.verificarSessao();
    }
}
