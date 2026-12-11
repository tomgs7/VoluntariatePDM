package pt.ubi.voluntariate.ui.volunteer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivityVolunteerBinding;
import pt.ubi.voluntariate.util.Janela;

/** Lado do voluntário: barra inferior Início · Inscrições · Perfil. */
public class VolunteerActivity extends AppCompatActivity {

    private ActivityVolunteerBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityVolunteerBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        b.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_inicio) mostrar(new HomeFragment());
            else if (id == R.id.nav_inscricoes) mostrar(new MySignupsFragment());
            else if (id == R.id.nav_perfil) mostrar(new ProfileFragment());
            return true;
        });

        // Ao rodar o ecrã o FragmentManager já recria o fragment atual
        if (savedInstanceState == null) b.bottomNav.setSelectedItemId(R.id.nav_inicio);
    }

    private void mostrar(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, f)
                .commit();
    }
}
