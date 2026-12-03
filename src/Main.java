import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args) {

        System.out.println(LokalitaId.zTextu("Vrátnice"));
        System.out.println(LokalitaId.zTextu("blabla"));

        try {
            List<LokalitaId> lokality = LokalitaId.nactiZeSouboru(Path.of("src/lokality.txt"));
            System.out.println("Načteno: " + lokality);

            LokalitaId.ulozDoSouboru(Path.of("vystup.txt"), lokality);
            System.out.println("Uloženo do vystup.txt");

        } catch (IOException e) {
            System.out.println("Chyba se souborem: " + e.getMessage());
        }
    }
}
