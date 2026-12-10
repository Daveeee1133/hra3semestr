import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

public class Hra {
    private static final Path SLOZKA_ULOZENI = Path.of("ulozene");
    private static final Map<PredmetId, LokalitaId> VYCHOZI_UMISTENI_DOPLNKU = Map.of(
            PredmetId.PIZZA, LokalitaId.MISTNOST_314,
            PredmetId.LAHEV, LokalitaId.MISTNOST_315,
            PredmetId.KYTKA, LokalitaId.CHODBA,
            PredmetId.BATOH, LokalitaId.MISTNOST_315);

    private final List<PostavaId> postavyVeHre;
    private final List<LokalitaId> lokalityVeHre;
    private final Postavy postavy = new Postavy();
    private final List<PredmetId> inventar = new ArrayList<>();
    private final Map<PredmetId, LokalitaId> umisteniPredmetu = new EnumMap<>(PredmetId.class);
    private final Set<PruchodId> odemcenePruchody = EnumSet.noneOf(PruchodId.class);

    private LokalitaId lokalita = LokalitaId.MISTNOST_315;
    private boolean lahevPlna = true;
    private boolean kytkaZalita;
    private boolean snedlPizzu;
    private boolean ukoncena;

    public Hra(List<PostavaId> postavyVeHre, List<LokalitaId> lokalityVeHre,
               Map<PredmetId, LokalitaId> pocatecniUmisteni) {
        this.postavyVeHre = List.copyOf(postavyVeHre);
        this.lokalityVeHre = List.copyOf(lokalityVeHre);
        umisteniPredmetu.putAll(pocatecniUmisteni);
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
            case "pouzi", "pouzij" -> pouzij(argument);
            case "hovor" -> postavy.hovor(lokalita, najdiPostavu(argument), dostupnyInventar());
            case "dej" -> daruj(argument);
            case "snez" -> snez(argument);
            case "vypij" -> vypij(argument);
            case "uloz" -> uloz(argument);
            case "nahraj" -> nahraj(argument);
            case "inventar", "batoh" -> vypisInventar();
            case "pomoc" -> """
                    jdi <lokalita>, prozkoumej [věc], vezmi <předmět>, poloz <předmět>
                    pouzi <předmět> <cíl>, hovor <postava>, dej <předmět> <postava>
                    snez <předmět>, vypij <předmět>, inventar (nebo batoh), uloz <název>, nahraj <název>, pomoc, konec
                    Než začneš sbírat předměty, vezmi batoh.""";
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
        List<LokalitaId> sousedi = lokalita.getSousedi().stream()
                .filter(lokalityVeHre::contains)
                .toList();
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
        if (cil == null || !lokalita.jeSousedem(cil) || !lokalityVeHre.contains(cil)) {
            return "Odsud se tam nedostaneš.";
        }
        PruchodId pruchod = PruchodId.najdi(lokalita, cil);
        List<PredmetId> nesenePredmety = dostupnyInventar();
        if (pruchod != null && !pruchod.muzeProjit(odemcenePruchody.contains(pruchod), nesenePredmety)) {
            return pruchod.getTextPriNesplneni(nesenePredmety);
        }
        lokalita = cil;
        if (cil == LokalitaId.MIMOBUDOVU) {
            ukoncena = true;
            return "Projdeš otevřeným turniketem.\nJsi venku a zkoušku stihneš. VÝHRA!";
        }
        return popisLokality();
    }

