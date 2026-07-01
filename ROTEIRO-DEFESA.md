# Roteiro de Defesa Oral — Gestão de Qualidade do Sono

Guia de preparação para a apresentação do trabalho. Para **cada parte** do projeto:
o que o professor quer ouvir, as decisões que você precisa justificar, os conceitos que
precisa dominar, as perguntas prováveis (com a resposta esperada) e as **frases que derrubam
a nota** (red flags). No fim, a bateria de **perguntas difíceis** que separam um 10 de um 8.

> Ordem sugerida de apresentação: (1) Visão geral/MVC → (2) Model → (3) DAO → (4) Controller →
> (5) View → (6) Funcionalidades em execução (demo) → (7) Configuração/build → (8) Deploy/runtime.

---

## Parte 1 — Visão geral e arquitetura MVC

**Abertura:** "É um CRUD web em Jakarta EE 10 onde o usuário cadastra *tags* e registros de sono
(horários de dormir e acordar), e a duração em horas é calculada automaticamente pela própria
entidade. Organizei em MVC por camadas: `model` (entidades JPA), `dao` (acesso a dados),
`controller` (managed beans que ligam as telas ao banco) e `config` (seed inicial)."

**O que você DEVE explicar**
- O domínio: `Tag` (categoria) e `RegistroSono` (uma noite), com relação **ManyToOne** de registro → tag.
- A responsabilidade de cada camada: model = estado + regra de domínio (cálculo da duração);
  dao = EntityManager/JPQL/transações; controller = recebe ações da tela, valida e orquestra;
  config = bootstrap (`DataSeeder`).
- O **fluxo de uma requisição**: clique no `.xhtml` → `FacesServlet` roda o ciclo de vida JSF e
  resolve a EL `#{registroSonoBean.filtrar}` → método do bean → `dao.listarFiltrado(...)` → JPQL via
  `JPAUtil` → Hibernate traduz para SQL → H2 → a `List` sobe e o JSF renderiza a `h:dataTable`.
- Mapeamento concreto: **View = Facelets (.xhtml)**, **Controller = beans `*Bean`**, **Model = entidades**.
  O `dao` **não é uma letra do MVC** — é o padrão DAO (persistência), abaixo do Model.
- Por que camadas: separação de responsabilidades, baixo acoplamento, manutenção (trocar banco/tela
  sem reescrever regra).

**Decisões a justificar**
- *Separar em model/dao/controller* → responsabilidade única; o bean não conhece SQL, o DAO não conhece JSF.
- *Tratar `dao` como camada própria fora do MVC* → MVC tem 3 papéis; DAO é padrão de persistência.
- *Cálculo da duração na entidade (`@PrePersist/@PreUpdate`)* → é regra de domínio; fica sempre consistente.
- *`JPAUtil` centralizar EMF + transações com RESOURCE_LOCAL* → DRY e zero configuração de datasource.

**Conceitos que preciso ver que você domina:** MVC e seu mapeamento no JSF; o DAO como camada extra;
`FacesServlet` como front controller; CDI (`@Named` expõe o bean à EL, `@ViewScoped` é o ciclo de vida);
Expression Language como ponte view↔controller; JPA/Hibernate como ORM (entidade→tabela, JPQL→SQL).

**Perguntas prováveis**
- *"O que é View, Controller e Model aqui, e onde entra o `dao`?"* → View = .xhtml; Controller = `RegistroSonoBean`/`TagBean`; Model = `Tag`/`RegistroSono`; `dao` = camada de acesso a dados abaixo do Model.
- *"Descreva o caminho do clique em 'Filtrar' até o banco e de volta."* → POST → FacesServlet → EL → `filtrar()` → `dao.listarFiltrado` → EntityManager/JPQL → Hibernate→SQL→H2 → lista → re-render da dataTable.
- *"Por que separar dao e controller?"* → responsabilidade única, testabilidade, trocar persistência sem mexer na tela.

**Red flags (não diga)**
- "O DAO é o Controller do MVC" / "MVC tem 4 camadas porque tem 4 pastas".
- "A página `.xhtml` chama o bean diretamente" (ignora o FacesServlet e o ciclo de vida).
- "A duração é calculada no bean / em JavaScript" (está na entidade).
- "O DAO escreve SQL direto" (escreve **JPQL**; o Hibernate gera o SQL).
- "O H2 salva em disco / os dados persistem entre reinícios" (é in-memory volátil; por isso o seed).
- "É RESOURCE_LOCAL mas o GlassFish gerencia as transações por JTA" (quem gerencia é o `JPAUtil`).

---

## Parte 2 — Configuração, build e empacotamento

