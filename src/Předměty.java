public class Predmet {
    private final String nazev;
    private final String popis;
    private final LokalitaId vychoziLokalita;

    public Predmet(String nazev, String popis, LokalitaId vychoziLokalita) {
        this.nazev = nazev;
        this.popis = popis;
        this.vychoziLokalita = vychoziLokalita;
    }

    public String getNazev() {
        return nazev;
    }

    public String getPopis() {
        return popis;
    }

    public LokalitaId getVychoziLokalita() {
        return vychoziLokalita;
    }
}