    private String prozkoumej(String nazev) {
        if (nazev.isEmpty()) {
            return popisLokality();
        }
        PruchodId pruchod = najdiObjektVLokalite(nazev);
        if (pruchod == PruchodId.TURNIKET) {
            return odemcenePruchody.contains(pruchod) ? "Turniket je otevřený."
                    : "Turniket je zavřený. Zkus příkaz pouzi kolejni karta terminal.";
        }
        if (pruchod == PruchodId.DVERE) {
            return odemcenePruchody.contains(pruchod)
                    ? "Dveře na chodbu jsou odemčené." : "Dveře na chodbu jsou zamčené.";
        }
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || (!maUSebe(predmet) && umisteniPredmetu.get(predmet) != lokalita)) {
            return "Nic takového tu není.";
        }
        return switch (predmet) {
            case KLIC -> "Klíč od dveří pokoje 315.";
            case ENERGETAK -> "Plechovka energetického nápoje. Adam ji chce za kolejní kartu.";
            case KOLEJNI_KARTA -> "Kolejní karta k turniketu na vrátnici. " + predmet.getPouziti();
            case ABSINT -> "Lahev zeleného absintu. Silný, 70 %.";
            case PIZZA -> "V krabici zbyl poslední kousek pizzy. Můžeš ho sníst příkazem snez pizza.";
            case LAHEV -> lahevPlna ? "Láhev je plná vody. Můžeš ji vypít nebo s ní zalít kytku."
                    : "Láhev je prázdná.";
            case KYTKA -> kytkaZalita ? "Kytka je zalitá. Hlína v květináči je vlhká."
                    : "Kytka má suchou hlínu. Pokud máš vodu, zkus příkaz pouzi lahev kytka.";
            case BATOH -> "Tvůj školní batoh na sebrané předměty. "
                    + (inventar.isEmpty() ? "Batoh je prázdný." : "Uvnitř je " + nazvyPredmetu(inventar) + ".");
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
        if (predmet == PredmetId.KYTKA) {
            return "To si nevezmeš.";
        }
        if (predmet != PredmetId.BATOH && !neseBatoh()) {
            return "Nejdřív si vezmi batoh.";
        }
        umisteniPredmetu.remove(predmet);
        if (predmet != PredmetId.BATOH) {
            inventar.add(predmet);
        }
        return "Sebral jsi " + nazevPredmetuVeVete(predmet) + ".";
    }