**Abertura:** "Maven com packaging WAR, Java 21, descritores mínimos. O GlassFish fornece a plataforma
Jakarta EE em runtime; eu empacoto só o que o servidor **não** oferece: Hibernate e o driver H2."

**O que você DEVE explicar**
- **WAR** (e não JAR): app web roda dentro de um container; o WAR tem `WEB-INF/classes`, `WEB-INF/lib` e os `.xhtml`.
- **provided vs compile**: `jakartaee-web-api` é `provided` (a API já vem no GlassFish; entra na compilação,
  **não** no WAR); `hibernate-core` e `h2` são `compile` (o servidor não traz, vão para `WEB-INF/lib`).
  Prova concreta: abrir `WEB-INF/lib` do WAR e mostrar hibernate/h2/byte-buddy lá, e o web-api **ausente**.
- **Exclusões** de `jakarta.persistence-api`/`jakarta.transaction-api` do hibernate-core → senão as mesmas
  classes viriam de dois lugares (servidor + WAR) = conflito.
- `FacesServlet` no `web.xml` (front controller, mapeado em `*.xhtml`, `load-on-startup=1`).
- `PROJECT_STAGE=Development` (mensagens detalhadas; produção seria `Production`).
- `beans.xml` com `bean-discovery-mode="annotated"` (liga o CDI; só classes anotadas viram beans).
- `faces-config.xml` quase vazio (navegação implícita + CDI registram tudo).
- `maven.compiler.release=21` (valida o código contra a API do JDK alvo).

**Decisões a justificar** — `war`; `web-api` provided; hibernate/h2 compile; exclusões (API ≠ implementação);
FacesServlet `*.xhtml`; `annotated`; faces-config mínimo; `release=21` + plugin com versão fixa (build reproduzível).

**Conceitos:** dependência de compilação vs runtime e o que o escopo Maven coloca no WAR; modelo de plataforma
Jakarta EE (container fornece as APIs); CDI e bean-defining annotations; dependências transitivas e `<exclusions>`;
convenção sobre configuração (descritores mínimos); `PROJECT_STAGE` (perfis de ambiente).

**Perguntas prováveis**
- *"Se trocar `web-api` de provided para compile, o que acontece no deploy?"* → duplica as APIs do servidor → conflito de classloader/versão, ClassCastException, falha no deploy.
- *"Por que o Hibernate vai no WAR e a persistence-api não? As duas não são JPA?"* → persistence-api é a **especificação** (o GlassFish fornece); Hibernate é a **implementação** (não vem no container).
- *"`faces-config` vazio — como o JSF acha o `TagBean` e navega?"* → bean via CDI (`@Named`); navegação **implícita** (o outcome = nome lógico da view).

**Red flags:** "provided = dependência opcional/desnecessária"; "o GlassFish fornece o Hibernate / o H2";
"exclusions servem para deixar o WAR menor"; "WAR roda com `java -jar`"; "`Development` pode ficar em produção".

---

## Parte 3 — Camada Model (entidades JPA)

**Abertura:** "Três classes em `model`: `Tag` e `RegistroSono` são `@Entity` (mapeiam tabelas) e
`QualidadeSono` é um enum de domínio mapeado por coluna. É a partir dessas anotações que o Hibernate gera
o schema, já que estou com `hbm2ddl.auto=create-drop`."

**O que você DEVE explicar**
- `@Entity` + `@Table`, e que o **enum não é entidade** (vira coluna de texto em `registro_sono`).
- `@Id @GeneratedValue(IDENTITY)`; `id` é `Long` (wrapper) **para poder ser null antes do persist**.
- `@ManyToOne @JoinColumn(name="tag_id")`: muitos registros → uma tag; **RegistroSono é o lado dono** (tem a FK);
  relação **unidirecional** (Tag não tem `List<RegistroSono>`); a tag é **opcional** (nullable).
- `@Enumerated(EnumType.STRING)` → grava o **nome** ("BOA"), não o ordinal — robusto a reordenação.
- Enum com `label`/`getLabel()` → separa o valor persistido do rótulo exibido (acentuado: "Péssima", "Ótima").
- **Bean Validation**: `@NotBlank @Size @Column(unique=true,nullable=false)` em `Tag.nome`; `@NotNull` nas datas
  e na qualidade; `@Size(max=1000)` em observações. Diferença entre `@Size` (valida o objeto) e `@Column(length)` (DDL).
- `@PrePersist/@PreUpdate calcularDuracao()`: duração **derivada** de dormir/acordar, antes de inserir e de atualizar.
- `equals/hashCode` só pelo `id` com guard `id != null` — padrão recomendado para entidades JPA.
- Construtor sem-args (exigência do JPA, instanciação por reflexão).

