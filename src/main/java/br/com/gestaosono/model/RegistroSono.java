package br.com.gestaosono.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "registro_sono")
public class RegistroSono {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime dataHoraDormir;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime dataHoraAcordar;

    private Double duracaoHoras;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QualidadeSono qualidade;

    @Size(max = 1000)
    @Column(length = 1000)
    private String observacoes;

    @ManyToOne
    @JoinColumn(name = "tag_id")
    private Tag tag;

    public RegistroSono() {
    }

    @PrePersist
    @PreUpdate
    private void calcularDuracao() {
        if (dataHoraDormir != null && dataHoraAcordar != null) {
            this.duracaoHoras = Math.round(Duration.between(dataHoraDormir, dataHoraAcordar).toMinutes() / 60.0 * 100.0) / 100.0;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getDataHoraDormir() {
        return dataHoraDormir;
    }

    public void setDataHoraDormir(LocalDateTime dataHoraDormir) {
        this.dataHoraDormir = dataHoraDormir;
    }

    public LocalDateTime getDataHoraAcordar() {
        return dataHoraAcordar;
    }

    public void setDataHoraAcordar(LocalDateTime dataHoraAcordar) {
        this.dataHoraAcordar = dataHoraAcordar;
    }

    public Double getDuracaoHoras() {
        return duracaoHoras;
    }

    public void setDuracaoHoras(Double duracaoHoras) {
        this.duracaoHoras = duracaoHoras;
    }

    // Faixa unica derivada da duracao para nao divergir entre label e classe CSS.
    private FaixaDuracao getFaixaDuracao() {
        if (duracaoHoras == null) {
            return null;
        }
        if (duracaoHoras < 7.0) {
            return FaixaDuracao.CURTO;
        }
        if (duracaoHoras <= 9.0) {
            return FaixaDuracao.IDEAL;
        }
        return FaixaDuracao.LONGO;
    }

    public String getFaixaDuracaoLabel() {
        FaixaDuracao faixa = getFaixaDuracao();
        return faixa == null ? null : faixa.getLabel();
    }

    public String getFaixaDuracaoClass() {
        FaixaDuracao faixa = getFaixaDuracao();
        return faixa == null ? null : faixa.getSeloClass();
    }

    private enum FaixaDuracao {

        CURTO("Insuficiente", "selo selo-curto"),
        IDEAL("Ideal", "selo selo-ideal"),
        LONGO("Longo", "selo selo-longo");

        private final String label;
        private final String seloClass;

        FaixaDuracao(String label, String seloClass) {
            this.label = label;
            this.seloClass = seloClass;
        }

        String getLabel() {
            return label;
        }

        String getSeloClass() {
            return seloClass;
        }
    }

    public QualidadeSono getQualidade() {
        return qualidade;
    }

    public void setQualidade(QualidadeSono qualidade) {
        this.qualidade = qualidade;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public Tag getTag() {
        return tag;
    }

    public void setTag(Tag tag) {
        this.tag = tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RegistroSono other = (RegistroSono) o;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
