package pt.ubi.voluntariate.model;

import java.util.Arrays;
import java.util.List;

/** Causas/categorias usadas em todo o lado (registo, filtros, publicar). */
public final class Categorias {

    public static final List<String> TODAS = Arrays.asList(
            "Alimentar", "Animais", "Idosos", "Ambiente", "Educação", "Remoto");

    private Categorias() {
    }
}
