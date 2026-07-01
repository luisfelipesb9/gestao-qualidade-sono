package br.com.gestaosono.model;

/**
 * Resumo estatístico imutável de uma lista de registros de sono.
 *
 * Classe JavaBean comum (não record): o EL do JSF só reconhece accessors
 * no padrão getXxx(), portanto os valores são expostos via getters.
 */
public class ResumoSono {

    private final int totalNoites;
    private final double mediaHoras;
    private final QualidadeSono qualidadePredominante;
    private final Double maiorDuracao;
    private final Double menorDuracao;

    public ResumoSono(int totalNoites, double mediaHoras, QualidadeSono qualidadePredominante,
            Double maiorDuracao, Double menorDuracao) {
        this.totalNoites = totalNoites;
        this.mediaHoras = mediaHoras;
        this.qualidadePredominante = qualidadePredominante;
        this.maiorDuracao = maiorDuracao;
        this.menorDuracao = menorDuracao;
    }

    public int getTotalNoites() {
        return totalNoites;
    }

    public double getMediaHoras() {
        return mediaHoras;
    }

    public QualidadeSono getQualidadePredominante() {
        return qualidadePredominante;
    }

    public Double getMaiorDuracao() {
        return maiorDuracao;
    }

    public Double getMenorDuracao() {
        return menorDuracao;
    }

    public boolean isMediaAbaixoRecomendado() {
        return totalNoites > 0 && mediaHoras < 7.0;
    }
}
