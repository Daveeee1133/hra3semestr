import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        List<PostavaId> postavy;
        try {
            postavy = PostavaId.nactiZeSouboru(Path.of("src/postavy.txt"));
        } catch (IOException e) {
            System.out.println("Chyba se souborem: " + e.getMessage());
            return;
        }

        Hra hra = new Hra(postavy);
        System.out.println("ÚTĚK Z KOLEJE");
        System.out.println("Probudil ses zamčený v pokoji a za hodinu máš zkoušku. Dostaň se ven!");
        System.out.println();
        System.out.println(hra.popisLokality());

        Scanner vstup = new Scanner(System.in);
        while (!hra.isUkoncena()) {
            System.out.print("> ");
            if (!vstup.hasNextLine()) {   // vstup skončil (např. Ctrl+D), hru ukončíme
                break;
            }
            String odpoved = hra.zpracujPrikaz(vstup.nextLine());
            if (!odpoved.isEmpty()) {
                System.out.println(odpoved);
            }
        }
    }
}