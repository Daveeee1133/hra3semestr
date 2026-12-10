import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final String CIL_CHODBA = "Najdi způsob, jak se dostat na chodbu.";
    private static final String CIL_VEN = "Najdi způsob, jak se dostat ven.";

    public static void main(String[] args) {
        List<PostavaId> postavy;
        List<LokalitaId> lokality;
        Map<PredmetId, LokalitaId> predmety;
        try {
            postavy = PostavaId.nactiZeSouboru(Path.of("src/postavy.txt"));
            lokality = LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt"));
            predmety = PredmetId.nactiUmisteniZeSouboru(Path.of("src/predmety.txt"));
        } catch (IOException e) {
            System.out.println("Chyba se souborem: " + e.getMessage());
            return;
        }

        HraSCili hra = new HraSCili(postavy, lokality, predmety);
        System.out.println("""
                ÚTĚK Z KOLEJE

                Budík už dávno dozvonil. Probudíš se na koleji v pokoji 315.
                Za hodinu ti ve škole začíná zkouška, jenže spolubydlící tě omylem zamkl. Nemáš u sebe ani telefon,
                ale i tak si poradíš. 

                Pro seznam příkazů napiš pomoc.
                """);
        System.out.println("Aktuální cíl: " + CIL_CHODBA);
        System.out.println();
        System.out.println(hra.popisLokality());

        try (Scanner vstup = new Scanner(System.in)) {
            while (!hra.isUkoncena()) {
                System.out.print("> ");
                if (!vstup.hasNextLine()) {
                    break;
                }
                hra.vypisTah(vstup.nextLine());
            }
        }
        if (hra.isUkoncena()) {
            System.out.println();
            System.out.println(hra.vyhodnoceni());
        }
    }

    private static class HraSCili extends Hra {
        private static final String ZAZNAM_CHODBY = "bylNaChodbe=";

        private boolean bylNaChodbe;

        HraSCili(List<PostavaId> postavy, List<LokalitaId> lokality, Map<PredmetId, LokalitaId> predmety) {
            super(postavy, lokality, predmety);
        }

        void vypisTah(String prikaz) {
            String odpoved = zpracujPrikaz(prikaz);
            if (odpoved.isEmpty()) {
                return;
            }
            System.out.println(odpoved);

            switch (odpoved) {
                case "Sebral jsi klíč." -> System.out.println("Splněno: Našel jsi klíč.");
                case "Odemkl jsi dveře." -> System.out.println("Splněno: Odemkl jsi dveře pokoje.");
                case "Adam si vzal energeťák. Dostal jsi kolejní kartu." ->
                        System.out.println("Splněno: Získal jsi kolejní kartu.");
                default -> vypisZmenuCile(odpoved);
            }
        }

        private void vypisZmenuCile(String odpoved) {
            if (odpoved.startsWith("Hra načtena." + System.lineSeparator())) {
                System.out.println("Aktuální cíl: " + (bylNaChodbe ? CIL_VEN : CIL_CHODBA));
            } else if (!bylNaChodbe && odpoved.startsWith("CHODBA" + System.lineSeparator())) {
                bylNaChodbe = true;
                System.out.println("Splněno: Dostal ses na chodbu.");
                System.out.println("Další cíl: " + CIL_VEN);
            } else if (isUkoncena() && odpoved.endsWith("VÝHRA!")) {
                System.out.println("Splněno: Dostal ses z koleje.");
            }
        }

        @Override
        public void ulozDoSouboru(Path soubor) throws IOException {
            super.ulozDoSouboru(soubor);
            Files.write(soubor, List.of(ZAZNAM_CHODBY + bylNaChodbe),
                    StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        }

        @Override
        public void nactiZeSouboru(Path soubor) throws IOException {
            List<String> radky = Files.readAllLines(soubor, StandardCharsets.UTF_8);
            super.nactiZeSouboru(soubor);
            String popis = popisLokality();
            boolean jeZaPokojem = !popis.startsWith("POKOJ 315") && !popis.startsWith("KOUPELNA");
            bylNaChodbe = radky.stream()
                    .filter(radek -> radek.startsWith(ZAZNAM_CHODBY))
                    .map(radek -> Boolean.parseBoolean(radek.substring(ZAZNAM_CHODBY.length())))
                    .findFirst()
                    .orElse(jeZaPokojem || radky.contains("adamDostalEnergetak=true"));
        }
    }
}