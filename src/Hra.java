import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

public class Hra {
    private final List<PostavaId> postavyVeHre;
    private final Postavy postavy = new Postavy();
    private final List<PredmetId> inventar = new ArrayList<>();
    private final Map<PredmetId, LokalitaId> umisteniPredmetu = new EnumMap<>(PredmetId.class);
    private final Set<PruchodId> odemcenePruchody = EnumSet.noneOf(PruchodId.class);

    private LokalitaId lokalita = LokalitaId.MISTNOST_315;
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
            case "jdi" -> prejdi(argument);
            case "prozkoumej" -> prozkoumej(argument);
            case "vezmi" -> vezmi(argument);
            case "poloz" -> poloz(argument);
            case "pouzi" -> pouzij(argument);
            case "hovor" -> postavy.hovor(lokalita, najdiPostavu(argument), inventar);
            case "dej" -> daruj(argument);
            case "inventar" -> inventar.isEmpty() ? "Nemáš u sebe nic." : nazvyPredmetu(inventar);
            case "pomoc" -> """
                    jdi <lokalita>, prozkoumej [věc], vezmi <předmět>, poloz <předmět>
                    pouzi <předmět> <cíl>, hovor <postava>, dej <předmět> <postava>
                    inventar, pomoc, konec""";
            case "konec" -> {
                ukoncena = true;
                yield "Konec hry.";
            }
            default -> "Tomu nerozumím. Napiš pomoc.";
        };
    }

    public String popisLokality() {
        StringJoiner vypis = new StringJoiner(System.lineSeparator());
        vypis.add(nazevLokality(lokalita).toUpperCase(Locale.ROOT));
        vypis.add(lokalita.getPopis());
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
        List<LokalitaId> sousedi = lokalita.getSousedi();
        if (!sousedi.isEmpty()) {
            String vychody = sousedi.stream()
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
            case "pokoj", "pokoj 315" -> LokalitaId.MISTNOST_315;
            case "koupelna" -> LokalitaId.KOUPELNA;
            case "pokoj 314" -> LokalitaId.MISTNOST_314;
            case "vratnice" -> LokalitaId.VRATNICE;
            case "ven", "venku" -> LokalitaId.MIMOBUDOVU;
            default -> LokalitaId.zTextu(nazev);
        };
        if (cil == null || !lokalita.jeSousedem(cil)) {
            return "Odsud se tam nedostaneš.";
        }
        PruchodId pruchod = PruchodId.najdi(lokalita, cil);
        if (pruchod != null && !pruchod.muzeProjit(odemcenePruchody.contains(pruchod), inventar)) {
            return pruchod.getTextPriNesplneni();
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
        PruchodId pruchod = najdiObjektVLokalite(nazev);
        if (pruchod == PruchodId.TURNIKET) {
            return "Turniket reaguje na kolejní kartu.";
        }
        if (pruchod == PruchodId.DVERE) {
            return odemcenePruchody.contains(pruchod)
                    ? "Dveře na chodbu jsou odemčené." : "Dveře na chodbu jsou zamčené.";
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
        if (najdiObjektVLokalite(nazev) != null) {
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
        PruchodId pruchod = najdiObjektVLokalite(casti[1]);
        if (pruchod == null || !pruchod.isZamceny() || pruchod.getPotrebnyPredmet() != predmet) {
            return "To nejde.";
        }
        if (!odemcenePruchody.add(pruchod)) {
            return "Dveře už jsou odemčené.";
        }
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

    private PruchodId najdiObjektVLokalite(String nazev) {
        PruchodId pruchod = PruchodId.zTextu(nazev);
        return pruchod != null && pruchod.getOdkud() == lokalita ? pruchod : null;
    }

    private static String[] rozdelPredmetACil(String argument) {
        return argument.split(" (?=\\S+$)", 2);
    }

    private static PredmetId najdiPredmet(String nazev) {
        return nazev.equals("klic") ? PredmetId.KLIC : PredmetId.zTextu(nazev);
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
