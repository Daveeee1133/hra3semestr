import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UlozeniHryTest {

    private static Hra novaHra() {
        try {
            return new Hra(List.of(PostavaId.values()), LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt")),
                    PredmetId.nactiUmisteniZeSouboru(Path.of("src/predmety.txt")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Hra hraNaChodbeSKlicem() {
        Hra hra = novaHra();
        hra.zpracujPrikaz("vezmi batoh");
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

        assertEquals("Uložená hra neexistuje.", hra.zpracujPrikaz("nahraj " + UUID.randomUUID()));
        assertTrue(hra.popisLokality().startsWith("POKOJ 315"));
    }

    @Test
    void poskozenySouborNezmeniRozehranouHru(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("spatna.txt");
        Files.write(soubor, List.of("lokalita=VRATNICE", "inventar=KOLEJNI_KARTA", "umisteni=KLIC",
                "odemcene=DVERE", "adamDostalEnergetak=false"), StandardCharsets.UTF_8);
        Hra hra = hraNaChodbeSKlicem();

        assertThrows(IllegalArgumentException.class, () -> hra.nactiZeSouboru(soubor));
        assertTrue(hra.popisLokality().startsWith("CHODBA"));
        assertEquals("klíč", hra.zpracujPrikaz("inventar"));
    }

    @Test
    void ulozBezNazvuVypiseNapovedu() {
        assertTrue(novaHra().zpracujPrikaz("uloz").startsWith("Použití: uloz"));
    }

    @Test
    void poNacteniZustaneKytkaZalitaALahevPrazdna(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbeSKlicem();
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("vezmi lahev");
        hra.zpracujPrikaz("jdi chodba");
        assertEquals("Zalil jsi kytku. Láhev je teď prázdná.", hra.zpracujPrikaz("pouzi lahev kytka"));
        Path soubor = slozka.resolve("zalita-kytka.txt");
        hra.ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertTrue(nactena.zpracujPrikaz("prozkoumej kytka").contains("Kytka je zalitá."));
        assertEquals("Láhev je prázdná.", nactena.zpracujPrikaz("vypij lahev"));
        assertEquals("Kytka už je zalitá.", nactena.zpracujPrikaz("pouzi lahev kytka"));
    }

    @Test
    void snezenaPizzaSePoNacteniNevrati(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbeSKlicem();
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("vezmi pizza");
        assertEquals("Snědl jsi poslední kousek pizzy.", hra.zpracujPrikaz("snez pizza"));
        Path soubor = slozka.resolve("bez-pizzy.txt");
        hra.ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertTrue(nactena.popisLokality().startsWith("POKOJ 314"));
        assertEquals("Nic takového tu není.", nactena.zpracujPrikaz("vezmi pizza"));
        assertEquals("klíč", nactena.zpracujPrikaz("inventar"));
    }

    @Test
    void nacteniStarsiHryPridaNovePredmety(@TempDir Path slozka) throws IOException {
        Path soubor = slozka.resolve("starsi-hra.txt");
        Files.writeString(soubor, """
                lokalita=MISTNOST_315
                inventar=KLIC
                umisteni=ENERGETAK:MISTNOST_315,ABSINT:CHODBA
                odemcene=DVERE
                adamDostalEnergetak=false
                """, StandardCharsets.UTF_8);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertEquals("klíč", nactena.zpracujPrikaz("inventar"));
        assertTrue(nactena.popisLokality().contains("láhev"));
        assertFalse(nactena.popisLokality().contains("batoh"));
        assertTrue(nactena.zpracujPrikaz("prozkoumej lahev").contains("plná vody"));
        assertTrue(nactena.zpracujPrikaz("jdi chodba").contains("kytka"));
        assertTrue(nactena.zpracujPrikaz("jdi 314").contains("kousek pizzy"));
    }

    @Test
    void polozenyBatohPoNacteniZachovaMistoIObsah(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbeSKlicem();
        hra.zpracujPrikaz("poloz batoh");
        hra.zpracujPrikaz("jdi vratnice");
        Path soubor = slozka.resolve("polozeny-batoh.txt");
        hra.ulozDoSouboru(soubor);

        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertTrue(nactena.popisLokality().startsWith("VRÁTNICE"));
        assertEquals("Batoh u sebe nemáš.", nactena.zpracujPrikaz("inventar"));
        assertTrue(nactena.zpracujPrikaz("jdi chodba").contains("batoh"));
        assertEquals("Sebral jsi batoh.", nactena.zpracujPrikaz("vezmi batoh"));
        assertEquals("klíč", nactena.zpracujPrikaz("batoh"));
    }

    @Test
    void otevrenyTurniketZustanePoNacteniOtevreny(@TempDir Path slozka) throws IOException {
        Hra hra = hraNaChodbeSKlicem();
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("vezmi energetak");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi 314");
        hra.zpracujPrikaz("dej energetak adam");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi vratnice");
        assertEquals("Přiložil jsi kartu k terminálu. Turniket se otevřel.",
                hra.zpracujPrikaz("pouzi kolejni karta terminal"));

        Path soubor = slozka.resolve("otevreny-turniket.txt");
        hra.ulozDoSouboru(soubor);
        Hra nactena = novaHra();
        nactena.nactiZeSouboru(soubor);
        assertTrue(nactena.zpracujPrikaz("jdi ven").contains("VÝHRA!"));
    }
}