    private String poloz(String nazev) {
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || !maUSebe(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (predmet != PredmetId.BATOH) {
            inventar.remove(predmet);
        }
        umisteniPredmetu.put(predmet, lokalita);
        return "Položil jsi " + nazevPredmetuVeVete(predmet) + ".";
    }

    private boolean neseBatoh() {
        return !umisteniPredmetu.containsKey(PredmetId.BATOH);
    }

    private boolean maUSebe(PredmetId predmet) {
        return neseBatoh() && (predmet == PredmetId.BATOH || inventar.contains(predmet));
    }

    private List<PredmetId> dostupnyInventar() {
        return neseBatoh() ? inventar : List.of();
    }

    private String vypisInventar() {
        if (!neseBatoh()) {
            return "Batoh u sebe nemáš.";
        }
        return inventar.isEmpty() ? "Nemáš u sebe nic." : nazvyPredmetu(inventar);
    }

    private String pouzij(String argument) {
        String[] casti = rozdelPredmetACil(argument);
        if (casti.length != 2) {
            return "Použití: pouzi <předmět> <cíl>";
        }
        PredmetId predmet = najdiPredmet(casti[0]);
        if (predmet == null || !maUSebe(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (predmet == PredmetId.LAHEV && najdiPredmet(casti[1]) == PredmetId.KYTKA) {
            return zalijKytku();
        }
        PruchodId pruchod = najdiObjektVLokalite(casti[1]);
        if (pruchod == null || pruchod.getPotrebnyPredmet() != predmet) {
            return "To nejde.";
        }
        boolean noveOtevreny = odemcenePruchody.add(pruchod);
        if (pruchod == PruchodId.TURNIKET) {
            return noveOtevreny ? "Přiložil jsi kartu k terminálu. Turniket se otevřel."
                    : "Turniket už je otevřený.";
        }
        if (!noveOtevreny) {
            return "Dveře už jsou odemčené.";
        }
        return "Odemkl jsi dveře, můžeš jít na chodbu.";
    }

    private String snez(String nazev) {
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || !maUSebe(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (predmet != PredmetId.PIZZA) {
            return "Tohle se jíst nedá.";
        }
        inventar.remove(predmet);
        snedlPizzu = true;
        return "Snědl jsi poslední kousek pizzy.";
    }

    private String zalijKytku() {
        if (umisteniPredmetu.get(PredmetId.KYTKA) != lokalita) {
            return "Tady žádná kytka není.";
        }
        if (kytkaZalita) {
            return "Kytka už je zalitá.";
        }
        if (!lahevPlna) {
            return "Láhev je prázdná.";
        }
        lahevPlna = false;
        kytkaZalita = true;
        return "Zalil jsi kytku. Láhev je teď prázdná.";
    }

    private String vypij(String nazev) {
        PredmetId predmet = najdiPredmet(nazev);
        if (predmet == null || !maUSebe(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (predmet == PredmetId.LAHEV) {
            if (!lahevPlna) {
                return "Láhev je prázdná.";
            }
            lahevPlna = false;
            return "Napil ses vody. Láhev je teď prázdná.";
        }
        if (predmet != PredmetId.ABSINT) {
            return "Tohle radši nepij, ještě se bude hodit.";
        }
        ukoncena = true;
        return """
                Odšroubuješ lahev a vypiješ absint na ex.
                Pokoj se začne houpat a před očima ti tančí zelená víla.
                Na zkoušku se už nedostaneš, usneš na podlaze. KONEC (špatný konec).""";
    }

    private String daruj(String argument) {
        String[] casti = rozdelPredmetACil(argument);
        if (casti.length != 2) {
            return "Použití: daj <předmět> <postava>";
        }
        PredmetId predmet = najdiPredmet(casti[0]);
        if (predmet == PredmetId.BATOH && neseBatoh()) {
            return "Batoh si necháš, máš v něm inventář.";
        }
        return postavy.daruj(lokalita, najdiPostavu(casti[1]), predmet, dostupnyInventar());
    }

    private String uloz(String nazev) {
        if (!nazev.matches("[a-z0-9_-]+")) {
            return "Použití: uloz <název> (jen písmena bez diakritiky, číslice, - a _)";
        }
        try {
            ulozDoSouboru(SLOZKA_ULOZENI.resolve(nazev + ".txt"));
            return "Hra uložena jako " + nazev + ".";
        } catch (IOException e) {
            return "Hru se nepodařilo uložit: " + e.getMessage();
        }
    }

    private String nahraj(String nazev) {
        Path soubor = SLOZKA_ULOZENI.resolve(nazev + ".txt");
        if (!nazev.matches("[a-z0-9_-]+") || !Files.exists(soubor)) {
            return "Uložená hra neexistuje.";
        }
        try {
            nactiZeSouboru(soubor);
            return "Hra načtena." + System.lineSeparator() + popisLokality();
        } catch (IOException | IllegalArgumentException e) {
            return "Uloženou hru se nepodařilo načíst.";
        }
    }

    public void ulozDoSouboru(Path soubor) throws IOException {
        if (soubor.getParent() != null) {
            Files.createDirectories(soubor.getParent());
        }
        List<String> radky = List.of(
                "lokalita=" + lokalita.name(),
                "inventar=" + inventar.stream().map(Enum::name).collect(Collectors.joining(",")),
                "umisteni=" + umisteniPredmetu.entrySet().stream()
                        .map(e -> e.getKey().name() + ":" + e.getValue().name())
                        .collect(Collectors.joining(",")),
                "odemcene=" + odemcenePruchody.stream().map(Enum::name).collect(Collectors.joining(",")),
                "adamDostalEnergetak=" + postavy.isAdamDostalEnergetak(),
                "lahevPlna=" + lahevPlna,
                "kytkaZalita=" + kytkaZalita,
                "snedlPizzu=" + snedlPizzu,
                "inventarVBatohu=true");
        Files.write(soubor, radky, StandardCharsets.UTF_8);
    }

    public void nactiZeSouboru(Path soubor) throws IOException {
        Map<String, String> hodnoty = new HashMap<>();
        for (String radek : Files.readAllLines(soubor, StandardCharsets.UTF_8)) {
            String[] casti = radek.split("=", 2);
            if (casti.length == 2) {
                hodnoty.put(casti[0].strip(), casti[1].strip());
            }
        }
        if (!hodnoty.containsKey("lokalita") || !hodnoty.containsKey("adamDostalEnergetak")) {
            throw new IllegalArgumentException("V uložené hře chybí údaje.");
        }

        LokalitaId novaLokalita = LokalitaId.valueOf(hodnoty.get("lokalita"));
        List<PredmetId> novyInventar = rozdelSeznam(hodnoty.get("inventar")).stream()
                .map(PredmetId::valueOf)
                .collect(Collectors.toCollection(ArrayList::new));
        Map<PredmetId, LokalitaId> noveUmisteni = new EnumMap<>(PredmetId.class);
        for (String dvojice : rozdelSeznam(hodnoty.get("umisteni"))) {
            String[] casti = dvojice.split(":", 2);
            if (casti.length != 2) {
                throw new IllegalArgumentException("Špatné umístění předmětu: " + dvojice);
            }
            noveUmisteni.put(PredmetId.valueOf(casti[0]), LokalitaId.valueOf(casti[1]));
        }
        List<PruchodId> noveOdemcene = rozdelSeznam(hodnoty.get("odemcene")).stream()
                .map(PruchodId::valueOf)
                .toList();
        boolean adamDostalEnergetak = Boolean.parseBoolean(hodnoty.get("adamDostalEnergetak"));
        boolean novaLahevPlna = Boolean.parseBoolean(hodnoty.getOrDefault("lahevPlna", "true"));
        boolean novaKytkaZalita = Boolean.parseBoolean(hodnoty.getOrDefault("kytkaZalita", "false"));
        if (!hodnoty.containsKey("lahevPlna")) {
            VYCHOZI_UMISTENI_DOPLNKU.forEach((predmet, misto) -> {
                if (!novyInventar.contains(predmet)) {
                    noveUmisteni.putIfAbsent(predmet, misto);
                }
            });
        }
        if (!hodnoty.containsKey("inventarVBatohu") && !novyInventar.isEmpty()) {
            noveUmisteni.remove(PredmetId.BATOH);
        }
        novyInventar.remove(PredmetId.BATOH);
        boolean novySnedlPizzu = hodnoty.containsKey("snedlPizzu")
                ? Boolean.parseBoolean(hodnoty.get("snedlPizzu"))
                : !novyInventar.contains(PredmetId.PIZZA) && !noveUmisteni.containsKey(PredmetId.PIZZA);

        lokalita = novaLokalita;
        inventar.clear();
        inventar.addAll(novyInventar);
        umisteniPredmetu.clear();
        umisteniPredmetu.putAll(noveUmisteni);
        odemcenePruchody.clear();
        odemcenePruchody.addAll(noveOdemcene);
        postavy.obnovStav(adamDostalEnergetak);
        lahevPlna = novaLahevPlna;
        kytkaZalita = novaKytkaZalita;
        snedlPizzu = novySnedlPizzu;
    }

    // odznaky se počítají ze stavu hry, zvlášť se neukládají
    public List<OdznakId> getZiskaneOdznaky() {
        List<OdznakId> odznaky = new ArrayList<>();
        if (kytkaZalita) {
            odznaky.add(OdznakId.EKOLOG);
        }
        if (lokalita == LokalitaId.MIMOBUDOVU && maUSebe(PredmetId.ABSINT)) {   // venku s absintem = nevypil ho
            odznaky.add(OdznakId.ZELENA_VILA);
        }
        if (snedlPizzu) {
            odznaky.add(OdznakId.OTESANEK);
        }
        return odznaky;
    }

    public String vyhodnoceni() {
        List<OdznakId> odznaky = getZiskaneOdznaky();
        StringJoiner vypis = new StringJoiner(System.lineSeparator());
        vypis.add("VYHODNOCENÍ HRY");
        vypis.add("Získané odznaky: " + odznaky.size() + "/" + OdznakId.values().length);
        if (odznaky.isEmpty()) {
            vypis.add("Tentokrát žádný. Zkus hru projít znovu a víc prozkoumávat.");
        }
        odznaky.forEach(o -> vypis.add("- " + o.getZobrazovanyNazev() + ": " + o.getPopis()));
        return vypis.toString();
    }

    private static List<String> rozdelSeznam(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(","))
                .map(String::strip)
                .filter(polozka -> !polozka.isEmpty())
                .toList();
    }

    private PostavaId najdiPostavu(String jmeno) {
        PostavaId postava = PostavaId.zTextu(jmeno);
        return postava != null && postavyVeHre.contains(postava) ? postava : null;
    }

    private PruchodId najdiObjektVLokalite(String nazev) {
        String cisty = switch (nazev) {
            case "dvere na chodbu", "chodba", "pokoj", "pokoj 315" -> "dvere";
            default -> nazev;
        };
        PruchodId pruchod = PruchodId.zTextu(cisty);
        if (pruchod == null) {
            return null;
        }
        boolean jeULokality = pruchod.getOdkud() == lokalita
                || (pruchod == PruchodId.DVERE && lokalita == LokalitaId.CHODBA);
        return jeULokality ? pruchod : null;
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
