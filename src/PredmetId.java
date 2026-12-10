import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public enum PredmetId {
    KLIC("klic", "Klíč", "Koupelna", "pouzij klic dvere v pokoji 315 odemkne dvere na chodbu", false, true),
    ENERGETAK("energetak", "Energeťák", "Pokoj 315", "dej energetak adam, Adam za něj dá kolejní kartu", true, true),
    KOLEJNI_KARTA("kolejni karta", "Kolejní karta", "Od Adama", "Otevře turniket příkazem pouzi kolejni karta terminal.", false, true),
    ABSINT("absint", "Absint", "Chodba", "vypij absint a ukonči hru druhým (špatným) koncem", false, false),
    PIZZA("pizza", "Kousek pizzy", "Pokoj 314", "snez pizza", true, false),
    LAHEV("lahev", "Láhev", "Pokoj 315", "vypij lahev nebo pouzi lahev kytka", false, false),
    KYTKA("kytka", "Kytka", "Chodba", "pouzi lahev kytka", false, false),
    BATOH("batoh", "Batoh", "Pokoj 315", "vezmi batoh, abys mohl nosit předměty", false, true);

    private final String prikazovyNazev;
    private final String zobrazovanyNazev;
    private final String kdeZiskat;
    private final String pouziti;
    private final boolean spotrebujeSe;
    private final boolean potrebny;

    PredmetId(String prikazovyNazev, String zobrazovanyNazev, String kdeZiskat, String pouziti, boolean spotrebujeSe, boolean potrebny) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
        this.kdeZiskat = kdeZiskat;
        this.pouziti = pouziti;
        this.spotrebujeSe = spotrebujeSe;
        this.potrebny = potrebny;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }
    public String getKdeZiskat() { return kdeZiskat; }
    public String getPouziti() { return pouziti; }
    public boolean isSpotrebujeSe() { return spotrebujeSe; }
    public boolean isPotrebny() { return potrebny; }

    public static PredmetId zTextu(String text) {
        String normalizovany = odstranDiakritiku(text.trim().toLowerCase());
        String cisty = switch (normalizovany) {
            case "kolejni kartu" -> "kolejni karta";
            case "pizzu", "kus pizzy" -> "pizza";
            case "flaska", "flasku", "lahev vody", "flaska vody" -> "lahev";
            case "kytku", "kvetina", "rostlina" -> "kytka";
            default -> normalizovany;
        };
        return Arrays.stream(values())
                .filter(p -> p.prikazovyNazev.equals(cisty)
                        || odstranDiakritiku(p.zobrazovanyNazev.toLowerCase()).equals(cisty))
                .findFirst()
                .orElse(null);
    }

    public static List<PredmetId> nactiZeSouboru(Path soubor) throws IOException {
        return Files.readAllLines(soubor, StandardCharsets.UTF_8)
                .stream()
                .filter(radek -> !radek.isBlank())
                .map(PredmetId::zTextu)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
    public static Map<PredmetId, LokalitaId> nactiUmisteniZeSouboru(Path soubor) throws IOException {
        Map<PredmetId, LokalitaId> umisteni = new EnumMap<>(PredmetId.class);
        Files.readAllLines(soubor, StandardCharsets.UTF_8)
                .stream()
                .filter(radek -> !radek.isBlank())
                .map(radek -> radek.split(";", 2))
                .filter(casti -> casti.length == 2)
                .forEach(casti -> {
                    PredmetId predmet = zTextu(casti[0]);
                    LokalitaId lokalita = LokalitaId.zTextu(casti[1]);
                    if (predmet != null && lokalita != null) {
                        umisteni.put(predmet, lokalita);
                    }
                });
        return umisteni;
    }

    public static void ulozDoSouboru(Path soubor, List<PredmetId> predmety) throws IOException {
        List<String> radky = predmety.stream()
                .map(PredmetId::getZobrazovanyNazev)
                .collect(Collectors.toList());
        Files.write(soubor, radky, StandardCharsets.UTF_8);
    }

    public static String odstranDiakritiku(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
