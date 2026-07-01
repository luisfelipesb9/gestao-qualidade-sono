# Gestão de Qualidade do Sono

Aplicação web Java EE (Jakarta EE 10) para registrar e acompanhar a qualidade do sono.
O usuário cadastra *tags* (categorias) e registros de sono informando os horários de dormir
e acordar; a **duração em horas é calculada automaticamente** pela própria entidade. A lista de
registros pode ser filtrada por *tag* e por qualidade, e cada registro pode ser editado ou excluído.

**Stack:** Java 21 · Jakarta EE 10 · Jakarta Faces 4 (JSF) · JPA/Hibernate 6.6 · GlassFish 7 ·
H2 (banco em memória) · Maven (empacotamento WAR). Arquitetura **MVC** em três camadas
(model / dao / controller).

## Estrutura de diretórios (`src`)

```
src/main
├── java/br/com/gestaosono
│   ├── config/      DataSeeder.java          (seed automático ao subir)
│   ├── controller/  RegistroSonoBean.java    (managed beans CDI)
│   │                TagBean.java
│   ├── dao/         JPAUtil.java             (EntityManager + transações)
│   │                RegistroSonoDAO.java
│   │                TagDAO.java
│   └── model/       QualidadeSono.java       (enum)
│                    RegistroSono.java        (calcula a duração via @PrePersist/@PreUpdate)
│                    Tag.java
├── resources/META-INF
│   └── persistence.xml                       (unidade gestaosonoPU, H2/RESOURCE_LOCAL)
└── webapp
    ├── WEB-INF/     template.xhtml, faces-config.xml, web.xml,
    │                beans.xml, glassfish-web.xml
    ├── resources/css/style.css
    ├── index.xhtml
    ├── registros.xhtml                        (lista + filtros)
    ├── registro-form.xhtml                    (cadastro/edição)
    └── tags.xhtml                             (gerenciamento de tags)
```

## Build e execução (resumo)

```bash
cd ~/gestao-qualidade-sono
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn clean package
# gera target/gestaosono.war — faça o deploy no GlassFish 7
# e acesse http://localhost:8080/gestaosono/
```

Os passos completos (instalação do JDK 21, do GlassFish 7, configuração do `AS_JAVA`, deploy e
*troubleshooting*) estão detalhados no **[SETUP.md](SETUP.md)**.

## Como usar a aplicação

1. **Cadastrar uma *tag*.** Na tela de *tags*, informe um nome (ex.: "Dia útil", "Fim de semana")
   e salve. As *tags* servem para categorizar e filtrar os registros.
2. **Criar um registro de sono.** No formulário de registro, informe a **data/hora de dormir** e a
   **data/hora de acordar**, escolha a **qualidade** (Péssima, Ruim, Regular, Boa ou Ótima),
   associe uma *tag* e, opcionalmente, preencha as observações. A **duração em horas é calculada
   automaticamente** a partir dos dois horários — você não digita esse valor.
3. **Filtrar a lista.** Na lista de registros, filtre por *tag* e/ou por qualidade para encontrar
   rapidamente os registros desejados; use "Limpar filtros" para voltar à lista completa.
4. **Editar.** Abra um registro existente, ajuste os campos e salve; a duração é recalculada com
   base nos novos horários.
5. **Excluir.** Remova um registro de sono pela lista. Uma *tag* só pode ser excluída se **não
   estiver em uso** por nenhum registro — caso contrário, a exclusão é bloqueada com uma mensagem.

> **Observação:** o banco H2 é em memória e **perde todos os dados a cada reinício** do servidor;
> ao subir novamente, o *seed* automático repopula dados de exemplo quando a base está vazia.

## Segurança

- **SQL Injection:** protegido — todo acesso a dados usa JPA/Hibernate com consultas
  parametrizadas (`setParameter`), sem concatenação de entrada do usuário em queries.
- **XSS:** protegido — a renderização usa `<h:outputText>`, que faz *escape* de HTML por padrão.
- **CSRF:** os formulários JSF incluem token de *view state* por padrão.
- **Rate limiting:** um filtro (`RateLimitFilter`) limita requisições por IP para conter abuso.
- **Security headers:** um filtro (`SecurityHeadersFilter`) define `X-Content-Type-Options`,
  `X-Frame-Options`, `Referrer-Policy` e `Content-Security-Policy`.
- **Autenticação/autorização:** não implementadas de propósito — é uma aplicação de uso pessoal,
  single-user, sem multi-tenancy. Como consequência, o carregamento de um registro por `id` na
  URL (`RegistroSonoBean.carregar`) não faz checagem de "dono", mas isso não constitui um IDOR
  explorável hoje, já que não existe o conceito de usuário/dono de registro. Caso a aplicação
  evolua para multiusuário, essa checagem precisará ser adicionada.
