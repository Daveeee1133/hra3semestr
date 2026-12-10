import java.util.Arrays;
import java.util.List;

public enum PruchodId {
    DVERE("dvere", "Dveře", LokalitaId.MISTNOST_315, LokalitaId.CHODBA,
            true, PredmetId.KLIC, "Dveře jsou zamčené."),
    TURNIKET("turniket", "Turniket", LokalitaId.VRATNICE, LokalitaId.MIMOBUDOVU,
            false, PredmetId.KOLEJNI_KARTA, "Bez kolejní karty tě turniket nepustí.");

    private final String prikazovyNazev;
    private final String zobrazovanyNazev;
    private final LokalitaId odkud;
    private final LokalitaId kam;
    private final boolean zamceny;              // u dveří po odemčení není potřeba dál nosit klíč
    private final PredmetId potrebnyPredmet;
    private final String textPriNesplneni;

    PruchodId(String prikazovyNazev, String zobrazovanyNazev, LokalitaId odkud, LokalitaId kam,
              boolean zamceny, PredmetId potrebnyPredmet, String textPriNesplneni) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
        this.odkud = odkud;
        this.kam = kam;
        this.zamceny = zamceny;
        this.potrebnyPredmet = potrebnyPredmet;
        this.textPriNesplneni = textPriNesplneni;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }
    public LokalitaId getOdkud() { return odkud; }
    public LokalitaId getKam() { return kam; }
    public boolean isZamceny() { return zamceny; }
    public PredmetId getPotrebnyPredmet() { return potrebnyPredmet; }
    public String getTextPriNesplneni() { return textPriNesplneni; }

    public String getTextPriNesplneni(List<PredmetId> inventar) {
        if (!zamceny && inventar.contains(potrebnyPredmet)) {
            return "Turniket je zavřený. Použij kolejní kartu na terminálu.";
        }
        return textPriNesplneni;
    }

    // Odemčení dveří i otevření turniketu jsou součástí rozehraného stavu.
    public boolean muzeProjit(boolean odemceno, List<PredmetId> inventar) {
        return odemceno && (zamceny || inventar.contains(potrebnyPredmet));
    }

    // průchod platí oběma směry
    public static PruchodId najdi(LokalitaId z, LokalitaId na) {
        return Arrays.stream(values())
                .filter(p -> (p.odkud == z && p.kam == na) || (p.odkud == na && p.kam == z))
                .findFirst()
                .orElse(null);
    }

    public static PruchodId zTextu(String text) {
        String normalizovany = LokalitaId.odstranDiakritiku(text.trim().toLowerCase());
        String cisty = normalizovany.equals("terminal") ? TURNIKET.prikazovyNazev : normalizovany;
        return Arrays.stream(values())
                .filter(p -> p.prikazovyNazev.equals(cisty)
                        || LokalitaId.odstranDiakritiku(p.zobrazovanyNazev.toLowerCase()).equals(cisty))
                .findFirst()
                .orElse(null);
    }
}
