import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PredmetIdTest {

    @Test
    void testGetteryAValues() {
        assertEquals(3, PredmetId.values().length);

        PredmetId klic = PredmetId.KLIC;
        assertEquals("klic", klic.getPrikazovyNazev());
        assertEquals("Klíč", klic.getZobrazovanyNazev());
        assertEquals("Koupelna", klic.getKdeZiskat());
        assertEquals("pouzij klic dvere v pokoji 315 odemkne dvere na chodbu", klic.getPouziti());
        assertFalse(klic.isSpotrebujeSe());
        assertTrue(klic.isPotrebny());

        assertTrue(PredmetId.ENERGETAK.isSpotrebujeSe());
        assertFalse(PredmetId.KOLEJNI_KARTA.isSpotrebujeSe());
    }

    @ParameterizedTest
    @CsvSource({
            "klic, KLIC",
            "Klíč, KLIC",
            "  KLÍČ  , KLIC",
            "energetak, ENERGETAK",
            "Energeťák, ENERGETAK",
            "ENERGETAK, ENERGETAK",
            "kolejni karta, KOLEJNI_KARTA",
            "Kolejní karta, KOLEJNI_KARTA",
            "  kolejní   KARTA, " // očekává null kvůli vícenásobné mezeře uvnitř
    })
    void testZTextuPlatneHodnoty(String vstup, PredmetId ocekavany) {
        assertEquals(ocekavany, PredmetId.zTextu(vstup));
    }

    @Test
    void testZTextuNeplatneHodnoty() {
        assertNull(PredmetId.zTextu(""));
        assertNull(PredmetId.zTextu("   "));
        assertNull(PredmetId.zTextu("neexistujici predmet"));
        assertThrows(NullPointerException.class, () -> PredmetId.zTextu(null));
    }

    @Test
    void testOdstranDiakritiku() {
        assertEquals("Prilis zlutoucky kun upel dabelske ody",
                PredmetId.odstranDiakritiku("Příliš žluťoučký kůň úpěl ďábelské ódy"));
        assertEquals("ESCRZYAIETNUDOU",
                PredmetId.odstranDiakritiku("ĚŠČŘŽÝÁÍÉŤŇÚĎÓŮ"));
        assertEquals("", PredmetId.odstranDiakritiku(""));
    }

    @Test
    void testUlozANactiZeSouboru(@TempDir Path tempDir) throws IOException {
        Path soubor = tempDir.resolve("inventar.txt");
        List<PredmetId> puvodni = List.of(
                PredmetId.KLIC,
                PredmetId.ENERGETAK,
                PredmetId.KOLEJNI_KARTA
        );

        PredmetId.ulozDoSouboru(soubor, puvodni);

        assertTrue(Files.exists(soubor));
        List<PredmetId> nactene = PredmetId.nactiZeSouboru(soubor);
        assertEquals(puvodni, nactene);
    }

    @Test
    void testNactiZeSouboruIgnorujePrazdneRadkyANeznamaSlova(@TempDir Path tempDir) throws IOException {
        Path soubor = tempDir.resolve("spinavy_inventar.txt");
        List<String> radky = List.of(
                "Klíč",
                "",
                "   ",
                "neznamy_predmet",
                "energetak",
                "KOLEJNÍ KARTA"
        );
        Files.write(soubor, radky, StandardCharsets.UTF_8);

        List<PredmetId> vysledek = PredmetId.nactiZeSouboru(soubor);

        assertEquals(
                List.of(PredmetId.KLIC, PredmetId.ENERGETAK, PredmetId.KOLEJNI_KARTA),
                vysledek
        );
    }

    @Test
    void testNactiZeNeexistujicihoSouboruVyhodiVyjimku(@TempDir Path tempDir) {
        Path neexistujici = tempDir.resolve("neexistuje.txt");
        assertThrows(IOException.class, () -> PredmetId.nactiZeSouboru(neexistujici));
    }
}
