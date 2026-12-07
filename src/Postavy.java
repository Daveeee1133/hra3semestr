import java.util.List;

public class Postavy {
    private boolean adamDostalEnergetak;

    public boolean isAdamDostalEnergetak() { return adamDostalEnergetak; }

    public void obnovStav(boolean adamDostalEnergetak) {
        this.adamDostalEnergetak = adamDostalEnergetak;
    }

    public String hovor(LokalitaId lokalita, PostavaId postava, List<PredmetId> inventar) {
        if (postava == null || postava.getLokalita() != lokalita) {
            return "Nikdo takový tu není.";
        }

        boolean druhaReplika = switch (postava) {
            case ADAM -> adamDostalEnergetak;
            case VRATNA -> inventar.contains(PredmetId.KOLEJNI_KARTA);
        };
        String replika = druhaReplika ? postava.getDruhaReplika() : postava.getZakladniReplika();
        return postava.getZobrazovanyNazev() + ": „" + replika + "“";
    }

    public String daruj(LokalitaId lokalita, PostavaId postava, PredmetId predmet, List<PredmetId> inventar) {
        if (postava == null || postava.getLokalita() != lokalita) {
            return "Nikdo takový tu není.";
        }
        if (predmet == null || !inventar.contains(predmet)) {
            return "Nic takového u sebe nemáš.";
        }
        if (postava != PostavaId.ADAM || adamDostalEnergetak || predmet != postava.getPozadovanyPredmet()) {
            return "Tohle nechci.";
        }

        inventar.remove(predmet);
        inventar.add(postava.getOdmena());
        adamDostalEnergetak = true;
        return "Adam si vzal energeťák. Dostal jsi kolejní kartu.";
    }
}
