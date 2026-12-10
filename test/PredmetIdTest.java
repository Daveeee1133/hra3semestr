import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PredmetIdTest {

    @Test
    void zTextuNajdePredmetSDiakritikou() {
        assertEquals(PredmetId.ENERGETAK, PredmetId.zTextu("Energeťák"));
    }

    @Test
    void nactiUmisteniZeSouboruNajdePredmetALokalitu(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("predmety.txt");
        Files.write(soubor, List.of("Klíč;koupelna", "Kousek pizzy;mistnost 314"), StandardCharsets.UTF_8);
        Map<PredmetId, LokalitaId> umisteni = PredmetId.nactiUmisteniZeSouboru(soubor);
        assertEquals(LokalitaId.KOUPELNA, umisteni.get(PredmetId.KLIC));
        assertEquals(LokalitaId.MISTNOST_314, umisteni.get(PredmetId.PIZZA));
    }

    @Test
    void nactiUmisteniZeSouboruPreskociSpatneRadky(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("predmety.txt");
        Files.write(soubor, List.of("", "Klíč", "Meč;chodba", "Absint;sklep", "Absint;chodba"),
                StandardCharsets.UTF_8);
        assertEquals(Map.of(PredmetId.ABSINT, LokalitaId.CHODBA), PredmetId.nactiUmisteniZeSouboru(soubor));   // projde jen poslední řádek
    }

    @Test
    void nactiUmisteniZeSouboruVyhodiChybuKdyzSouborNeexistuje(@TempDir Path slozka) {
        assertThrows(IOException.class, () -> PredmetId.nactiUmisteniZeSouboru(slozka.resolve("neni.txt")));
    }

    @Test
    void souborHryUmistiVsechnyPredmetyKromeKarty() throws IOException {
        Map<PredmetId, LokalitaId> umisteni = PredmetId.nactiUmisteniZeSouboru(Path.of("src/predmety.txt"));
        assertEquals(PredmetId.values().length - 1, umisteni.size());
        assertFalse(umisteni.containsKey(PredmetId.KOLEJNI_KARTA));   // kartu dává Adam
    }
}
