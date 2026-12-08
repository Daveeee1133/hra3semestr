import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UlozeniHryTest {

    private static Hra novaHra() {
        return new Hra(List.of(PostavaId.values()));
    }

    // příklad ze zadání: hráč vezme klíč, odemkne dveře a uloží hru na chodbě
    private static Hra hraNaChodbeSKlicem() {
        Hra hra = novaHra();
        hra.zpracujPrikaz("jdi koupelna");
        hra.zpracujPrikaz("vezmi klic");
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("pouzi klic dvere");
        hra.zpracujPrikaz("jdi chodba");
        return hra;
    }

    @Test
    void ulozenaHraSeNactePodleZadani(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("hra1.txt");
        hraNaChodbeSKlicem().ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);

        assertTrue(nactena.popisLokality().startsWith("CHODBA"));
        assertEquals("klíč", nactena.zpracujPrikaz("inventar"));
        assertTrue(nactena.zpracujPrikaz("jdi koupelna").contains("Odsud se tam nedostaneš"));   // z chodby do koupelny nejde
        nactena.zpracujPrikaz("jdi pokoj");                       // dveře jsou odemčené, takže to projde
        assertFalse(nactena.zpracujPrikaz("jdi koupelna").contains("Předměty"));   // klíč už v koupelně neleží
    }

    @Test
    void ulozeniSeZachovaAdamuvStavAPolozenePredmety(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbeSKlicem();
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("vezmi energetak");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("dej energetak adam");
        hra.zpracujPrikaz("poloz klic");
        Path soubor = slozka.resolve("hra2.txt");
        hra.ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);

        assertEquals("kolejní karta", nactena.zpracujPrikaz("inventar"));
        assertTrue(nactena.popisLokality().contains("Předměty: klíč"));   // položený klíč leží v pokoji 314
        assertEquals("Adam: „Díky, hodně štěstí u zkoušky!“", nactena.zpracujPrikaz("hovor adam"));
    }

    @Test
    void nahrajNeexistujiciHruVypiseHlaskuANicNezmeni() {
        Hra hra = novaHra();

        assertEquals("Uložená hra neexistuje.", hra.zpracujPrikaz("nahraj tahlehraneexistuje123"));
        assertTrue(hra.popisLokality().startsWith("POKOJ 315"));
    }

    @Test
    void poskozenySouborNezmeniRozehranouHru(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("spatna.txt");
        Files.write(soubor, List.of("lokalita=NEEXISTUJE", "adamDostalEnergetak=false"), StandardCharsets.UTF_8);
        Hra hra = hraNaChodbeSKlicem();

        assertThrows(IllegalArgumentException.class, () -> hra.nactiZeSouboru(soubor));
        assertTrue(hra.popisLokality().startsWith("CHODBA"));
        assertEquals("klíč", hra.zpracujPrikaz("inventar"));
    }

    @Test
    void ulozBezNazvuVypiseNapovedu() {
        assertTrue(novaHra().zpracujPrikaz("uloz").startsWith("Použití: uloz"));
    }
}