**Decisões a justificar**
- *STRING e não ORDINAL* → ORDINAL grava índice; reordenar/inserir constante corrompe dados históricos silenciosamente.
- *IDENTITY* → auto-incremento do banco, casa com `id` Long null antes do INSERT.
- *Cálculo via callback na entidade* → consistência garantida em qualquer caminho de gravação (form ou seed).
- *ManyToOne unidirecional, FK no registro, tag opcional* → só preciso navegar registro→tag; sem coleção em Tag.
- *equals/hashCode por id com guard* → identidade = PK; sem o guard, duas entidades novas (id null) colidiriam.
- *Bean Validation + constraints de `@Column`* → validação para UX, constraint para integridade no banco.

**Conceitos:** `@Entity` vs POJO/enum-coluna; lado dono vs inverso; cardinalidade ManyToOne; ORDINAL vs STRING;
Bean Validation (camada de objeto) vs DDL (camada de banco); atributo derivado + lifecycle callbacks;
por que `id` é `Long` e por que o construtor vazio; estados da entidade (transient/managed/detached).

**Perguntas prováveis**
- *"Sem `@Enumerated`, qual o default e por que é perigoso em produção?"* → ORDINAL; reordenar o enum muda o significado dos números já gravados → corrupção silenciosa.
- *"Quem é o lado dono e onde fica a FK? Por que não há lista de registros em Tag?"* → dono = RegistroSono; FK `tag_id` em `registro_sono`; unidirecional porque só navego registro→tag.
- *"Por que `@PrePersist` E `@PreUpdate`, e não só um?"* → `@PrePersist` só no INSERT; sem `@PreUpdate` a duração não recalcularia ao editar as datas.
- *"`@NotBlank/@Size` vs `@Column(unique)` — se eu burlar a tela e mandar nome duplicado, o que segura?"* → a constraint UNIQUE no banco (última linha de defesa).

**Red flags:** "QualidadeSono vira uma tabela"; "STRING é melhor porque é mais rápido/ocupa menos"; "a FK fica na
tabela tag"; "é OneToMany/cada registro tem várias tags"; "a tag é obrigatória"; "`@PrePersist` sozinho basta";
"comparo todos os campos no equals"; "id é `long` primitivo"; "o Hibernate usa o construtor cheio".

---

## Parte 4 — Camada DAO / Persistência

**Abertura:** "Camada de acesso a dados: isola JPA/Hibernate do resto. Ofereço aos controllers métodos de alto
nível (listar/buscar/salvar/excluir/filtrar) sem que eles conheçam EntityManager, transação ou JPQL.
Centralizei o ciclo do EntityManager e o controle transacional no `JPAUtil`, e mantenho um DAO por entidade."

**O que você DEVE explicar**
- **EMF vs EM**: o `EntityManagerFactory` é **estático e único** (caro de criar, thread-safe, abre o pool e lê o
  persistence.xml uma vez); o `EntityManager` é **leve, um por operação, NÃO thread-safe**.
- **EntityManager-per-operation**: cada método abre um EM e fecha no `finally` (não vaza conexão).
- **RESOURCE_LOCAL** vs JTA: a aplicação controla begin/commit/rollback via `JPAUtil` — sem datasource JNDI.
- `inTransaction(Consumer<EntityManager>)`: encapsula begin→ação→commit, rollback no catch (guardado por
  `isActive()`) e close no finally. Usado **só nas escritas**; leituras não abrem transação.
- **JPQL com parâmetros nomeados** (`:tagId`) — os valores entram por `setParameter`, nunca concatenados → sem injeção.
- Filtro dinâmico: condições montadas e unidas por `AND`, bind só quando o filtro existe.
- **`LEFT JOIN FETCH r.tag`**: traz a tag na mesma query → resolve **N+1** e **LazyInitializationException**;
  LEFT (e não INNER) porque a tag é opcional.
- **persist vs merge**: persist para entidade nova (`id==null`), merge para detached vinda do form (`id!=null`).
- `existemPorTag` (`SELECT COUNT`) → integridade: bloquear exclusão de tag em uso.

**Decisões a justificar** — EMF estático (custo/thread-safety/pool); EM por operação + close no finally;
RESOURCE_LOCAL (zero config; JTA só p/ transações distribuídas / `@PersistenceContext`); `inTransaction` só nas
escritas; rollback com `isActive()` (não mascarar a exceção real); parâmetros nomeados (anti-injeção);
LEFT JOIN FETCH (N+1/lazy); persist/merge por estado; COUNT por eficiência.

**Conceitos:** EMF vs EM (peso/escopo/thread-safety); contexto de persistência e cache de 1º nível; estados
transient/managed/detached/removed; por que merge para detached; RESOURCE_LOCAL vs JTA; close no finally;
LAZY vs EAGER, N+1 e LazyInitializationException; JOIN FETCH; INNER vs LEFT; `TypedQuery`; COUNT/getSingleResult.

