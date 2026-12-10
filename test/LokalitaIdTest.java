import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LokalitaIdTest {

    @Test
    void zTextuNajdeLokalituSDiakritikou() {
        assertEquals(LokalitaId.VRATNICE, LokalitaId.zTextu("Vrátnice"));
    }

    @Test
    void zTextuVratiNullProNeznamouLokalitu() {
        assertNull(LokalitaId.zTextu("sklep"));
    }

    @Test
    void nactiZeSouboruPreskociPrazdneANeznameRadky(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("lokality.txt");
        Files.write(soubor, List.of("koupelna", "", "neexistujici mistnost", "Vrátnice"), StandardCharsets.UTF_8);
        assertEquals(List.of(LokalitaId.KOUPELNA, LokalitaId.VRATNICE), LokalitaId.nactiZeSouboru(soubor));
    }

    @Test
    void nactiZeSouboruVyhodiChybuKdyzSouborNeexistuje(@TempDir Path slozka) {
        assertThrows(IOException.class, () -> LokalitaId.nactiZeSouboru(slozka.resolve("neni.txt")));
    }

    @Test
    void ulozeneLokalitySeZnovuNactou(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("lokality.txt");
        List<LokalitaId> lokality = List.of(LokalitaId.MISTNOST_315, LokalitaId.CHODBA);
        LokalitaId.ulozDoSouboru(soubor, lokality);   // zapsat → načíst → porovnat
        assertEquals(lokality, LokalitaId.nactiZeSouboru(soubor));
    }

    @Test
    void souborHryObsahujeVsechnyLokality() throws IOException {
        List<LokalitaId> lokality = LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt"));
        assertTrue(lokality.containsAll(List.of(LokalitaId.values())));
    }
}
