package br.com.gestaosono.config;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import br.com.gestaosono.dao.JPAUtil;
import br.com.gestaosono.dao.RegistroSonoDAO;
import br.com.gestaosono.dao.TagDAO;
import br.com.gestaosono.model.QualidadeSono;
import br.com.gestaosono.model.RegistroSono;
import br.com.gestaosono.model.Tag;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DataSeeder implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(DataSeeder.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            TagDAO tagDAO = new TagDAO();
            RegistroSonoDAO registroDAO = new RegistroSonoDAO();

            List<Tag> existentes = tagDAO.listar();
            if (existentes != null && !existentes.isEmpty()) {
                return;
            }

            Tag estresse = new Tag();
            estresse.setNome("Estresse");
            estresse.setDescricao("Noites com nível elevado de estresse ou preocupações.");
            tagDAO.salvar(estresse);

            Tag exercicio = new Tag();
            exercicio.setNome("Exercício");
            exercicio.setDescricao("Dias em que houve prática de atividade física.");
            tagDAO.salvar(exercicio);

            Tag normal = new Tag();
            normal.setNome("Normal");
            normal.setDescricao("Rotina comum, sem fatores relevantes.");
            tagDAO.salvar(normal);

            criarRegistro(registroDAO,
                    LocalDateTime.now().minusDays(2).withHour(23).withMinute(30).withSecond(0).withNano(0),
                    LocalDateTime.now().minusDays(1).withHour(6).withMinute(45).withSecond(0).withNano(0),
                    QualidadeSono.BOA, "Dormi bem após caminhada leve.", exercicio);

            criarRegistro(registroDAO,
                    LocalDateTime.now().minusDays(1).withHour(1).withMinute(15).withSecond(0).withNano(0),
                    LocalDateTime.now().minusDays(1).withHour(5).withMinute(30).withSecond(0).withNano(0),
                    QualidadeSono.RUIM, "Acordei várias vezes durante a noite.", estresse);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Falha ao popular dados iniciais.", e);
        }
    }

    private void criarRegistro(RegistroSonoDAO dao, LocalDateTime dormir, LocalDateTime acordar,
                               QualidadeSono qualidade, String observacoes, Tag tag) {
        RegistroSono r = new RegistroSono();
        r.setDataHoraDormir(dormir);
        r.setDataHoraAcordar(acordar);
        // A duração é calculada pela própria entidade via @PrePersist/@PreUpdate ao persistir.
        r.setQualidade(qualidade);
        r.setObservacoes(observacoes);
        r.setTag(tag);
        dao.salvar(r);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        JPAUtil.close();
    }
}