**Perguntas prováveis**
- *"Qual o fetch default de `@ManyToOne`? Então o JOIN FETCH ainda é necessário?"* → EAGER; mas sem JOIN FETCH o EAGER resolveria a tag com query por registro (N+1); JOIN FETCH traz tudo numa consulta (e protege se mudar p/ LAZY).
- *"Por que EMF estático mas um EM novo por método? E se compartilhasse um EM?"* → EM não é thread-safe; compartilhar entre requisições = corrupção de estado, race condition, vazamento do cache de 1º nível.
- *"persist vs merge — o que é uma entidade detached?"* → a do form veio de um EM já fechado (detached); persist erraria; merge copia o estado p/ uma instância gerenciada (UPDATE).
- *"Concatena com StringBuilder e não é injeção?"* → concateno só **fragmentos fixos**; os **valores** entram por `setParameter`.
- *"Por que RESOURCE_LOCAL? Quando seria obrigado a usar JTA?"* → zero config (sem datasource/JTA); JTA p/ transações distribuídas (2+ recursos) ou EM container-managed via `@PersistenceContext`.

**Red flags:** "`@ManyToOne` é LAZY por padrão"; "parâmetro nomeado é só pra organizar"; "persist e merge são iguais";
"o EM também é thread-safe"; "tanto faz INNER ou LEFT JOIN"; "RESOURCE_LOCAL é mais rápido/seguro que JTA";
"leitura também precisa de begin/commit"; "`existemPorTag` traz tudo e conta na memória".

---

## Parte 5 — Camada Controller (Managed Beans / CDI)

**Abertura:** "Os managed beans `RegistroSonoBean` e `TagBean` ligam as telas JSF à persistência. Ambos
`@Named @ViewScoped`, expõem dados e ações à EL e orquestram cada caso de uso do CRUD."

**O que você DEVE explicar**
- `@Named` → registra o bean no CDI com nome derivado (RegistroSonoBean → `#{registroSonoBean}`).
- `@ViewScoped` + `Serializable` → vive enquanto o usuário fica na **mesma view**, sobrevive a postbacks; o estado
  é guardado no view state do JSF (por isso Serializable).
- Por que **não** `@RequestScoped` (perderia filtros/cache a cada postback) nem `@SessionScoped` (vaza estado
  entre abas, gasta memória de sessão).
- `@PostConstruct init()` roda uma vez: inicializa o objeto em branco e carrega as listas (`registros`, `tags`,
  `qualidades`).
- **Ciclo de vida JSF (6 fases)**: Restore View → Apply Request Values → Process Validations → Update Model →
  **Invoke Application** (onde rodam `salvar()`/`filtrar()`) → Render Response. Getters são chamados **várias vezes**.
- **Getters não fazem I/O**: `getTags()`/`getQualidades()` só retornam campos cacheados no `init()` (senão N consultas por render).
- `f:viewParam` + `f:viewAction`: leem `?id=` (GET) e chamam `carregar()` antes de renderizar — é assim que Editar abre preenchido.
- **Post-Redirect-Get**: `salvar()` retorna `"registros?faces-redirect=true"` (HTTP 302 + novo GET) → evita reenvio do form no F5.
- Validação no `salvar()` (regra de negócio multi-campo) + `FacesMessage` + `return null` (permanece na view).
- O bean **não acessa o banco direto** — delega ao DAO; a entidade calcula a duração.

**Decisões a justificar** — `@ViewScoped` (estado de tela com postbacks); Serializable + DAOs `transient`
(view state serializado; DAO sem estado); cache de tags/qualidades no `@PostConstruct`; `f:viewParam/viewAction`
(URL `?id=N` bookmarkable via GET); `faces-redirect=true` (PRG, evita double submit); `return null` no erro
(mantém a view com a mensagem); Tag por `id` no select (evita Converter custom).

**Conceitos:** o que `@Named` expõe vs o que o escopo define; Request vs View vs Session; serialização do view
state (Serializable/transient); `@PostConstruct`; fases JSF e getters chamados N vezes; view params em GET;
Post-Redirect-Get; `null` (fica na view) vs outcome (navega); FacesContext/FacesMessage e `h:message(s)`.

