package pt.ubi.voluntariate.ui.institution;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import pt.ubi.voluntariate.R;
import pt.ubi.voluntariate.databinding.ActivityInstitutionBinding;
import pt.ubi.voluntariate.util.Janela;

/** Lado da instituição: barra inferior Painel · Publicar · Perfil. */
public class InstitutionActivity extends AppCompatActivity {

    private ActivityInstitutionBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityInstitutionBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        Janela.ajustarAsBarras(b.getRoot());

        b.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_painel) mostrar(new DashboardFragment());
            else if (id == R.id.nav_publicar) mostrar(new PublishFragment());
            else if (id == R.id.nav_perfil_inst) mostrar(new InstitutionProfileFragment());
            return true;
        });

        if (savedInstanceState == null) b.bottomNav.setSelectedItemId(R.id.nav_painel);
    }

    /** Usado pelo PublishFragment depois de publicar. */
    public void irParaPainel() {
        b.bottomNav.setSelectedItemId(R.id.nav_painel);
    }

    private void mostrar(Fragment f) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, f)
                .commit();
    }
}
