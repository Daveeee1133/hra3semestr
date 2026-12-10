import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PruchodIdTest {

    @Test
    void najdiNajdeDvereMeziPokojemAChodbou() {
        assertEquals(PruchodId.DVERE, PruchodId.najdi(LokalitaId.MISTNOST_315, LokalitaId.CHODBA));
    }

    @Test
    void najdiFungujeObemaSmery() {
        assertEquals(PruchodId.DVERE, PruchodId.najdi(LokalitaId.CHODBA, LokalitaId.MISTNOST_315));
    }

    @Test
    void najdiVratiNullKdyzPruchodNeniPodminen() {
        assertNull(PruchodId.najdi(LokalitaId.MISTNOST_315, LokalitaId.KOUPELNA));
    }

    @Test
    void zamceneDvereNepustiDokudNejsouOdemcene() {
        assertFalse(PruchodId.DVERE.muzeProjit(false, List.of(PredmetId.KLIC)));   // samotný klíč v inventáři nestačí
        assertTrue(PruchodId.DVERE.muzeProjit(true, List.of()));
    }

    @Test
    void turniketPustiJenPoOtevreniASKolejniKartou() {
        assertFalse(PruchodId.TURNIKET.muzeProjit(false, List.of(PredmetId.ENERGETAK)));
        assertFalse(PruchodId.TURNIKET.muzeProjit(true, List.of()));
        assertFalse(PruchodId.TURNIKET.muzeProjit(false, List.of(PredmetId.KOLEJNI_KARTA)));
        assertTrue(PruchodId.TURNIKET.muzeProjit(true, List.of(PredmetId.KOLEJNI_KARTA)));
    }

    @Test
    void najdiTurniketMeziVratniciAVenkem() {
        assertEquals(PruchodId.TURNIKET, PruchodId.najdi(LokalitaId.VRATNICE, LokalitaId.MIMOBUDOVU));
        assertNull(PruchodId.najdi(LokalitaId.CHODBA, LokalitaId.MIMOBUDOVU));
    }

    @Test
    void zTextuNajdePruchodSDiakritikou() {
        assertEquals(PruchodId.DVERE, PruchodId.zTextu("Dveře"));
        assertEquals(PruchodId.TURNIKET, PruchodId.zTextu("Terminál"));
        assertNull(PruchodId.zTextu("okno"));
    }
}
