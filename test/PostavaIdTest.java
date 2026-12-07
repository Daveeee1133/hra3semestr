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

class PostavaIdTest {

    @Test
    void testGetteryAValues() {
        assertEquals(2, PostavaId.values().length);

        PostavaId adam = PostavaId.ADAM;
        assertEquals("adam", adam.getPrikazovyNazev());
        assertEquals("Adam", adam.getZobrazovanyNazev());
        assertEquals(LokalitaId.MISTNOST_314, adam.getLokalita());
        assertEquals("Kartu mám, ale bez energeťáku nevstanu. Přines mi ho.", adam.getZakladniReplika());
        assertEquals("Díky, hodně štěstí u zkoušky!", adam.getDruhaReplika());
        assertEquals(PredmetId.ENERGETAK, adam.getPozadovanyPredmet());
        assertEquals(PredmetId.KOLEJNI_KARTA, adam.getOdmena());

        PostavaId vratna = PostavaId.VRATNA;
        assertEquals("vratnicka", vratna.getPrikazovyNazev());
        assertEquals("Vrátná", vratna.getZobrazovanyNazev());
        assertEquals(LokalitaId.VRATNICE, vratna.getLokalita());
        assertEquals("Bez kolejní karty tě ven nepustím.", vratna.getZakladniReplika());
        assertEquals("Tak šup, ať to stihneš.", vratna.getDruhaReplika());
        assertNull(vratna.getPozadovanyPredmet());
        assertNull(vratna.getOdmena());
    }

    @ParameterizedTest
    @CsvSource({
            "adam, ADAM",
            "Adam, ADAM",
            "  ADAM  , ADAM",
            "vratnicka, VRATNA",
            "Vrátná, VRATNA",
            "vratna, VRATNA",
            "  VRÁTNÁ  , VRATNA"
    })
    void testZTextuPlatneHodnoty(String vstup, PostavaId ocekavana) {
        assertEquals(ocekavana, PostavaId.zTextu(vstup));
    }

    @Test
    void testZTextuNeplatneANullHodnoty() {
        assertNull(PostavaId.zTextu(null));
        assertNull(PostavaId.zTextu(""));
        assertNull(PostavaId.zTextu("   "));
        assertNull(PostavaId.zTextu("vratna_neexistujici"));
        assertNull(PostavaId.zTextu("vrátnička")); // zobrazovanyNazev je "Vrátná", ne "Vrátnička"
    }

    @Test
    void testUlozANactiZeSouboru(@TempDir Path tempDir) throws IOException {
        Path soubor = tempDir.resolve("postavy.txt");
        List<PostavaId> puvodni = List.of(PostavaId.ADAM, PostavaId.VRATNA);

        PostavaId.ulozDoSouboru(soubor, puvodni);

        assertTrue(Files.exists(soubor));
        List<PostavaId> nactene = PostavaId.nactiZeSouboru(soubor);
        assertEquals(puvodni, nactene);
    }

    @Test
    void testNactiZeSouboruIgnorujePrazdneRadkyANeznamePostavy(@TempDir Path tempDir) throws IOException {
        Path soubor = tempDir.resolve("spinave_postavy.txt");
        List<String> radky = List.of(
                "Adam",
                "",
                "   ",
                "neznama_postava",
                "vratnicka",
                "VRÁTNÁ"
        );
        Files.write(soubor, radky, StandardCharsets.UTF_8);

        List<PostavaId> vysledek = PostavaId.nactiZeSouboru(soubor);

        assertEquals(
                List.of(PostavaId.ADAM, PostavaId.VRATNA, PostavaId.VRATNA),
                vysledek
        );
    }

    @Test
    void testNactiZeNeexistujicihoSouboruVyhodiVyjimku(@TempDir Path tempDir) {
        Path neexistujici = tempDir.resolve("neexistuje.txt");
        assertThrows(IOException.class, () -> PostavaId.nactiZeSouboru(neexistujici));
    }
}