**Perguntas prováveis**
- *"De onde vem o nome `#{registroSonoBean}`?"* → de `@Named` (default = classe com inicial minúscula).
- *"Por que `@ViewScoped` e não `@RequestScoped`/`@SessionScoped`?"* → preserva filtros/cache na view sem recarregar a cada request nem vazar entre abas.
- *"Por que `getTags()` só retorna um campo?"* → getters rodam várias vezes por requisição; consulta no getter = N idas ao banco por render.
- *"O que `faces-redirect=true` resolve?"* → o double-submit do PRG (F5 não reenvia o POST) e corrige a URL.
- *"A validação acordar>dormir poderia ser só Bean Validation?"* → não bem: é regra multi-campo + relógio do servidor; fica no `salvar()` (Invoke Application).

**Red flags:** "`@ViewScoped` mantém o bean por toda a sessão"; "implemento Serializable só por convenção";
"tanto faz consulta no getter ou no `@PostConstruct`"; "`salvar()` roda na fase de validação" (é no Invoke
Application); "retornar `null` é erro"; "a validação de datas é do `@NotNull`"; "o bean acessa o banco / é o Model".

---

## Parte 6 — Camada View (Facelets / JSF)

**Abertura:** "Apresentação em Facelets (view engine padrão do JSF). Todas as telas herdam um template via
`ui:composition`; componentes `h:` geram o HTML e conversores `f:` transformam os tipos Java (LocalDateTime,
enum, Double, id da Tag) em texto e de volta."

**O que você DEVE explicar**
- Facelets (não JSP): XHTML bem-formado, com templating e EL; JSP foi depreciado como view do JSF.
- **Namespaces JSF 4**: `jakarta.faces.html` (h), `.core` (f), `.facelets` (ui), `.passthrough` (a). Mudaram de
  `http://xmlns.jcp.org/jsf/...` por causa da migração **javax → jakarta** (doação do Java EE para a Eclipse Foundation).
- Templating: `template.xhtml` define a estrutura e `ui:insert name="conteudo"`; cada página é um
  `ui:composition template=...` com `ui:define name="conteudo"`. O template fica em `/WEB-INF` (não acessível por URL).
- `h:dataTable` (itera a List, `f:facet header`); `h:selectOneMenu` + `f:selectItems` (Tag por `id` Long, Qualidade
  pelo enum) → conversão pelos **conversores embutidos** (LongConverter, EnumConverter), **sem Converter custom**.
- `f:convertDateTime type="localDateTime"`: pattern `dd/MM/yyyy HH:mm` na tabela; `yyyy-MM-dd'T'HH:mm` no form
  (casa com o input HTML5 `datetime-local` via passthrough `a:type`).
- `f:convertNumber maxFractionDigits="2" locale="pt_BR"` na Duração → vírgula decimal ("7,25 h").
- Navegação: `h:link/h:button` por `outcome` (GET); `salvar()` retorna outcome com `faces-redirect` (POST-redirect-GET).
- Estados vazios: `rendered="#{empty ...}"` mostra "Nenhum registro" e a tabela só renderiza com `#{not empty ...}`.
- Apresentação separada: tudo em `style.css` (`h:outputStylesheet library/name`), XHTML só com `styleClass`.

**Decisões a justificar** — template central em WEB-INF (DRY + proteção); **sem Converter custom** (enum via
EnumConverter; Tag via `id`/LongConverter); passthrough `a:type="datetime-local"` + pattern com `'T'`; render
condicional p/ estado vazio; CSS separado com variáveis; `confirm()` e `a:max` (UX cliente que complementa o servidor).

**Conceitos:** Facelets vs ciclo JSF (o XHTML é só a árvore de componentes; o processamento é no servidor);
origem do prefixo `jakarta.faces.*` (renomeação javax→jakarta, quebra de namespace); conversão e EL (`itemValue` →
`<option>`; Converter reconstrói o tipo no postback); por que o enum funciona sem Converter mas a Tag trafega `id`;
`ui:composition/define/insert`; navegação implícita (GET) vs `faces-redirect` (PRG); `h:messages` global vs
`h:message for=`; `#{empty}` + `rendered` (não é `display:none` — o componente **não** vai para o HTML).

**Perguntas prováveis**
- *"Por que o combo de Tag manda `id` e o de Qualidade manda o objeto? Quem converte de volta?"* → qualidade é enum (EnumConverter automático); Tag é entidade (precisaria de Converter), então trafego `id` (LongConverter) e busco no `salvar()`.
- *"Por que dois patterns diferentes de data?"* → tabela = exibição pt-BR; form = formato que o `datetime-local` envia (`'T'` literal), senão a conversão falha.
- *"O que é o namespace `a` e por que não um componente JSF pronto?"* → passthrough; não há componente nativo p/ `datetime-local`; o `a:` injeta o atributo HTML5 cru.
- *"Por que o template está em WEB-INF?"* → arquivos lá não são servidos por URL direta (proteção).

