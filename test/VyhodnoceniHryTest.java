import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VyhodnoceniHryTest {

    private static Hra novaHra() {
        try {
            return new Hra(List.of(PostavaId.values()), LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt")),
                    PredmetId.nactiUmisteniZeSouboru(Path.of("src/predmety.txt")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Hra hraNaChodbe() {
        Hra hra = novaHra();
        hra.zpracujPrikaz("vezmi batoh");
        hra.zpracujPrikaz("vezmi energetak");
        hra.zpracujPrikaz("vezmi lahev");
        hra.zpracujPrikaz("jdi koupelna");
        hra.zpracujPrikaz("vezmi klic");
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("pouzi klic dvere");
        hra.zpracujPrikaz("jdi chodba");
        return hra;
    }

    // z chodby přes Adama a turniket až ven
    private static void dohraj(Hra hra) {
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("dej energetak adam");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi vratnice");
        hra.zpracujPrikaz("pouzi kolejni karta terminal");
        assertTrue(hra.zpracujPrikaz("jdi ven").contains("VÝHRA!"));
    }

    @Test
    void bezOdznakuVyhodnoceniNapiseZeNicNeziskal() {
        Hra hra = hraNaChodbe();
        dohraj(hra);
        assertEquals(List.of(), hra.getZiskaneOdznaky());
        assertTrue(hra.vyhodnoceni().contains("Získané odznaky: 0/3"));
    }

    @Test
    void zalitaKytkaDaOdznakEkolog() {
        Hra hra = hraNaChodbe();
        assertEquals("Zalil jsi kytku. Láhev je teď prázdná.", hra.zpracujPrikaz("pouzi lahev kytka"));
        dohraj(hra);
        assertEquals(List.of(OdznakId.EKOLOG), hra.getZiskaneOdznaky());
        assertTrue(hra.vyhodnoceni().contains("Ekolog"));
    }

    @Test
    void snedenaPizzaDaOdznakOtesanek() {
        Hra hra = hraNaChodbe();
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("vezmi pizzu");
        assertEquals("Snědl jsi poslední kousek pizzy.", hra.zpracujPrikaz("snez pizza"));
        hra.zpracujPrikaz("jdi chodba");
        dohraj(hra);
        assertEquals(List.of(OdznakId.OTESANEK), hra.getZiskaneOdznaky());
        assertTrue(hra.vyhodnoceni().contains("Otesánek"));
    }

    @Test
    void absintVynesenyVenDaOdznakZelenaVila() {
        Hra hra = hraNaChodbe();
        assertEquals("Sebral jsi absint.", hra.zpracujPrikaz("vezmi absint"));
        dohraj(hra);
        assertEquals(List.of(OdznakId.ZELENA_VILA), hra.getZiskaneOdznaky());
        assertTrue(hra.vyhodnoceni().contains("Zelená víla"));
    }

    @Test
    void absintKteryZustalNaKolejiOdznakNeda() {
        Hra hra = hraNaChodbe();
        hra.zpracujPrikaz("vezmi absint");
        hra.zpracujPrikaz("poloz absint");   // vzal ho, ale nechal na chodbě
        dohraj(hra);
        assertFalse(hra.getZiskaneOdznaky().contains(OdznakId.ZELENA_VILA));
    }

    @Test
    void absintVBatohuSeNepocitaDokudHracNeniVenku() {
        Hra hra = hraNaChodbe();
        hra.zpracujPrikaz("vezmi absint");
        assertFalse(hra.getZiskaneOdznaky().contains(OdznakId.ZELENA_VILA));
    }

    @Test
    void vsechnyTriOdznakyNajednou() {
        Hra hra = hraNaChodbe();
        hra.zpracujPrikaz("pouzi lahev kytka");
        hra.zpracujPrikaz("vezmi absint");
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("vezmi pizzu");
        hra.zpracujPrikaz("snez pizzu");
        hra.zpracujPrikaz("jdi chodba");
        dohraj(hra);
        assertEquals(List.of(OdznakId.EKOLOG, OdznakId.ZELENA_VILA, OdznakId.OTESANEK), hra.getZiskaneOdznaky());
        assertTrue(hra.vyhodnoceni().contains("Získané odznaky: 3/3"));
    }

    @Test
    void snedenaPizzaZustanePoNacteniHry(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbe();
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("vezmi pizzu");
        hra.zpracujPrikaz("snez pizzu");
        Path soubor = slozka.resolve("hra.txt");
        hra.ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertEquals(List.of(OdznakId.OTESANEK), nactena.getZiskaneOdznaky());
    }
}