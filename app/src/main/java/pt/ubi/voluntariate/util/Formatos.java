package pt.ubi.voluntariate.util;

import android.text.format.DateUtils;

import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Formatação de datas, horas e textos no estilo do protótipo ("10h30 – 13h", "Faltam 2"). */
public final class Formatos {

    public static final Locale PT = Locale.forLanguageTag("pt-PT");

    private Formatos() {
    }

    /** 18:00 -> "18h", 10:30 -> "10h30" */
    public static String hora(Timestamp ts) {
        if (ts == null) return "";
        Calendar c = Calendar.getInstance();
        c.setTime(ts.toDate());
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        return m == 0 ? h + "h" : String.format(PT, "%dh%02d", h, m);
    }

    /** "10h30 – 13h" */
    public static String intervalo(Timestamp inicio, Timestamp fim) {
        return hora(inicio) + " – " + hora(fim);
    }

    /** "sáb" */
    public static String diaSemana(Timestamp ts) {
        if (ts == null) return "";
        if (isHoje(ts.toDate())) return "hoje";
        String s = new SimpleDateFormat("EEE", PT).format(ts.toDate());
        return s.replace(".", "");
    }

    /** "21" */
    public static String diaNumero(Timestamp ts) {
        if (ts == null) return "";
        return new SimpleDateFormat("d", PT).format(ts.toDate());
    }

    /** "hoje", "amanhã" ou "sáb, 21" */
    public static String diaCurto(Timestamp ts) {
        if (ts == null) return "";
        Date d = ts.toDate();
        if (isHoje(d)) return "hoje";
        if (isAmanha(d)) return "amanhã";
        return diaSemana(ts) + ", " + diaNumero(ts);
    }

    /** "Sábado, 21 de novembro" */
    public static String dataLonga(Timestamp ts) {
        if (ts == null) return "";
        return maiuscula(new SimpleDateFormat("EEEE, d 'de' MMMM", PT).format(ts.toDate()));
    }

    /** "hoje" -> "Hoje" */
    public static String maiuscula(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(PT) + s.substring(1);
    }

    /** Texto de um campo, sem espaços nas pontas ("" se estiver vazio). */
    public static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    /** "Falta 1", "Faltam 3", "Completa" */
    public static String faltam(int n) {
        if (n <= 0) return "Completa";
        return n == 1 ? "Falta 1" : "Faltam " + n;
    }

    /** "1 pessoa", "3 pessoas" */
    public static String pessoas(int n) {
        return n == 1 ? "1 pessoa" : n + " pessoas";
    }

    /** 3.0 -> "3 h", 2.5 -> "2,5 h" */
    public static String horas(double h) {
        if (h == Math.floor(h)) return ((long) h) + " h";
        return String.format(PT, "%.1f h", h);
    }

    /** "há 5 min", "há 2 horas", "ontem"... */
    public static String relativo(Timestamp ts) {
        if (ts == null) return "";
        return DateUtils.getRelativeTimeSpanString(ts.toDate().getTime(),
                System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
    }

    /** "Faltam 2 h", "Falta 1 dia" — tempo até ao início de uma ação. */
    public static String faltaTempo(Timestamp ts) {
        if (ts == null) return "";
        long diff = ts.toDate().getTime() - System.currentTimeMillis();
        if (diff <= 0) return "A decorrer";
        long horas = diff / 3_600_000L;
        if (horas < 1) return "Falta menos de 1 h";
        if (horas < 24) return horas == 1 ? "Falta 1 h" : "Faltam " + horas + " h";
        long dias = horas / 24;
        return dias == 1 ? "Falta 1 dia" : "Faltam " + dias + " dias";
    }

    /** "Rita Marques" -> "RM", "Banco Alimentar" -> "BA" (avatares do protótipo). */
    public static String iniciais(String nome) {
        if (nome == null || nome.trim().isEmpty()) return "?";
        String[] p = nome.trim().split("\\s+");
        String r = p[0].substring(0, 1);
        if (p.length > 1) r += p[p.length - 1].substring(0, 1);
        return r.toUpperCase(PT);
    }

    private static boolean isHoje(Date d) {
        return mesmoDia(d, Calendar.getInstance());
    }

    private static boolean isAmanha(Date d) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, 1);
        return mesmoDia(d, c);
    }

    private static boolean mesmoDia(Date d, Calendar ref) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.YEAR) == ref.get(Calendar.YEAR)
                && c.get(Calendar.DAY_OF_YEAR) == ref.get(Calendar.DAY_OF_YEAR);
    }
}