**Red flags:** "os namespaces são URLs acessadas na internet"; "Facelets é JSP / o .xhtml é HTML estático";
"precisei de Converter customizado"; "confundir `h:button` (GET) com `h:commandButton` (POST)"; "`rendered=false`
esconde com CSS"; "`type=localDateTime` é o fuso do usuário" (é o tipo `java.time`).

---

## Parte 7 — Funcionalidades e regras de negócio (a demo)

**Abertura:** "Vou mostrar os requisitos do enunciado em execução e apontar **onde** cada um está no código:
CRUD de registros e de tags, filtro combinado por tag e qualidade, cálculo automático da duração e as validações."

**O que você DEVE explicar (apontando o código)**
- **CRUD de registros**: `salvar()` (DAO escolhe persist/merge por `id`), `carregar()` (preenche p/ editar),
  `excluir()`; listagem em `init()` via `listarFiltrado(null,null)`.
- **CRUD de tags**: `novo()`, `editar(t)`, `salvar()` (persist/merge + nome duplicado), `excluir(t)` (regra de tag em uso).
- **Filtro combinado**: `filtrar()` → `listarFiltrado(filtroTagId, filtroQualidade)`; JPQL dinâmica com condições
  por `AND`, parâmetros só quando não-nulos; `limparFiltros()` zera e recarrega.
- **Cálculo da duração**: na entidade, `calcularDuracao()` com `@PrePersist/@PreUpdate`:
  `Duration.between(dormir,acordar).toMinutes()/60.0`, arredondado a 2 casas.
- **Validações no `salvar()`**, em ordem: (1) datas obrigatórias, (2) nenhuma no futuro, (3) acordar posterior a
  dormir. Cada falha → `FacesMessage` + `return null`.
- **Exclusão de tag em uso**: `existemPorTag` (`SELECT COUNT`) antes de remover; bloqueia com mensagem.
- **Seed idempotente**: `DataSeeder` (`@WebListener`) só popula se a base estiver vazia.

**Decisões a justificar** — duração no callback (consistência em qualquer caminho); JPQL dinâmica com AND +
`setParameter` (4 combinações, sem injeção); LEFT JOIN FETCH (lazy/N+1); bloquear exclusão com checagem prévia
(mensagem de negócio > erro de FK); seed idempotente (não duplica a cada restart); validação temporal no bean.

**Conceitos:** callbacks JPA; `Duration.between` e `toMinutes()/60.0` (não `toHours()`, que trunca) +
`Math.round(x*100)/100`; JPQL parametrizada e WHERE dinâmico; JOIN FETCH/lazy/N+1; enum STRING; idempotência +
`ServletContextListener`; integridade referencial; persist vs merge por `id`.

**Perguntas prováveis**
- *"Onde a duração é calculada e por que ali?"* → `calcularDuracao()` na entidade (`@PrePersist/@PreUpdate`); vale p/ form e seed.
- *"Por que `toMinutes()/60.0` e não `toHours()`?"* → `toHours()` truncaria os minutos (7h45→7h); `/60.0` força double; `Math.round(x*100)/100` dá 2 casas.
- *"O que acontece ao excluir uma tag em uso?"* → `existemPorTag` (COUNT) bloqueia com mensagem; protege a FK.
- *"Por que o seed não duplica?"* → idempotente: `if (!tags.isEmpty()) return;` no `contextInitialized`.

**Red flags:** "a duração é calculada no bean"; "usa `toHours()`"; "o arredondamento é do banco/da exibição";
"o filtro precisa de uma query por combinação / concatena valores"; "aceita acordar igual a dormir" (`!isAfter`
rejeita igual); "a exclusão é barrada por exceção do banco" (é checagem prévia); "o seed roda a cada requisição".

---

## Parte 8 — Deploy, runtime e decisões de infraestrutura

**Abertura:** "Como o código vira algo rodando: GlassFish 7, por que o Hibernate vai dentro do WAR, o
class-loader, o H2 em memória e as restrições de versão (JDK 21 e persistence 3.0) que fizeram o deploy funcionar."

**O que você DEVE explicar**
- GlassFish 7.1.0 = servidor Jakarta EE 10; deploy do WAR (autodeploy ou `asadmin deploy`); URL `/gestaosono/`.
- **Bundlar o Hibernate**: o provider JPA default do GlassFish é o **EclipseLink**; p/ usar Hibernate, ele vai no
  WAR (`compile`) + `<provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>` no persistence.xml.
- **`<class-loader delegate="false"/>`** no `glassfish-web.xml`: inverte a delegação (child-first) p/ o WAR carregar
  suas próprias classes primeiro → evita `NoSuchMethodError`/`NoClassDefFoundError` por conflito de versão com o servidor.
