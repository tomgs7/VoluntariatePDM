package pt.ubi.voluntariate.util;

import android.app.Activity;
import android.content.Intent;

import pt.ubi.voluntariate.model.User;
import pt.ubi.voluntariate.ui.auth.StartActivity;
import pt.ubi.voluntariate.ui.institution.InstitutionActivity;
import pt.ubi.voluntariate.ui.volunteer.VolunteerActivity;

/** Decide para onde ir depois de entrar: lado do voluntário ou lado da instituição. */
public final class Navegacao {

    private Navegacao() {
    }

    public static void irParaInicio(Activity a, User u) {
        Class<?> destino = u.isInstituicao() ? InstitutionActivity.class : VolunteerActivity.class;
        Intent i = new Intent(a, destino);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    public static void irParaEntrada(Activity a) {
        Intent i = new Intent(a, StartActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }
}
