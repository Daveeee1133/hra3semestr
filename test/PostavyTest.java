import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PostavyTest {

    private Postavy postavy;
    private List<PredmetId> inventar;

    @BeforeEach
    void setUp() {
        postavy = new Postavy();
        inventar = new ArrayList<>();
    }

    @Test
    void testPocatecniStavAObnovStav() {
        assertFalse(postavy.isAdamDostalEnergetak());

        postavy.obnovStav(true);
        assertTrue(postavy.isAdamDostalEnergetak());

        postavy.obnovStav(false);
        assertFalse(postavy.isAdamDostalEnergetak());
    }

    @Test
    void testHovorPostavaNeniVLokaliteNeboNull() {
        assertEquals("Nikdo takový tu není.",
                postavy.hovor(LokalitaId.MISTNOST_315, null, inventar));
        assertEquals("Nikdo takový tu není.",
                postavy.hovor(LokalitaId.MISTNOST_315, PostavaId.ADAM, inventar));
        assertEquals("Nikdo takový tu není.",
                postavy.hovor(LokalitaId.CHODBA, PostavaId.VRATNA, inventar));
    }

    @Test
    void testHovorSAdamemPredAPoPredaniEnergetaku() {
        assertEquals("Adam: „" + PostavaId.ADAM.getZakladniReplika() + "“",
                postavy.hovor(LokalitaId.MISTNOST_314, PostavaId.ADAM, inventar));

        postavy.obnovStav(true);

        assertEquals("Adam: „" + PostavaId.ADAM.getDruhaReplika() + "“",
                postavy.hovor(LokalitaId.MISTNOST_314, PostavaId.ADAM, inventar));
    }

    @Test
    void testHovorSVratnouBezASVlastnictvimKarty() {
        assertEquals("Vrátná: „" + PostavaId.VRATNA.getZakladniReplika() + "“",
                postavy.hovor(LokalitaId.VRATNICE, PostavaId.VRATNA, inventar));

        inventar.add(PredmetId.KOLEJNI_KARTA);

        assertEquals("Vrátná: „" + PostavaId.VRATNA.getDruhaReplika() + "“",
                postavy.hovor(LokalitaId.VRATNICE, PostavaId.VRATNA, inventar));
    }

    @Test
    void testDarujUspesnePredaniEnergetakuAdamovi() {
        inventar.add(PredmetId.ENERGETAK);
        inventar.add(PredmetId.KLIC);

        String vysledek = postavy.daruj(
                LokalitaId.MISTNOST_314,
                PostavaId.ADAM,
                PredmetId.ENERGETAK,
                inventar
        );

        assertEquals("Adam si vzal energeťák. Dostal jsi kolejní kartu.", vysledek);
        assertTrue(postavy.isAdamDostalEnergetak());
        assertFalse(inventar.contains(PredmetId.ENERGETAK));
        assertTrue(inventar.contains(PredmetId.KOLEJNI_KARTA));
        assertTrue(inventar.contains(PredmetId.KLIC));
    }

    @Test
    void testDarujChyboveStavy() {
        inventar.add(PredmetId.ENERGETAK);
        inventar.add(PredmetId.KLIC);

        // Postava je null nebo v jiné místnosti
        assertEquals("Nikdo takový tu není.",
                postavy.daruj(LokalitaId.MISTNOST_314, null, PredmetId.ENERGETAK, inventar));
        assertEquals("Nikdo takový tu není.",
                postavy.daruj(LokalitaId.CHODBA, PostavaId.ADAM, PredmetId.ENERGETAK, inventar));

        // Předmět je null nebo není v inventáři
        assertEquals("Nic takového u sebe nemáš.",
                postavy.daruj(LokalitaId.MISTNOST_314, PostavaId.ADAM, null, inventar));
        assertEquals("Nic takového u sebe nemáš.",
                postavy.daruj(LokalitaId.MISTNOST_314, PostavaId.ADAM, PredmetId.KOLEJNI_KARTA, inventar));

        // Nechtěný předmět nebo postava, která nic nechce (Vrátná)
        assertEquals("Tohle nechci.",
                postavy.daruj(LokalitaId.MISTNOST_314, PostavaId.ADAM, PredmetId.KLIC, inventar));
        assertEquals("Tohle nechci.",
                postavy.daruj(LokalitaId.VRATNICE, PostavaId.VRATNA, PredmetId.ENERGETAK, inventar));

        // Opakované darování energeťáku Adamovi poté, co už jeden dostal
        postavy.daruj(LokalitaId.MISTNOST_314, PostavaId.ADAM, PredmetId.ENERGETAK, inventar);
        inventar.add(PredmetId.ENERGETAK);
        assertEquals("Tohle nechci.",
                postavy.daruj(LokalitaId.MISTNOST_314, PostavaId.ADAM, PredmetId.ENERGETAK, inventar));
    }
}
