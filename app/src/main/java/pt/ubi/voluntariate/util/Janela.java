package pt.ubi.voluntariate.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * A partir do Android 15 (targetSdk 35+) a app é sempre desenhada de ponta a ponta,
 * por baixo da barra de estado e da barra de navegação. Isto acrescenta ao ecrã o
 * espaço dessas barras (e do teclado), para nada ficar escondido por trás delas.
 */
public final class Janela {

    private Janela() {
    }

    public static void ajustarAsBarras(View raiz) {
        final int esq = raiz.getPaddingLeft();
        final int topo = raiz.getPaddingTop();
        final int dir = raiz.getPaddingRight();
        final int baixo = raiz.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets teclado = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(esq + barras.left, topo + barras.top, dir + barras.right,
                    baixo + Math.max(barras.bottom, teclado.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
