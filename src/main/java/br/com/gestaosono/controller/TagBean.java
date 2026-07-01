package br.com.gestaosono.controller;

import java.io.Serializable;
import java.util.List;

import br.com.gestaosono.dao.RegistroSonoDAO;
import br.com.gestaosono.dao.TagDAO;
import br.com.gestaosono.model.Tag;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

@Named
@ViewScoped
public class TagBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private transient TagDAO tagDAO = new TagDAO();
    private transient RegistroSonoDAO registroDAO = new RegistroSonoDAO();

    private List<Tag> tags;
    private Tag tag;

    @PostConstruct
    public void init() {
        tags = tagDAO.listar();
        tag = new Tag();
    }

    public void novo() {
        tag = new Tag();
    }

    public void editar(Tag t) {
        tag = tagDAO.buscar(t.getId());
    }

    public void salvar() {
        FacesContext context = FacesContext.getCurrentInstance();
        try {
            tagDAO.salvar(tag);
        } catch (RuntimeException e) {
            // Ex.: nome duplicado viola a constraint unique. Mantém o formulário preenchido.
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Já existe uma tag com esse nome.", null));
            return;
        }
        tags = tagDAO.listar();
        tag = new Tag();
        context.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Tag salva com sucesso.", null));
    }

    public void excluir(Tag t) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (registroDAO.existemPorTag(t.getId())) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Não é possível excluir: existem registros usando esta tag.", null));
            return;
        }
        tagDAO.excluir(t.getId());
        tags = tagDAO.listar();
        context.addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Tag excluída com sucesso.", null));
    }

    public List<Tag> getTags() {
        return tags;
    }

    public Tag getTag() {
        return tag;
    }

    public void setTag(Tag tag) {
        this.tag = tag;
    }
}
