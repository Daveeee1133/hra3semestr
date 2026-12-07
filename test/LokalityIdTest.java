import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LokalitaIdTest {

    @Test
    void zTextuNajdeLokalituSDiakritikou() {
        assertEquals(LokalitaId.VRATNICE, LokalitaId.zTextu("Vrátnice"));
    }

    @Test
    void zTextuIgnorujeVelikostPismenAMezery() {
        assertEquals(LokalitaId.CHODBA, LokalitaId.zTextu("  CHODBA  "));
    }

    @Test
    void zTextuNajdeLokalituPodleZobrazovanehoNazvu() {
        assertEquals(LokalitaId.MISTNOST_315, LokalitaId.zTextu("mistnost 315"));
    }

    @Test
    void zTextuVratiNullProNeznamyText() {
        assertNull(LokalitaId.zTextu("blabla"));
    }

    @Test
    void odstranDiakritikuOdstraniCarkyAHacky() {
        assertEquals("vratnice", LokalitaId.odstranDiakritiku("vrátnice"));
        assertEquals("zluty kun", LokalitaId.odstranDiakritiku("žlutý kůň"));
    }

    @Test
    void nactiZeSouboruNacte5Lokalit() throws IOException {
        List<LokalitaId> lokality = LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt"));

        assertEquals(5, lokality.size());
        assertEquals(LokalitaId.MISTNOST_315, lokality.get(0));
        assertFalse(lokality.contains(LokalitaId.MISTNOST_314));   // v souboru není
    }

    @Test
    void nactiZeSouboruVyhodiChybuKdyzSouborNeexistuje() {
        assertThrows(IOException.class,
                () -> LokalitaId.nactiZeSouboru(Path.of("neexistuje.txt")));
    }

    @Test
    void ulozeneLokalityJdeZnovuNacist(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("test.txt");
        List<LokalitaId> puvodni = List.of(LokalitaId.KOUPELNA, LokalitaId.VRATNICE);

        LokalitaId.ulozDoSouboru(soubor, puvodni);
        List<LokalitaId> nactene = LokalitaId.nactiZeSouboru(soubor);

        assertEquals(puvodni, nactene);
    }

    @Test
    void kazdaLokalitaMaPopis() {
        for (LokalitaId lokalita : LokalitaId.values()) {
            assertFalse(lokalita.getPopis().isBlank());
        }
    }

    @Test
    void zPokojeSeDaJitDoKoupelnyANaChodbu() {
        assertEquals(List.of(LokalitaId.KOUPELNA, LokalitaId.CHODBA), LokalitaId.MISTNOST_315.getSousedi());
    }

    @Test
    void sousedstviPlatiObemaSmery() {
        for (LokalitaId lokalita : LokalitaId.values()) {
            for (LokalitaId soused : lokalita.getSousedi()) {
                if (soused != LokalitaId.MIMOBUDOVU) {   // z cíle se už nikam nechodí
                    assertTrue(soused.jeSousedem(lokalita));
                }
            }
        }
    }

    @Test
    void zKoupelnyNejdeRovnouNaVratnici() {
        assertFalse(LokalitaId.KOUPELNA.jeSousedem(LokalitaId.VRATNICE));
    }
}