import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public enum LokalitaId {
    MISTNOST_315("mistnost", "mistnost 315", "Tvůj pokoj. Nezastlaná postel, stůl a dveře na chodbu."),
    KOUPELNA("koupelna", "koupelna", "Malá koupelna se sprchou a zrcadlem."),
    CHODBA("chodba", "CHODBA", "Chodba ve 3. patře. Na konci jsou schody dolů k vrátnici."),
    MISTNOST_314("314", "MISTNOST 314", "Zatemněný pokoj, na stole krabice od pizzy."),
    VRATNICE("vratnice", "VRATNICE", "Hala v přízemí. Za okénkem sedí vrátná, u východu je turniket."),
    MIMOBUDOVU("mimobudovu", "MIMOBUDOVU", "Jsi venku před kolejí.");

    private static final Pattern DIAKRITIKA = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private final String prikazovyNazev;
    private final String zobrazovanyNazev;
    private final String popis;

    LokalitaId(String prikazovyNazev, String zobrazovanyNazev, String popis) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
        this.popis = popis;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }
    public String getPopis() { return popis; }

    // sousedé jsou v metodě, protože enum se v konstruktoru nemůže odkazovat na konstanty, které jsou až pod ním
    public List<LokalitaId> getSousedi() {
        return switch (this) {
            case MISTNOST_315 -> List.of(KOUPELNA, CHODBA);
            case KOUPELNA -> List.of(MISTNOST_315);
            case CHODBA -> List.of(MISTNOST_315, MISTNOST_314, VRATNICE);
            case MISTNOST_314 -> List.of(CHODBA);
            case VRATNICE -> List.of(CHODBA, MIMOBUDOVU);
            case MIMOBUDOVU -> List.of();   // cíl hry, odsud už se nikam nechodí
        };
    }

    public boolean jeSousedem(LokalitaId lokalita) {
        return getSousedi().contains(lokalita);
    }

    public static LokalitaId zTextu(String text) {
        String cisty = odstranDiakritiku(text.trim().toLowerCase(Locale.ROOT));
        return Arrays.stream(values())
                .filter(l -> l.prikazovyNazev.equals(cisty)
                        || odstranDiakritiku(l.zobrazovanyNazev.toLowerCase(Locale.ROOT)).equals(cisty))
                .findFirst()
                .orElse(null);
    }

    public static List<LokalitaId> nactiZeSouboru(Path soubor) throws IOException {
        return Files.readAllLines(soubor, StandardCharsets.UTF_8)
                .stream()
                .filter(radek -> !radek.isBlank())
                .map(LokalitaId::zTextu)
                .filter(Objects::nonNull)
                .toList();
    }

    public static void ulozDoSouboru(Path soubor, List<LokalitaId> lokality) throws IOException {
        List<String> radky = lokality.stream()
                .map(LokalitaId::getZobrazovanyNazev)
                .toList();
        Files.write(soubor, radky, StandardCharsets.UTF_8);
    }

    public static String odstranDiakritiku(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .transform(DIAKRITIKA::matcher)
                .replaceAll("");
    }
}