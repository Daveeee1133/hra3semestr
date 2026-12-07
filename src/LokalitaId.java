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
    MISTNOST_315("mistnost", "mistnost 315"),
    KOUPELNA("kouplena", "koupelna"),
    CHODBA("chodba", "CHODBA"),
    MISTNOST_314("314", "MISTNOST 314"),
    VRATNICE("vratnice", "VRATNICE"),
    MIMOBUDOVU("mimobudovu", "MIMOBUDOVU");

    private static final Pattern DIAKRITIKA = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private final String prikazovyNazev;
    private final String zobrazovanyNazev;

    LokalitaId(String prikazovyNazev, String zobrazovanyNazev) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }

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