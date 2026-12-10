import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HraTest {

    private Hra hra;

    private static Hra novaHra(List<PostavaId> postavy) {
        try {
            return new Hra(postavy, LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt")),
                    PredmetId.nactiUmisteniZeSouboru(Path.of("src/predmety.txt")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @BeforeEach
    void setUp() {
        hra = novaHra(List.of(PostavaId.ADAM, PostavaId.VRATNA));
        hra.zpracujPrikaz("vezmi batoh");
    }

    @Test
    void testPocatecniStavAPopisLokality() {
        hra = novaHra(List.of(PostavaId.ADAM, PostavaId.VRATNA));
        assertFalse(hra.isUkoncena());

        String popis = hra.popisLokality();
        assertTrue(popis.contains("POKOJ 315"));
        assertTrue(popis.contains("Předměty: energeťák"));
        assertTrue(popis.contains("batoh"));
        assertTrue(popis.contains("Východy: koupelna, chodba"));
    }

    @Test
    void testNeznamyAPrazdnyPrikaz() {
        assertEquals("", hra.zpracujPrikaz(""));
        assertEquals("", hra.zpracujPrikaz("   "));
        assertEquals("Tomu nerozumím. Napiš pomoc.", hra.zpracujPrikaz("skoc z okna"));
        assertTrue(hra.zpracujPrikaz("pomoc").contains("jdi <lokalita>"));
    }

    @Test
    void testZamceneDvereAOdemknutiKlicem() {
        assertEquals("Dveře jsou zamčené.", hra.zpracujPrikaz("jdi chodba"));
        assertEquals("Dveře na chodbu jsou zamčené.", hra.zpracujPrikaz("prozkoumej dvere"));

        assertTrue(hra.zpracujPrikaz("jdi koupelna").contains("KOUPELNA"));
        assertEquals("Nic takového tu není.", hra.zpracujPrikaz("vezmi dvere"));
        assertEquals("Sebral jsi klíč.", hra.zpracujPrikaz("vezmi klic"));
        assertEquals("klíč", hra.zpracujPrikaz("inventar"));

        hra.zpracujPrikaz("jdi pokoj");
        assertEquals("Použití: pouzi <předmět> <cíl>", hra.zpracujPrikaz("pouzi klic"));
        assertEquals("To nejde.", hra.zpracujPrikaz("pouzi klic okno"));
        assertTrue(hra.zpracujPrikaz("pouzi klic dvere").startsWith("Odemkl jsi dveře"));
        assertEquals("Dveře už jsou odemčené.", hra.zpracujPrikaz("pouzi klic dvere"));
        assertEquals("Dveře na chodbu jsou odemčené.", hra.zpracujPrikaz("prozkoumej dvere"));

        assertTrue(hra.zpracujPrikaz("jdi chodba").contains("CHODBA"));
    }

    @Test
    void testManipulaceSPredmetyAInventar() {
        assertEquals("Nemáš u sebe nic.", hra.zpracujPrikaz("inventar"));
        assertEquals("To si nevezmeš.", hra.zpracujPrikaz("vezmi dvere"));
        assertEquals("Nic takového tu není.", hra.zpracujPrikaz("vezmi klic"));

        assertEquals("Sebral jsi energeťák.", hra.zpracujPrikaz("vezmi energetak"));
        assertEquals("energeťák", hra.zpracujPrikaz("inventar"));
        assertEquals("Plechovka energetického nápoje. Adam ji chce za kolejní kartu.",
                hra.zpracujPrikaz("prozkoumej energetak"));

        assertEquals("Položil jsi energeťák.", hra.zpracujPrikaz("poloz energetak"));
        assertEquals("Nemáš u sebe nic.", hra.zpracujPrikaz("inventar"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("poloz energetak"));
    }

    @Test
    void testNeplatnyPohyb() {
        assertEquals("Odsud se tam nedostaneš.", hra.zpracujPrikaz("jdi vratnice"));
        assertEquals("Odsud se tam nedostaneš.", hra.zpracujPrikaz("jdi nesmysl"));
    }

    @Test
    void testKompletniPruchodHrouDoVyhry() {
        assertEquals("Sebral jsi energeťák.", hra.zpracujPrikaz("vezmi energetak"));

        hra.zpracujPrikaz("jdi koupelna");
        assertEquals("Sebral jsi klíč.", hra.zpracujPrikaz("vezmi klic"));
        hra.zpracujPrikaz("jdi pokoj");
        assertTrue(hra.zpracujPrikaz("pouzi klic dvere").startsWith("Odemkl jsi dveře"));

        hra.zpracujPrikaz("jdi chodba");
        String pokoj314 = hra.zpracujPrikaz("jdi 314");
        assertTrue(pokoj314.contains("POKOJ 314"));
        assertTrue(pokoj314.contains("Postavy: Adam"));

        assertEquals("Adam: „" + PostavaId.ADAM.getZakladniReplika() + "“", hra.zpracujPrikaz("hovor adam"));
        assertEquals("Použití: daj <předmět> <postava>", hra.zpracujPrikaz("dej energetak"));

        String vysledekDarovani = hra.zpracujPrikaz("dej energetak adam");
        assertEquals("Adam si vzal energeťák. Dostal jsi kolejní kartu.", vysledekDarovani);
        assertEquals("klíč, kolejní karta", hra.zpracujPrikaz("inventar"));

        hra.zpracujPrikaz("jdi chodba");
        String vratnice = hra.zpracujPrikaz("jdi vratnice");
        assertTrue(vratnice.contains("VRÁTNICE"));
        assertTrue(vratnice.contains("Postavy: Vrátná"));
        assertTrue(hra.zpracujPrikaz("prozkoumej turniket").contains("pouzi kolejni karta terminal"));
        assertEquals("To si nevezmeš.", hra.zpracujPrikaz("vezmi turniket"));

        assertEquals("Turniket je zavřený. Použij kolejní kartu na terminálu.", hra.zpracujPrikaz("jdi ven"));
        assertEquals("Přiložil jsi kartu k terminálu. Turniket se otevřel.",
                hra.zpracujPrikaz("použi kolejní kartu terminál"));
        assertEquals("Turniket je otevřený.", hra.zpracujPrikaz("prozkoumej terminal"));
        assertEquals("Položil jsi batoh.", hra.zpracujPrikaz("poloz batoh"));
        assertEquals("Bez kolejní karty tě turniket nepustí.", hra.zpracujPrikaz("jdi ven"));
        assertEquals("Sebral jsi batoh.", hra.zpracujPrikaz("vezmi batoh"));
        String vyhra = hra.zpracujPrikaz("jdi ven");
        assertTrue(vyhra.contains("VÝHRA!"));
        assertTrue(hra.isUkoncena());

        assertEquals("", hra.zpracujPrikaz("inventar"));
    }

    @Test
    void testTurniketBezKolejniKarty() {
        hra.zpracujPrikaz("jdi koupelna");
        hra.zpracujPrikaz("vezmi klic");
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("pouzi klic dvere");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi vratnice");

        assertEquals("Vrátná: „" + PostavaId.VRATNA.getZakladniReplika() + "“", hra.zpracujPrikaz("hovor vratnicka"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("pouzi kolejni karta terminal"));
        assertEquals("Bez kolejní karty tě turniket nepustí.", hra.zpracujPrikaz("jdi ven"));
        assertFalse(hra.isUkoncena());
    }

    @Test
    void testPostavaNeniVeHre() {
        Hra hraBezAdama = novaHra(List.of(PostavaId.VRATNA));
        hraBezAdama.zpracujPrikaz("vezmi batoh");
        hraBezAdama.zpracujPrikaz("vezmi energetak");
        hraBezAdama.zpracujPrikaz("jdi koupelna");
        hraBezAdama.zpracujPrikaz("vezmi klic");
        hraBezAdama.zpracujPrikaz("jdi pokoj");
        hraBezAdama.zpracujPrikaz("pouzi klic dvere");
        hraBezAdama.zpracujPrikaz("jdi chodba");

        String pokoj314 = hraBezAdama.zpracujPrikaz("jdi 314");
        assertFalse(pokoj314.contains("Postavy: Adam"));
        assertEquals("Nikdo takový tu není.", hraBezAdama.zpracujPrikaz("hovor adam"));
    }

    @Test
    void testPredcasneUkonceniHry() {
        assertEquals("Konec hry.", hra.zpracujPrikaz("konec"));
        assertTrue(hra.isUkoncena());
        assertEquals("", hra.zpracujPrikaz("pomoc"));
    }
    @Test
    void testDruhyKonecAbsint() {
        assertTrue(jdiNaChodbu().contains("Předměty: absint"));

        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("vypij absint"));
        assertEquals("Sebral jsi absint.", hra.zpracujPrikaz("vezmi absint"));

        assertEquals("Tohle radši nepij, ještě se bude hodit.", hra.zpracujPrikaz("vypij klic"));
        assertFalse(hra.isUkoncena());

        String konec = hra.zpracujPrikaz("vypij absint");
        assertTrue(konec.contains("KONEC"));
        assertTrue(hra.isUkoncena());
    }

    @Test
    void pizzuJdeSnistAzPoSebrani() {
        jdiNaChodbu();
        assertTrue(hra.zpracujPrikaz("jdi 314").contains("kousek pizzy"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("snez pizza"));
        assertEquals("Sebral jsi kousek pizzy.", hra.zpracujPrikaz("vezmi kousek pizzy"));
        assertEquals("Snědl jsi poslední kousek pizzy.", hra.zpracujPrikaz("snez pizzu"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("snez pizza"));
        assertFalse(hra.isUkoncena());
    }

    @Test
    void vypitaLahevUzNemaVoduNaZaliti() {
        assertEquals("Sebral jsi láhev.", hra.zpracujPrikaz("vezmi flašku"));
        assertEquals("Napil ses vody. Láhev je teď prázdná.", hra.zpracujPrikaz("vypij lahev"));
        assertTrue(hra.zpracujPrikaz("inventar").contains("láhev"));

        jdiNaChodbu();
        assertEquals("To si nevezmeš.", hra.zpracujPrikaz("vezmi kytku"));
        assertEquals("Láhev je prázdná.", hra.zpracujPrikaz("pouzi lahev kytka"));
        assertTrue(hra.zpracujPrikaz("prozkoumej kytka").contains("suchou hlínu"));
        assertFalse(hra.isUkoncena());
    }

    @Test
    void bezBatohuNelzeSebratDalsiPredmet() {
        hra = novaHra(List.of(PostavaId.ADAM, PostavaId.VRATNA));
        assertEquals("Batoh u sebe nemáš.", hra.zpracujPrikaz("inventar"));
        assertEquals("Nejdřív si vezmi batoh.", hra.zpracujPrikaz("vezmi energetak"));
        assertTrue(hra.popisLokality().contains("energeťák"));
        assertEquals("Sebral jsi batoh.", hra.zpracujPrikaz("vezmi batoh"));
        assertEquals("Nemáš u sebe nic.", hra.zpracujPrikaz("batoh"));
        assertEquals("Sebral jsi energeťák.", hra.zpracujPrikaz("vezmi energetak"));
        assertEquals("energeťák", hra.zpracujPrikaz("batoh"));
    }

    @Test
    void polozenyBatohSiNechaObsah() {
        hra.zpracujPrikaz("vezmi lahev");
        assertEquals("Položil jsi batoh.", hra.zpracujPrikaz("poloz batoh"));
        assertTrue(hra.popisLokality().contains("batoh"));
        assertEquals("Batoh u sebe nemáš.", hra.zpracujPrikaz("batoh"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("vypij lahev"));
        assertEquals("Nic takového u sebe nemáš.", hra.zpracujPrikaz("poloz lahev"));
        assertTrue(hra.zpracujPrikaz("prozkoumej batoh").contains("Uvnitř je láhev."));
        assertEquals("Sebral jsi batoh.", hra.zpracujPrikaz("vezmi batoh"));
        assertEquals("láhev", hra.zpracujPrikaz("inventar"));
    }

    private String jdiNaChodbu() {
        hra.zpracujPrikaz("jdi koupelna");
        hra.zpracujPrikaz("vezmi klic");
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("pouzi klic dvere");
        String popis = hra.zpracujPrikaz("jdi chodba");
        assertTrue(popis.startsWith("CHODBA"));
        return popis;
    }

    @Test
    void lokalitaKteraNeniVSouboruNejdeNavstivit() {
        List<LokalitaId> bezKoupelny = List.of(LokalitaId.MISTNOST_315, LokalitaId.CHODBA);   // koupelna chybí
        Hra hraBezKoupelny = new Hra(List.of(PostavaId.ADAM), bezKoupelny, Map.of());
        assertEquals("Odsud se tam nedostaneš.", hraBezKoupelny.zpracujPrikaz("jdi koupelna"));
        assertTrue(hraBezKoupelny.popisLokality().contains("Východy: chodba"));
    }

    @Test
    void predmetLeziTamKdeJeVSouboru() {
        Map<PredmetId, LokalitaId> umisteni = new EnumMap<>(PredmetId.class);
        umisteni.put(PredmetId.BATOH, LokalitaId.MISTNOST_315);
        umisteni.put(PredmetId.KLIC, LokalitaId.MISTNOST_315);   // klíč rovnou v pokoji, ne v koupelně
        Hra upravenaHra = new Hra(List.of(PostavaId.ADAM), List.of(LokalitaId.values()), umisteni);
        assertTrue(upravenaHra.popisLokality().contains("Předměty: klíč, batoh"));
        upravenaHra.zpracujPrikaz("vezmi batoh");
        assertEquals("Sebral jsi klíč.", upravenaHra.zpracujPrikaz("vezmi klic"));
    }
}