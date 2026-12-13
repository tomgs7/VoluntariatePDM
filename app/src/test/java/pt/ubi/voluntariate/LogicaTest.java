package pt.ubi.voluntariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.firebase.Timestamp;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import pt.ubi.voluntariate.data.NeedRepository;
import pt.ubi.voluntariate.model.Need;
import pt.ubi.voluntariate.ui.institution.InstitutionViewModel;
import pt.ubi.voluntariate.ui.volunteer.HomeViewModel;
import pt.ubi.voluntariate.util.Formatos;

/** Testes da lógica que não depende do Firebase nem do Android (correm sem emulador). */
public class LogicaTest {

    private static final long HORA = 3_600_000L;

    /** Necessidade aberta que começa daqui a {@code horasAteInicio} e dura {@code duracao} horas. */
    private static Need need(String categoria, int vagas, int inscritos, double horasAteInicio, double duracao) {
        Need n = new Need();
        n.id = categoria + vagas + inscritos + horasAteInicio;
        n.categoria = categoria;
        n.vagas = vagas;
        n.inscritos = inscritos;
        long inicio = System.currentTimeMillis() + (long) (horasAteInicio * HORA);
        n.inicio = new Timestamp(new Date(inicio));
        n.fim = new Timestamp(new Date(inicio + (long) (duracao * HORA)));
        return n;
    }

