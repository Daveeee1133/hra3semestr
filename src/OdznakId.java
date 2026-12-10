public enum OdznakId {
    EKOLOG("ekolog", "Ekolog", "Zalil jsi kytku na chodbě."),
    ZELENA_VILA("zelena vila", "Zelená víla", "Odnesl jsi absint z koleje a ani jsi ho neochutnal."),
    OTESANEK("otesanek", "Otesánek", "Snědl jsi poslední kousek pizzy.");

    private final String prikazovyNazev;
    private final String zobrazovanyNazev;
    private final String popis;

    OdznakId(String prikazovyNazev, String zobrazovanyNazev, String popis) {
        this.prikazovyNazev = prikazovyNazev;
        this.zobrazovanyNazev = zobrazovanyNazev;
        this.popis = popis;
    }

    public String getPrikazovyNazev() { return prikazovyNazev; }
    public String getZobrazovanyNazev() { return zobrazovanyNazev; }
    public String getPopis() { return popis; }
}
