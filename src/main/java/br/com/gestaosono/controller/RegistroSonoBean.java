package br.com.gestaosono.controller;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.gestaosono.dao.RegistroSonoDAO;
import br.com.gestaosono.dao.TagDAO;
import br.com.gestaosono.model.QualidadeSono;
import br.com.gestaosono.model.RegistroSono;
import br.com.gestaosono.model.ResumoSono;
import br.com.gestaosono.model.Tag;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

@Named
@ViewScoped
public class RegistroSonoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMATO_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private transient RegistroSonoDAO dao = new RegistroSonoDAO();
    private transient TagDAO tagDAO = new TagDAO();

    private List<RegistroSono> registros;
    private RegistroSono registro;

    // Tags em cache: carregadas uma vez no init() para evitar consultas a cada chamada do getter.
    private List<Tag> tags;

    // Qualidades em cache: evita chamar values() (que cria um novo array) a cada invocação do getter.
    private QualidadeSono[] qualidades;

    private Long id;
    private Long tagIdSelecionado;

    private Long filtroTagId;
    private QualidadeSono filtroQualidade;

    @PostConstruct
    public void init() {
        registro = new RegistroSono();
        registros = dao.listarFiltrado(null, null);
        tags = tagDAO.listar();
        qualidades = QualidadeSono.values();
    }

    public void filtrar() {
        registros = dao.listarFiltrado(filtroTagId, filtroQualidade);
    }

    public void limparFiltros() {
        filtroTagId = null;
        filtroQualidade = null;
        registros = dao.listarFiltrado(null, null);
    }

    public void carregar() {
        if (id != null) {
            registro = dao.buscar(id);
            if (registro == null) {
                // id inexistente na URL: evita NullPointerException e exibe formulário em branco
                registro = new RegistroSono();
            } else {
                tagIdSelecionado = (registro.getTag() != null) ? registro.getTag().getId() : null;
            }
        } else {
            registro = new RegistroSono();
        }
    }

    public String salvar() {
        FacesContext context = FacesContext.getCurrentInstance();

        if (registro.getDataHoraDormir() == null || registro.getDataHoraAcordar() == null) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Informe o horário de dormir e de acordar.", null));
            return null;
        }

        LocalDateTime dormir = registro.getDataHoraDormir();
        LocalDateTime acordar = registro.getDataHoraAcordar();

        if (dormir.isAfter(LocalDateTime.now())) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "A data/hora de dormir não pode estar no futuro.", null));
            return null;
        }

        if (!acordar.isAfter(dormir)) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "A data/hora de acordar deve ser posterior à de dormir.", null));
            return null;
        }

        if (java.time.Duration.between(dormir, acordar).toHours() > 24) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Duração superior a 24h — verifique as datas informadas.", null));
            return null;
        }

        // A duração é calculada pela própria entidade via @PrePersist/@PreUpdate.
        registro.setTag(tagIdSelecionado != null ? tagDAO.buscar(tagIdSelecionado) : null);

        dao.salvar(registro);

        return "registros?faces-redirect=true";
    }

    public void excluir(RegistroSono r) {
        dao.excluir(r.getId());
        registros = dao.listarFiltrado(filtroTagId, filtroQualidade);
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Registro excluído com sucesso.", null));
    }

    public List<Tag> getTags() {
        return tags;
    }

    public QualidadeSono[] getQualidades() {
        return qualidades;
    }

    /** Agora, em formato ISO (yyyy-MM-ddTHH:mm), para o atributo max dos campos de data/hora. */
    public String getMaxDataHora() {
        return LocalDateTime.now().format(FORMATO_ISO);
    }

    public List<RegistroSono> getRegistros() {
        return registros;
    }

    /**
     * Computa o resumo estatístico a partir da lista atual de registros.
     * Recalculado a cada chamada porque os filtros alteram a lista.
     */
    public ResumoSono getResumo() {
        int totalNoites = (registros != null) ? registros.size() : 0;

        double somaHoras = 0.0;
        int comDuracao = 0;
        Double maior = null;
        Double menor = null;

        // Contagem de qualidades para apurar a moda (predominante), ignorando null.
        Map<QualidadeSono, Integer> contagem = new EnumMap<>(QualidadeSono.class);

        if (registros != null) {
            for (RegistroSono r : registros) {
                Double duracao = r.getDuracaoHoras();
                if (duracao != null) {
                    somaHoras += duracao;
                    comDuracao++;
                    if (maior == null || duracao > maior) {
                        maior = duracao;
                    }
                    if (menor == null || duracao < menor) {
                        menor = duracao;
                    }
                }

                QualidadeSono qualidade = r.getQualidade();
                if (qualidade != null) {
                    contagem.merge(qualidade, 1, Integer::sum);
                }
            }
        }

        double mediaHoras = (comDuracao > 0) ? somaHoras / comDuracao : 0.0;

        // Desempate determinístico: o EnumMap itera em ordem de ordinal (PESSIMA -> OTIMA);
        // com ">=" a última empatada vence, logo, em empate prevalece a melhor qualidade.
        QualidadeSono predominante = null;
        int maiorContagem = 0;
        for (Map.Entry<QualidadeSono, Integer> entrada : contagem.entrySet()) {
            if (entrada.getValue() >= maiorContagem) {
                maiorContagem = entrada.getValue();
                predominante = entrada.getKey();
            }
        }

        return new ResumoSono(totalNoites, mediaHoras, predominante, maior, menor);
    }

    public RegistroSono getRegistro() {
        return registro;
    }

    public void setRegistro(RegistroSono registro) {
        this.registro = registro;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTagIdSelecionado() {
        return tagIdSelecionado;
    }

    public void setTagIdSelecionado(Long tagIdSelecionado) {
        this.tagIdSelecionado = tagIdSelecionado;
    }

    public Long getFiltroTagId() {
        return filtroTagId;
    }

    public void setFiltroTagId(Long filtroTagId) {
        this.filtroTagId = filtroTagId;
    }

    public QualidadeSono getFiltroQualidade() {
        return filtroQualidade;
    }

    public void setFiltroQualidade(QualidadeSono filtroQualidade) {
        this.filtroQualidade = filtroQualidade;
    }
}
