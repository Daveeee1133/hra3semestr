import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.stream.Collectors;

public class Hra {
    private static final Map<LokalitaId, List<LokalitaId>> VYCHODY = Map.of(
            LokalitaId.MISTNOST_315, List.of(LokalitaId.KOUPELNA, LokalitaId.CHODBA),
            LokalitaId.KOUPELNA, List.of(LokalitaId.MISTNOST_315),
            LokalitaId.CHODBA, List.of(LokalitaId.MISTNOST_315, LokalitaId.MISTNOST_314, LokalitaId.VRATNICE),
            LokalitaId.MISTNOST_314, List.of(LokalitaId.CHODBA),
            LokalitaId.VRATNICE, List.of(LokalitaId.CHODBA, LokalitaId.MIMOBUDOVU),
            LokalitaId.MIMOBUDOVU, List.of());

    private final List<PostavaId> postavyVeHre;
    private final Postavy postavy = new Postavy();
    private final List<PredmetId> inventar = new ArrayList<>();
    private final Map<PredmetId, LokalitaId> umisteniPredmetu = new EnumMap<>(PredmetId.class);

    private LokalitaId lokalita = LokalitaId.MISTNOST_315;
    private boolean dvereOdemceny;
    private boolean ukoncena;

    public Hra(List<PostavaId> postavyVeHre) {
        this.postavyVeHre = List.copyOf(postavyVeHre);
        umisteniPredmetu.put(PredmetId.KLIC, LokalitaId.KOUPELNA);
        umisteniPredmetu.put(PredmetId.ENERGETAK, LokalitaId.MISTNOST_315);
    }

    public boolean isUkoncena() { return ukoncena; }

    public String zpracujPrikaz(String radek) {
        String cisty = LokalitaId.odstranDiakritiku(radek.strip().toLowerCase(Locale.ROOT))
                .replaceAll("\\s+", " ");
        if (cisty.isEmpty() || ukoncena) {
            return "";
        }
        String[] slova = cisty.split("\\s+", 2);
        String argument = slova.length == 2 ? slova[1] : "";

        return switch (slova[0]) {
            case "chod" -> prejdi(argument);
            case "preskumaj" -> prozkoumej(argument);
            case "vezmi" -> vezmi(argument);
            case "poloz" -> poloz(argument);
            case "pouzi" -> pouzij(argument);
            case "hovor" -> postavy.hovor(lokalita, najdiPostavu(argument), inventar);
            case "daj" -> daruj(argument);
            case "inventar" -> inventar.isEmpty() ? "Nemáš u sebe nic." : nazvyPredmetu(inventar);
            case "pomoc" -> """
                    chod <lokalita>, preskumaj [věc], vezmi <předmět>, poloz <předmět>
                    pouzi <předmět> <cíl>, hovor <postava>, daj <předmět> <postava>
                    inventar, pomoc, koniec""";
            case "koniec" -> {
                ukoncena = true;
                yield "Konec hry.";
            }
            default -> "Tomu nerozumím. Napiš pomoc.";
        };
    }

    public String popisLokality() {
        StringJoiner vypis = new StringJoiner(System.lineSeparator());
        vypis.add(nazevLokality(lokalita).toUpperCase(Locale.ROOT));
        vypis.add(switch (lokalita) {
            case MISTNOST_315 -> "Tvůj pokoj. Nezastlaná postel, stůl a dveře na chodbu.";
            case KOUPELNA -> "Malá koupelna se sprchou a zrcadlem.";
            case CHODBA -> "Chodba ve 3. patře. Na konci jsou schody dolů k vrátnici.";
            case MISTNOST_314 -> "Zatemněný pokoj, na stole krabice od pizzy.";
            case VRATNICE -> "Hala v přízemí. Za okénkem sedí vrátná, u východu je turniket.";
            case MIMOBUDOVU -> "Jsi před kolejí.";
        });
        List<PredmetId> predmety = umisteniPredmetu.keySet().stream()
                .filter(p -> umisteniPredmetu.get(p) == lokalita)
                .toList();
        if (!predmety.isEmpty()) {
            vypis.add("Předměty: " + nazvyPredmetu(predmety));
        }
        String jmena = postavyVeHre.stream()
                .filter(p -> p.getLokalita() == lokalita)
                .map(PostavaId::getZobrazovanyNazev)
                .collect(Collectors.joining(", "));
        if (!jmena.isEmpty()) {
            vypis.add("Postavy: " + jmena);
        }
        if (!VYCHODY.get(lokalita).isEmpty()) {
            String vychody = VYCHODY.get(lokalita).stream()
                    .map(p -> switch (p) {
                        case MISTNOST_315 -> "pokoj";
                        case MISTNOST_314 -> "314";
                        case MIMOBUDOVU -> "ven";
                        default -> nazevLokality(p).toLowerCase(Locale.ROOT);
                    })
                    .collect(Collectors.joining(", "));
            vypis.add("Východy: " + vychody);
        }
        return vypis.toString();
    }

