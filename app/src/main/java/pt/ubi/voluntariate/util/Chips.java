package pt.ubi.voluntariate.util;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** Chips de causas e filtros (registo, perfil, publicar, início). */
public final class Chips {

    private Chips() {
    }

    public static void criar(ChipGroup grupo, List<String> textos, List<String> marcados) {
        for (int i = 0; i < textos.size(); i++) {
            Chip c = new Chip(grupo.getContext());
            // Id fixo (e não generateViewId) para o Android repor a escolha ao rodar o ecrã
            c.setId(i + 1);
            c.setText(textos.get(i));
            c.setCheckable(true);
            c.setChecked(marcados != null && marcados.contains(textos.get(i)));
            grupo.addView(c);
        }
    }

    public static List<String> escolhidos(ChipGroup grupo) {
        List<String> r = new ArrayList<>();
        for (int i = 0; i < grupo.getChildCount(); i++) {
            Chip c = (Chip) grupo.getChildAt(i);
            if (c.isChecked()) r.add(c.getText().toString());
        }
        return r;
    }
}
