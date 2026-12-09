import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HraTest {

    private Hra hra;

    @BeforeEach
    void setUp() {
        hra = new Hra(List.of(PostavaId.ADAM, PostavaId.VRATNA));
    }

    @Test
    void testPocatecniStavAPopisLokality() {
        assertFalse(hra.isUkoncena());

        String popis = hra.popisLokality();
        assertTrue(popis.contains("POKOJ 315"));
        assertTrue(popis.contains("Předměty: energeťák"));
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
        // Pokus o odchod na chodbu se zamčenými dveřmi
        assertEquals("Dveře jsou zamčené.", hra.zpracujPrikaz("jdi chodba"));
        assertEquals("Dveře na chodbu jsou zamčené.", hra.zpracujPrikaz("prozkoumej dvere"));

        // Dojití do koupelny pro klíč
        assertTrue(hra.zpracujPrikaz("jdi koupelna").contains("KOUPELNA"));
        assertEquals("Nic takového tu není.", hra.zpracujPrikaz("vezmi dvere"));
        assertEquals("Sebral jsi klíč.", hra.zpracujPrikaz("vezmi klic"));
        assertEquals("klíč", hra.zpracujPrikaz("inventar"));

        // Návrat do pokoje a odemčení dveří
        hra.zpracujPrikaz("jdi pokoj");
        assertEquals("Použití: pouzi <předmět> <cíl>", hra.zpracujPrikaz("pouzi klic"));
        assertEquals("To nejde.", hra.zpracujPrikaz("pouzi klic okno"));
        assertTrue(hra.zpracujPrikaz("pouzi klic dvere").startsWith("Odemkl jsi dveře"));
        assertEquals("Dveře už jsou odemčené.", hra.zpracujPrikaz("pouzi klic dvere"));
        assertEquals("Dveře na chodbu jsou odemčené.", hra.zpracujPrikaz("prozkoumej dvere"));

        // Nyní už lze projít na chodbu
        assertTrue(hra.zpracujPrikaz("jdi chodba").contains("CHODBA"));
    }

    @Test
    void testManipulaceSPredmetyAInventar() {
        assertEquals("Nemáš u sebe nic.", hra.zpracujPrikaz("inventar"));
        assertEquals("To si nevezmeš.", hra.zpracujPrikaz("vezmi dvere"));
        assertEquals("Nic takového tu není.", hra.zpracujPrikaz("vezmi klic"));

        // Sebrání a položení energeťáku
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
        // 1. Sebrat energeťák v pokoji 315
        assertEquals("Sebral jsi energeťák.", hra.zpracujPrikaz("vezmi energetak"));

        // 2. Dojít do koupelny pro klíč a odemknout dveře
        hra.zpracujPrikaz("jdi koupelna");
        assertEquals("Sebral jsi klíč.", hra.zpracujPrikaz("vezmi klic"));
        hra.zpracujPrikaz("jdi pokoj");
        assertTrue(hra.zpracujPrikaz("pouzi klic dvere").startsWith("Odemkl jsi dveře"));

        // 3. Jít na chodbu a do pokoje 314 za Adamem
        hra.zpracujPrikaz("jdi chodba");
        String pokoj314 = hra.zpracujPrikaz("jdi 314");
        assertTrue(pokoj314.contains("POKOJ 314"));
        assertTrue(pokoj314.contains("Postavy: Adam"));

        // 4. Promluvit s Adamem a dát mu energeťák
        assertEquals("Adam: „" + PostavaId.ADAM.getZakladniReplika() + "“", hra.zpracujPrikaz("hovor adam"));
        assertEquals("Použití: daj <předmět> <postava>", hra.zpracujPrikaz("dej energetak"));

        String vysledekDarovani = hra.zpracujPrikaz("dej energetak adam");
        assertEquals("Adam si vzal energeťák. Dostal jsi kolejní kartu.", vysledekDarovani);
        assertEquals("klíč, kolejní karta", hra.zpracujPrikaz("inventar"));

        // 5. Dojít na vrátnici
        hra.zpracujPrikaz("jdi chodba");
        String vratnice = hra.zpracujPrikaz("jdi vratnice");
        assertTrue(vratnice.contains("VRÁTNICE"));
        assertTrue(vratnice.contains("Postavy: Vrátná"));
        assertEquals("Turniket reaguje na kolejní kartu.", hra.zpracujPrikaz("prozkoumej turniket"));
        assertEquals("To si nevezmeš.", hra.zpracujPrikaz("vezmi turniket"));

        // 6. Projít ven přes turniket -> VÝHRA
        String vyhra = hra.zpracujPrikaz("jdi ven");
        assertTrue(vyhra.contains("VÝHRA!"));
        assertTrue(hra.isUkoncena());

        // Po ukončení hry už příkazy nic nedělají
        assertEquals("", hra.zpracujPrikaz("inventar"));
    }

    @Test
    void testTurniketBezKolejniKarty() {
        // Odemknutí a cesta rovnou na vrátnici bez karty
        hra.zpracujPrikaz("jdi koupelna");
        hra.zpracujPrikaz("vezmi klic");
        hra.zpracujPrikaz("jdi pokoj");
        hra.zpracujPrikaz("pouzi klic dvere");
        hra.zpracujPrikaz("jdi chodba");
        hra.zpracujPrikaz("jdi vratnice");

        assertEquals("Vrátná: „" + PostavaId.VRATNA.getZakladniReplika() + "“", hra.zpracujPrikaz("hovor vratnicka"));
        assertEquals("Bez kolejní karty tě turniket nepustí.", hra.zpracujPrikaz("jdi ven"));
        assertFalse(hra.isUkoncena());
    }

    @Test
    void testPostavaNeniVeHre() {
        // Hra spuštěná bez Adama
        Hra hraBezAdama = new Hra(List.of(PostavaId.VRATNA));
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
    void batohJdeSebratProzkoumatAPolozit() {
        assertTrue(hra.popisLokality().contains("batoh"));
        assertEquals("Sebral jsi batoh.", hra.zpracujPrikaz("vezmi batoh"));
        assertEquals("batoh", hra.zpracujPrikaz("inventar"));
        assertTrue(hra.zpracujPrikaz("prozkoumej batoh").contains("poznámkami ke zkoušce"));

        jdiNaChodbu();
        assertEquals("Položil jsi batoh.", hra.zpracujPrikaz("poloz batoh"));
        assertTrue(hra.popisLokality().contains("batoh"));
        assertFalse(hra.zpracujPrikaz("inventar").contains("batoh"));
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
}