- `<context-root>/gestaosono</context-root>` ↔ `finalName=gestaosono`.
- **H2 in-memory** (`jdbc:h2:mem:gestaosono`): vive na RAM, volátil, zera a cada reinício.
- **`;DB_CLOSE_DELAY=-1`**: mantém o banco vivo enquanto a JVM existir mesmo sem conexão aberta; sem isso →
  "Table not found" entre operações.
- `hbm2ddl.auto=create-drop`: recria o schema na subida e dropa no shutdown (coerente com in-memory).
- **Seed automático** (`@WebListener`) repopula no `contextInitialized` quando vazio.
- **JDK 21** no build (`maven.compiler.release=21`) **e** no runtime (`AS_JAVA` no `asenv.conf`); 17 dá
  `UnsupportedClassVersionError`, 25 não é suportado pelo GlassFish 7.
- **`persistence version="3.0"`** (não 3.1): o GlassFish 7.1.0 só embarca `persistence_3_0.xsd`; declarar 3.1 →
  `SAXException` no deploy. O descritor é idêntico e o Hibernate 6.6 aceita.
- `RESOURCE_LOCAL`: a aplicação gerencia as transações; sem datasource JNDI/JTA.

**Decisões a justificar** — bundlar Hibernate (controle de versão/portabilidade); web-api provided + hibernate/h2
compile + exclusões; `delegate="false"` (resolver conflito de classloader); H2 + `DB_CLOSE_DELAY=-1`; `create-drop`;
seed idempotente; JDK 21 nas duas pontas; `version=3.0` (validador do container); RESOURCE_LOCAL.

**Conceitos:** API (spec) vs implementação (Hibernate/EclipseLink); provided vs compile e o WAR; delegação de
class-loader parent-first vs child-first; ciclo do WAR/context-root; H2 in-memory + `DB_CLOSE_DELAY`; modos do
`hbm2ddl.auto`; `ServletContextListener`; `UnsupportedClassVersionError` (bytecode vs JVM); validação de XSD no deploy.

**Perguntas prováveis**
- *"Qual o provider JPA do GlassFish e por que empacotar o Hibernate?"* → EclipseLink; declarei o HibernatePersistenceProvider e levei o hibernate-core no WAR.
- *"O que faz `delegate="false"` e que problema evita?"* → child-first; evita `NoSuchMethodError`/`NoClassDefFoundError` por conflito com as libs do servidor.
- *"Por que `;DB_CLOSE_DELAY=-1`?"* → o H2 in-memory descartaria as tabelas ao fechar a última conexão; o `-1` mantém vivo enquanto a JVM existir.
- *"Por que `version=3.0` se a stack é JPA 3.1?"* → o GlassFish 7.1.0 só tem `persistence_3_0.xsd`; 3.1 falha no deploy.
- *"Por que JDK 21 e em quais dois lugares?"* → build (`release=21`) e runtime (`AS_JAVA`); 17 dá `UnsupportedClassVersionError`, 25 não é suportado.

**Red flags:** "o Hibernate é o provider default do GlassFish"; "`delegate=false` desliga o class-loader"; "o H2
grava em disco"; "`DB_CLOSE_DELAY=-1` impede o banco de fechar conexões"; "`create-drop` preserva os dados";
"era só usar `version=3.1`"; "basta `JAVA_HOME=21` na shell (sem `AS_JAVA`)"; "o seed roda a cada requisição".

---

## Banca — as 12 perguntas difíceis (separam o 10 do 8)

> Estas testam se você **entende** e não só decorou. As melhores respostas reconhecem com honestidade os
> pontos fracos do próprio projeto.

1. **Por que `@ViewScoped` e não Session/Request, e por que os DAOs são `transient`?**
   Forte: `@ViewScoped` preserva o estado da tela em postbacks sem vazar entre abas nem poluir a sessão;
   Request perderia filtros/cache a cada postback; Session compartilharia o "registro em edição" entre abas.
   Como o bean é serializado no view state, é `Serializable`; os DAOs não têm estado útil → `transient`.

2. **DAOs com `new` em vez de `@Inject` — o que acontece com os campos `transient` após desserializar o bean?**
   Forte: ao desserializar, o campo `transient` volta **null** e o inicializador `new ...DAO()` **não** roda de novo
   → risco latente de `NullPointerException` se o JSF passivar/restaurar a view. No GlassFish single-node não
   dispara (por isso roda), mas é frágil; o robusto é `@Inject` (proxy CDI) ou reinicializar no `@PostConstruct`/`readObject`.

3. **Por que a duração está num callback `@PrePersist/@PreUpdate` e não num getter `getDuracaoHoras()`?**
   Forte: getters em JSF são chamados muitas vezes por requisição (e por linha do dataTable); lógica/consulta no
   getter = N execuções por render e efeitos colaterais em fases sem transação aberta. Getter deve ser barato e
   idempotente; a regra fica no callback.

