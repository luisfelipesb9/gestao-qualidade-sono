package br.com.gestaosono.model;

public enum QualidadeSono {

    PESSIMA("Péssima", "selo selo-pessima"),
    RUIM("Ruim", "selo selo-ruim"),
    REGULAR("Regular", "selo selo-regular"),
    BOA("Boa", "selo selo-boa"),
    OTIMA("Ótima", "selo selo-otima");

    private final String label;
    private final String seloClass;

    QualidadeSono(String label, String seloClass) {
        this.label = label;
        this.seloClass = seloClass;
    }

    public String getLabel() {
        return label;
    }

    public String getSeloClass() {
        return seloClass;
    }
}