    private String prejdi(String nazev) {
        LokalitaId cil = switch (nazev) {
            case "izba", "pokoj", "pokoj 315" -> LokalitaId.MISTNOST_315;
            case "kupelna" -> LokalitaId.KOUPELNA;
            case "pokoj 314" -> LokalitaId.MISTNOST_314;
            case "vratnica" -> LokalitaId.VRATNICE;
            case "von", "ven", "venku" -> LokalitaId.MIMOBUDOVU;
            default -> LokalitaId.zTextu(nazev);
        };
        if (cil == null || !VYCHODY.get(lokalita).contains(cil)) {
            return "Tam se odsud nedostaneš.";
        }
        if (lokalita == LokalitaId.MISTNOST_315 && cil == LokalitaId.CHODBA && !dvereOdemceny) {
            return "Dveře jsou zamčené.";
        }
        if (cil == LokalitaId.MIMOBUDOVU && !inventar.contains(PredmetId.KOLEJNI_KARTA)) {
            return "Bez kolejní karty tě turniket nepustí.";
        }
        lokalita = cil;
        if (cil == LokalitaId.MIMOBUDOVU) {
            ukoncena = true;
            return "Přiložíš kartu k turniketu a projdeš.\nJsi venku a zkoušku stihneš. VÝHRA!";
        }
        return popisLokality();
    }

    private String prozkoumej(String nazev) {
        if (nazev.isEmpty()) {
            return popisLokality();
        }
        if (jeObjektVLokalite(nazev)) {
            return nazev.equals("turniket") ? "Turniket reaguje na kolejní kartu."
                    : dvereOdemceny ? "Dveře na chodbu jsou odemčené." : "Dveře na chodbu jsou zamčené.";
        }
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || (!inventar.contains(predmet) && umisteniPredmetu.get(predmet) != lokalita)) {
            return "Nic takového tu není.";
        }
        return switch (predmet) {
            case KLIC -> "Klíč od dveří pokoje 315.";
            case ENERGETAK -> "Plechovka energetického nápoje. Adam ji chce za kolejní kartu.";
            case KOLEJNI_KARTA -> "Kolejní karta k turniketu na vrátnici.";
        };
    }

    private String vezmi(String nazev) {
        if (jeObjektVLokalite(nazev)) {
            return "To si nevezmeš.";
        }
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || umisteniPredmetu.get(predmet) != lokalita) {
            return "Nic takového tu není.";
        }
        umisteniPredmetu.remove(predmet);
        inventar.add(predmet);
        return "Sebral jsi " + nazevPredmetuVeVete(predmet) + ".";
    }

    private String poloz(String nazev) {
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || !inventar.remove(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        umisteniPredmetu.put(predmet, lokalita);
        return "Položil jsi " + nazevPredmetuVeVete(predmet) + ".";
    }

    private String pouzij(String argument) {
        String[] casti = rozdelPredmetACil(argument);
        if (casti.length != 2) {
            return "Použití: pouzi <předmět> <cíl>";
        }
        PredmetId predmet = najdiPredmet(casti[0]);
        if (predmet == null || !inventar.contains(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (predmet != PredmetId.KLIC || !casti[1].equals("dvere") || lokalita != LokalitaId.MISTNOST_315) {
            return "To nejde.";
        }
        if (dvereOdemceny) {
            return "Dveře už jsou odemčené.";
        }
        dvereOdemceny = true;
        return "Odemkl jsi dveře.";
    }

    private String daruj(String argument) {
        String[] casti = rozdelPredmetACil(argument);
        if (casti.length != 2) {
            return "Použití: daj <předmět> <postava>";
        }
        return postavy.daruj(lokalita, najdiPostavu(casti[1]), najdiPredmet(casti[0]), inventar);
    }

    private PostavaId najdiPostavu(String jmeno) {
        PostavaId postava = PostavaId.zTextu(jmeno);
        return postava != null && postavyVeHre.contains(postava) ? postava : null;
    }

    private boolean jeObjektVLokalite(String nazev) {
        return (lokalita == LokalitaId.MISTNOST_315 && nazev.equals("dvere"))
                || (lokalita == LokalitaId.VRATNICE && nazev.equals("turniket"));
    }

    private static String[] rozdelPredmetACil(String argument) {
        return argument.split(" (?=\\S+$)", 2);
    }

    private static PredmetId najdiPredmet(String nazev) {
        return nazev.equals("kluc") ? PredmetId.KLIC : PredmetId.zTextu(nazev);
    }

    private static String nazvyPredmetu(List<PredmetId> predmety) {
        return predmety.stream()
                .map(p -> p.getZobrazovanyNazev().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
    }

    private static String nazevPredmetuVeVete(PredmetId predmet) {
        return predmet == PredmetId.KOLEJNI_KARTA ? "kolejní kartu"
                : predmet.getZobrazovanyNazev().toLowerCase(Locale.ROOT);
    }

    private static String nazevLokality(LokalitaId lokalita) {
        return switch (lokalita) {
            case MISTNOST_315 -> "Pokoj 315";
            case MISTNOST_314 -> "Pokoj 314";
            case VRATNICE -> "Vrátnice";
            case MIMOBUDOVU -> "Venku";
            default -> lokalita.getZobrazovanyNazev();
        };
    }
}