4. **O que é `LazyInitializationException` e por que ela não ocorre na sua listagem?**
   Forte: ocorre ao acessar um relacionamento lazy de uma entidade **detached** (EM já fechado). Eu fecho o EM no
   `finally`, então uso `LEFT JOIN FETCH r.tag` para inicializar a tag na mesma consulta, dentro do EM aberto; por
   isso a view lê `r.tag.nome` sem exceção. (LEFT garante registros sem tag na lista.)

5. **RESOURCE_LOCAL em vez de datasource JTA — o que você perde?**
   Forte: ganho zero-config e portabilidade; perco transação gerenciada pelo container, 2-phase commit entre
   múltiplos recursos, o pool/monitoramento do GlassFish e o `@Transactional`/`@PersistenceContext` declarativo.

6. **Dois usuários editam o mesmo registro e salvam — há proteção?**
   Forte (honesto): hoje **não** — é "lost update": o `merge` do segundo sobrescreve o primeiro silenciosamente. O
   correto é lock otimista com `@Version` (Hibernate inclui a versão no WHERE e lança `OptimisticLockException`).
   Não implementei porque o escopo é monousuário, mas é a primeira coisa que faltaria para produção.

7. **`EnumType.STRING` vs `ORDINAL` — o que mudaria?**
   Forte: STRING grava o nome (estável, legível); ORDINAL grava o índice — reordenar/inserir constante corrompe os
   dados históricos silenciosamente. ORDINAL ocupa menos/é um pouco mais rápido, mas STRING é a escolha segura.

8. **Por que Hibernate explícito se o GlassFish já traz EclipseLink?**
   Forte: JPA é spec; preciso de uma implementação. Declarei o `HibernatePersistenceProvider` e empacotei o
   hibernate-core (controle de versão/portabilidade); o `delegate="false"` faz o provider do WAR ser usado; e
   excluí as APIs `persistence`/`transaction` (vêm do servidor).

9. **`equals/hashCode` só pelo `id` com guard — por que essa forma exata?**
   Forte: id é gerado pelo banco (null antes do persist). Por todos os campos quebraria em `HashSet` ao editar; só
   pelo id sem guard faria duas entidades novas (id null) iguais. O guard `id != null` evita isso; `Objects.hashCode(id)`
   (0 quando null) evita NPE e mantém o hashCode consistente com o equals.

10. **Exclusão de tag: por que `existemPorTag` antes? E por que capturar exceção no nome duplicado em vez de pré-SELECT?**
    Forte: na exclusão, o COUNT dá mensagem amigável em vez de uma constraint de FK crua. Na unicidade, deixo a
    **constraint UNIQUE** barrar e capturo a exceção, porque um pré-SELECT tem **condição de corrida (TOCTOU)** — só
    a constraint é atômica. Ponto fraco que reconheço: capturo `RuntimeException` genérica; o ideal seria filtrar
    `ConstraintViolationException`.

11. **Validações manuais no `salvar()` + `@NotNull/@Size` nas entidades — por que a "duplicação"?**
    Forte: são naturezas diferentes. `@NotNull/@Size/@NotBlank` = restrições de **campo único**, declarativas. "Acordar
    depois de dormir" e "não futuro" são regras **entre campos** + relógio — não cabem numa anotação de campo.
    Poderia ser um validador cross-field/`@AssertTrue`; coloquei no `salvar()` por simplicidade (FacesMessage + `null`).

12. **Montar JPQL com `StringBuilder` não é injeção? E por que não a Criteria API?**
    Forte: não, porque concateno só **fragmentos fixos** que eu escrevo; os **valores** entram por `setParameter`
    (bind, tratados como dado). Não usei Criteria porque, p/ dois filtros, o JPQL fica mais legível; se crescesse
    muito, a Criteria (type-safe, compõe melhor) seria preferível. A segurança vem dos parâmetros, não da técnica.

---

## Como impressionar a banca

- **Sempre justifique com "o quê + por quê + o trade-off"** — não "usei X", e sim "usei X porque Y, e o custo é Z".
- **Reconheça os limites** (concorrência sem `@Version`, DAO com `new` em vez de `@Inject`, catch genérico) — admitir
  uma limitação com a solução correta vale mais que fingir perfeição.
- **Saiba apontar o arquivo/linha** de cada funcionalidade durante a demo.
- **Não confunda os pares clássicos**: API vs implementação · JPQL vs SQL · persist vs merge · EAGER vs LAZY ·
  `h:button` (GET) vs `h:commandButton` (POST) · provided vs compile · RESOURCE_LOCAL vs JTA · STRING vs ORDINAL.
