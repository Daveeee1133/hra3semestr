import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public enum PostavaId {
    ADAM("adam", "Adam", LokalitaId.MISTNOST_314,
            "Kartu mám, ale bez energeťáku nevstanu. Přines mi ho.",
            "Díky, hodně štěstí u zkoušky!",
            PredmetId.ENERGETAK, PredmetId.KOLEJNI_KARTA),
    VRATNA("vratnicka", "Vrátná", LokalitaId.VRATNICE,
            "Bez kolejní karty tě ven nepustím.",
            "Tak šup, ať to stihneš.",
            null, null);

    private final String prikazovyNazev;
    private final String zobrazovanyNazev;
    private final LokalitaId lokalita;
    private final String zakladniReplika;
    private final String druhaReplika;
    private final PredmetId pozadovanyPredmet;
    private final PredmetId odmena;

    PostavaId(String prikazovyNazev, String zobrazovanyNazev, LokalitaId lokalita,
              String zakladniReplika, String druhaReplika,
              PredmetId pozadovanyPredmet, PredmetId odmena) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
        this.lokalita = lokalita;
        this.zakladniReplika = zakladniReplika;
        this.druhaReplika = druhaReplika;
        this.pozadovanyPredmet = pozadovanyPredmet;
        this.odmena = odmena;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }
    public LokalitaId getLokalita() { return lokalita; }
    public String getZakladniReplika() { return zakladniReplika; }
    public String getDruhaReplika() { return druhaReplika; }
    public PredmetId getPozadovanyPredmet() { return pozadovanyPredmet; }
    public PredmetId getOdmena() { return odmena; }

    public static PostavaId zTextu(String text) {
        if (text == null) {
            return null;
        }
        String cisty = LokalitaId.odstranDiakritiku(text.trim().toLowerCase(Locale.ROOT));
        return Arrays.stream(values())
                .filter(p -> p.prikazovyNazev.equals(cisty)
                        || LokalitaId.odstranDiakritiku(p.zobrazovanyNazev.toLowerCase(Locale.ROOT)).equals(cisty))
                .findFirst()
                .orElse(null);
    }

    public static List<PostavaId> nactiZeSouboru(Path soubor) throws IOException {
        return Files.readAllLines(soubor, StandardCharsets.UTF_8)
                .stream()
                .filter(radek -> !radek.isBlank())
                .map(PostavaId::zTextu)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public static void ulozDoSouboru(Path soubor, List<PostavaId> postavy) throws IOException {
        List<String> radky = postavy.stream()
                .map(PostavaId::getZobrazovanyNazev)
                .collect(Collectors.toList());
        Files.write(soubor, radky, StandardCharsets.UTF_8);
    }
}