    private static Timestamp as(int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 12, hora, minuto, 0);
        return new Timestamp(c.getTime());
    }

    // ---------- Need ----------

    @Test
    public void vagasEEsgotada() {
        assertEquals(2, need("Animais", 3, 1, 5, 2).vagasLivres());
        assertTrue(need("Animais", 3, 3, 5, 2).isEsgotada());
        assertEquals(0, need("Animais", 3, 5, 5, 2).vagasLivres());
    }

    @Test
    public void duracaoEmHoras() {
        Need n = new Need();
        n.inicio = as(10, 30);
        n.fim = as(13, 0);
        assertEquals(2.5, n.duracaoHoras(), 1e-9);
        assertEquals(0, new Need().duracaoHoras(), 0);
    }

    @Test
    public void comecouETerminou() {
        Need futura = need("Animais", 3, 0, 2, 2);
        Need aDecorrer = need("Animais", 3, 0, -1, 2);
        Need passada = need("Animais", 3, 0, -5, 2);
        assertFalse(futura.jaComecou());
        assertTrue(aDecorrer.jaComecou());
        assertFalse(aDecorrer.jaTerminou());
        assertTrue(passada.jaTerminou());
    }

    @Test
    public void motivoParaNaoInscrever() {
        Need n = need("Animais", 2, 0, 5, 2);
        assertNull(n.motivoParaNaoInscrever("ana"));

        n.inscritosUids = Collections.singletonList("ana");
        assertEquals("Já estás inscrito.", n.motivoParaNaoInscrever("ana"));
        assertNull(n.motivoParaNaoInscrever("rui"));

        assertEquals("Já não há vagas.", need("Animais", 2, 2, 5, 2).motivoParaNaoInscrever("rui"));
        assertEquals("Esta ação já começou.", need("Animais", 2, 0, -1, 2).motivoParaNaoInscrever("rui"));

        Need fechada = need("Animais", 2, 0, 5, 2);
        fechada.estado = Need.ESTADO_FECHADA;
        assertEquals("As inscrições estão fechadas.", fechada.motivoParaNaoInscrever("rui"));
        fechada.estado = Need.ESTADO_CANCELADA;
        assertEquals("As inscrições estão fechadas.", fechada.motivoParaNaoInscrever("rui"));
    }

    // ---------- Filtro do Início ----------

    @Test
    public void filtroDoInicio() {
        Need animais = need("Animais", 3, 0, 5, 2);
        Need idosos = need("Idosos", 3, 0, 5, 2);
        Need cancelada = need("Animais", 3, 0, 5, 2);
        cancelada.estado = Need.ESTADO_CANCELADA;
        List<Need> todas = Arrays.asList(animais, idosos, cancelada);

        assertEquals(Arrays.asList(animais, idosos), HomeViewModel.filtrar(todas, HomeViewModel.FILTRO_TUDO, null));
        assertEquals(Collections.singletonList(animais),
                HomeViewModel.filtrar(todas, HomeViewModel.FILTRO_PARA_TI, Collections.singletonList("Animais")));
        // Sem causas escolhidas, "Para ti" mostra tudo
        assertEquals(2, HomeViewModel.filtrar(todas, HomeViewModel.FILTRO_PARA_TI, null).size());
        assertEquals(Collections.singletonList(idosos), HomeViewModel.filtrar(todas, "Idosos", null));
        assertTrue(HomeViewModel.filtrar(todas, "Ambiente", null).isEmpty());
    }

    // ---------- Estatísticas do painel ----------

    @Test
    public void estatisticasDoPainel() {
        Need futuraCheia = need("Animais", 2, 2, 5, 2);
        Need futuraAberta = need("Animais", 3, 1, 5, 2);
        Need passadaCheia = need("Animais", 2, 2, -5, 2);
        Need passadaMeia = need("Animais", 4, 1, -5, 2);
        Need cancelada = need("Animais", 3, 3, 5, 2);
        cancelada.estado = Need.ESTADO_CANCELADA;
        List<Need> l = Arrays.asList(futuraCheia, futuraAberta, passadaCheia, passadaMeia, cancelada);

        assertEquals(3, InstitutionViewModel.aCaminho(l));       // 2 + 1 nas futuras
        assertEquals(1, InstitutionViewModel.abertas(l));        // só a futura com vagas
        assertEquals(6, InstitutionViewModel.totalInscricoes(l)); // 2 + 1 + 2 + 1
        assertEquals(50, InstitutionViewModel.taxaCheias(l));     // das 2 terminadas, 1 encheu
        assertEquals(0, InstitutionViewModel.taxaCheias(Collections.emptyList()));
    }

    // ---------- Formatos ----------

    @Test
    public void formatos() {
        assertEquals("18h", Formatos.hora(as(18, 0)));
        assertEquals("10h30", Formatos.hora(as(10, 30)));
        assertEquals("10h30 – 13h", Formatos.intervalo(as(10, 30), as(13, 0)));
        assertEquals("3 h", Formatos.horas(3));
        assertEquals("2,5 h", Formatos.horas(2.5));
        assertEquals("Falta 1", Formatos.faltam(1));
        assertEquals("Faltam 3", Formatos.faltam(3));
        assertEquals("Completa", Formatos.faltam(0));
        assertEquals("1 pessoa", Formatos.pessoas(1));
        assertEquals("4 pessoas", Formatos.pessoas(4));
        assertEquals("RM", Formatos.iniciais("Rita Marques"));
        assertEquals("BA", Formatos.iniciais("  banco   do Alimentar "));
        assertEquals("?", Formatos.iniciais(" "));
        assertEquals("Hoje", Formatos.maiuscula("hoje"));
        assertEquals("", Formatos.maiuscula(""));
        assertEquals("abc", Formatos.texto("  abc "));
        assertEquals("", Formatos.texto(null));
        assertEquals("A decorrer", Formatos.faltaTempo(new Timestamp(new Date(System.currentTimeMillis() - HORA))));
        assertEquals("Faltam 3 h", Formatos.faltaTempo(new Timestamp(new Date(System.currentTimeMillis() + 3 * HORA + 60_000))));
        assertEquals("Falta 1 dia", Formatos.faltaTempo(new Timestamp(new Date(System.currentTimeMillis() + 25 * HORA))));
    }

    // ---------- Código de check-in ----------

    @Test
    public void codigoDeCheckin() {
        String c = NeedRepository.novoCodigo();
        assertTrue(c.matches("[A-HJ-NP-Z2-9]{6}"));

        String qr = NeedRepository.conteudoQr("n1", "K7Q9PX");
        assertEquals("K7Q9PX", NeedRepository.codigoDoQr("n1", qr));
        assertNull(NeedRepository.codigoDoQr("n2", qr));        // QR de outra ação
        assertNull(NeedRepository.codigoDoQr("n1", "https://x"));
        assertNull(NeedRepository.codigoDoQr("n1", null));
    }

    /** O QR que a instituição mostra, lido por um leitor, devolve o código certo. */
    @Test
    public void qrGeradoELidoDevolveOCodigo() throws Exception {
        String codigo = NeedRepository.novoCodigo();
        String conteudo = NeedRepository.conteudoQr("abc123", codigo);

        // Mesmo gerador que o BarcodeEncoder da app usa por dentro; depois lê-se a imagem
        BitMatrix m = new QRCodeWriter().encode(conteudo, BarcodeFormat.QR_CODE, 300, 300);
        int[] pixels = new int[m.getWidth() * m.getHeight()];
        for (int y = 0; y < m.getHeight(); y++) {
            for (int x = 0; x < m.getWidth(); x++) {
                pixels[y * m.getWidth() + x] = m.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        String lido = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                new RGBLuminanceSource(m.getWidth(), m.getHeight(), pixels)))).getText();

        assertEquals(conteudo, lido);
        assertEquals(codigo, NeedRepository.codigoDoQr("abc123", lido));
    }

    // ---------- Mapa ----------

    @Test
    public void destinoDoMapa() {
        Need n = new Need();
        assertEquals("", n.destinoMapa());
        n.local = "Canil Municipal da Covilhã";
        assertEquals("Canil Municipal da Covilhã, Portugal", n.destinoMapa());
        n.latitude = 40.2833;
        n.longitude = -7.5;
        assertEquals("40.283300,-7.500000", n.destinoMapa()); // ponto decimal, mesmo em pt-PT

        Need remoto = new Need();
        remoto.local = "Online";
        remoto.categoria = "Remoto";
        assertEquals("", remoto.destinoMapa());
    }
}
