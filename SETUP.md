# Gestão de Qualidade do Sono — Guia de Setup (Mac M4 / Apple Silicon)

Aplicação web Java EE (Jakarta EE 10) para registrar e acompanhar a qualidade do sono.
Este guia descreve, passo a passo, como compilar e rodar o projeto em um **Mac com chip M4 (Apple Silicon / arm64)** usando **VS Code** e **Eclipse GlassFish 7**.

Resumo do que você vai fazer:

1. Instalar e selecionar o **JDK 21** (Temurin).
2. Instalar o **GlassFish 7** e apontá-lo para o JDK 21.
3. Compilar o projeto com Maven, gerando `target/gestaosono.war`.
4. Subir o domínio do GlassFish.
5. Fazer o deploy do `.war`.
6. Abrir a aplicação no navegador e, ao final, parar o servidor.

> **Caminho base do projeto:** `~/gestao-qualidade-sono`
> Os comandos abaixo assumem que você está dentro dessa pasta. Ajuste se a sua estrutura for diferente.

---

## 1. Pré-requisitos: JDK 21 (obrigatório)

O projeto usa **Java 21** (`maven.compiler.release=21`) e Jakarta EE 10. Tanto o **build** (Maven) quanto o **runtime** (GlassFish) **precisam usar o JDK 21**.

> **Atenção:** esta máquina tem **JDK 17 e JDK 25** instalados. Se o build ou o servidor rodar em uma versão diferente de 21, você vai tomar erro:
> - Compilar com JDK errado: incompatibilidade de bytecode.
> - Rodar o `.war` (compilado em 21) sob um JDK mais antigo (ex.: 17): `java.lang.UnsupportedClassVersionError`.
> - GlassFish 7 não tem suporte oficial ao JDK 25; use **exatamente o 21**.

### 1.1. Instalar o Temurin 21

Usamos a distribuição **Eclipse Temurin** (OpenJDK), que tem build nativo para Apple Silicon (arm64), via Homebrew:

```bash
brew install --cask temurin@21
```

> Por que Temurin: é gratuito, com build arm64 nativo (sem emulação Rosetta) e é a distribuição mais comum para Jakarta EE. Se já tiver outro JDK 21 (Zulu, Corretto, etc.), pode usar o seu — basta o `java_home -v 21` localizá-lo.

### 1.2. Conferir que o 21 foi reconhecido

```bash
/usr/libexec/java_home -V
```

Você deve ver o **21** na lista (junto com o 17 e o 25 que já existiam).

### 1.3. Selecionar o JDK 21 na sessão do terminal

O comando abaixo define `JAVA_HOME` apontando para o JDK 21 instalado:

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export PATH="$JAVA_HOME/bin:$PATH"
```

Confirme a versão ativa:

```bash
java -version
# Deve mostrar: openjdk version "21..."
```

> **Dica:** esse `export` vale apenas para o terminal atual. Para garantir a versão certa em cada comando importante, este guia repete `JAVA_HOME="$(/usr/libexec/java_home -v 21)"` na frente dos comandos de build e do servidor. Se quiser fixar o 21 como padrão da sua shell, adicione a linha do `export JAVA_HOME=...` ao seu `~/.zshrc`.

---

## 2. Instalar o GlassFish 7 e apontá-lo para o JDK 21

O GlassFish 7 é o servidor de aplicação (compatível com Jakarta EE 10) onde a aplicação vai rodar.

### 2.1. Baixar e descompactar o GlassFish 7.1.0

Baixe o **Eclipse GlassFish 7.1.0** (zip) em <https://glassfish.org/download> e descompacte em uma pasta de sua preferência.

```bash
# Exemplo: baixar e descompactar dentro de ~/servers
mkdir -p ~/servers
cd ~/servers
curl -L -o glassfish-7.1.0.zip \
  https://download.eclipse.org/ee4j/glassfish/glassfish-7.1.0.zip
unzip glassfish-7.1.0.zip
# Isso cria a pasta: ~/servers/glassfish7
```

> **Fallback:** se o link do 7.1.0 estiver indisponível, use a versão **7.0.25** (`glassfish-7.0.25.zip`, mesmo site). Todos os passos seguintes são idênticos — só muda o número da versão no nome do arquivo.

Após descompactar, o servidor fica em `~/servers/glassfish7`. Os comandos a seguir usam esse caminho; ajuste se você escolheu outra pasta.

### 2.2. Apontar o GlassFish para o JDK 21 (AS_JAVA)

O GlassFish precisa saber qual JDK usar. Definimos isso na variável `AS_JAVA` dentro do arquivo de configuração `asenv.conf`.

Descubra o caminho do JDK 21:

```bash
/usr/libexec/java_home -v 21
# Exemplo de saída:
# /Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
```

Abra o arquivo `~/servers/glassfish7/glassfish/config/asenv.conf` (no VS Code ou em qualquer editor) e adicione/edite a linha **AS_JAVA** com o caminho que o comando acima retornou. Exemplo:

```bash
AS_JAVA="/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home"
```

> Se já existir uma linha `AS_JAVA=...` no arquivo, **substitua** o valor. Se não existir, adicione no final do arquivo.

Alternativa via terminal (acrescenta a linha ao final do `asenv.conf`):

```bash
echo "AS_JAVA=\"$(/usr/libexec/java_home -v 21)\"" >> ~/servers/glassfish7/glassfish/config/asenv.conf
```

> Por que isso importa: sem o `AS_JAVA`, o GlassFish pode subir usando o `JAVA_HOME` da shell ou outro JDK do sistema (17/25). Fixando o 21 aqui, o servidor sempre roda na versão correta — evitando `UnsupportedClassVersionError` no deploy.

---

## 3. Build: gerar o `gestaosono.war`

Com o JDK 21 selecionado, compile o projeto com o Maven. A partir da raiz do projeto:

```bash
cd ~/gestao-qualidade-sono
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn clean package
```

Ao final, o artefato é gerado em:

```
target/gestaosono.war
```

> `finalName=gestaosono` no `pom.xml` garante o nome `gestaosono.war` (e, consequentemente, o contexto `/gestaosono` na URL). Se não tiver o Maven instalado: `brew install maven`.

---

## 4. Subir o domínio do GlassFish

O GlassFish já vem com um domínio padrão (`domain1`). Inicie-o com o `asadmin`:

```bash
~/servers/glassfish7/bin/asadmin start-domain
```

Quando subir, você verá algo como `Command start-domain executed successfully.`

- **Aplicação:** ficará em <http://localhost:8080/> (porta 8080).
- **Console de administração (opcional):** <http://localhost:4848>

> O console web em `4848` é opcional — dá para gerenciar deploys e ver logs pela interface gráfica. Para este projeto, o deploy via pasta `autodeploy` (passo 5) é mais simples e não exige o console.

---

## 5. Deploy do `.war`

### Opção A (mais simples): pasta `autodeploy`

Basta **copiar** o `.war` para a pasta `autodeploy` do domínio. O GlassFish detecta e faz o deploy sozinho:

```bash
cp ~/gestao-qualidade-sono/target/gestaosono.war \
   ~/servers/glassfish7/glassfish/domains/domain1/autodeploy/
```

Aguarde alguns segundos. Para confirmar que o deploy concluiu, surge um arquivo marcador `gestaosono.war_deployed` na mesma pasta `autodeploy` (se algo falhar, aparece `..._deployFailed` — nesse caso, veja os logs em `~/servers/glassfish7/glassfish/domains/domain1/logs/server.log`).

### Opção B (alternativa): `asadmin deploy`

```bash
~/servers/glassfish7/bin/asadmin deploy \
  ~/gestao-qualidade-sono/target/gestaosono.war
```

> Para **atualizar** após um novo build: na Opção A, basta copiar o `.war` por cima (o GlassFish refaz o deploy). Na Opção B, use `asadmin redeploy --name gestaosono <caminho-do-war>`.

---

## 6. Abrir a aplicação e parar o servidor

Com o deploy concluído, acesse no navegador:

```
http://localhost:8080/gestaosono/
```

Você verá a aplicação de **Gestão de Qualidade do Sono**, já com dados de exemplo (seed automático).

Quando terminar, pare o domínio:

```bash
~/servers/glassfish7/bin/asadmin stop-domain
```

---

## 7. Como funciona (visão rápida)

- **Stack:** Java 21, Jakarta EE 10 — Jakarta Faces 4 (JSF) na camada de visão, Jakarta Persistence 3.1 (JPA) com **Hibernate** na persistência, Servlet 6, empacotado como **WAR** (Maven) e rodando no **GlassFish 7**.
- **Banco de dados — H2 em memória:** o banco vive apenas na RAM enquanto o servidor está no ar. **Os dados são resetados a cada `start-domain`** (nada é gravado em disco). Para não iniciar com o banco vazio, há um **seed automático**: ao subir, um listener cria algumas *tags* e registros de sono de exemplo, caso a base esteja vazia.
- **Arquitetura MVC (3 camadas):**
  - **model** (`br.com.gestaosono.model`): entidades JPA — `Tag`, `RegistroSono` e o enum `QualidadeSono`. A própria entidade `RegistroSono` calcula sua duração via callback `@PrePersist`/`@PreUpdate`.
  - **dao** (`br.com.gestaosono.dao`): acesso a dados — `TagDAO`, `RegistroSonoDAO` e o utilitário `JPAUtil` (gerencia o `EntityManager` e encapsula o boilerplate transacional).
  - **controller** (`br.com.gestaosono.controller`): managed beans CDI (`TagBean`, `RegistroSonoBean`) que ligam as páginas JSF aos DAOs.
- **Telas (Facelets/JSF):** lista e cadastro de registros de sono (com filtros por *tag* e por qualidade) e gerenciamento de *tags*.

---

## 8. Comportamentos esperados (casos de borda tratados)

Estes comportamentos **são intencionais** — não são bugs. Vale conhecê-los antes de testar:

- **O banco H2 é volátil.** Por ser in-memory, ele **perde todos os dados a cada `stop-domain` / `start-domain`**. Ao subir novamente, o **seed automático repopula** as *tags* e os registros de exemplo (somente quando a base está vazia). Ou seja: edições feitas em uma execução não sobrevivem ao reinício do servidor — isso é esperado em ambiente de desenvolvimento.
- **Excluir uma *tag* em uso é bloqueado.** Se você tentar remover uma *tag* que está associada a pelo menos um registro de sono, a operação é **impedida** e a aplicação exibe uma mensagem explicando o motivo. Para excluir a *tag*, remova/realoque antes os registros que a utilizam.
- **Abrir o formulário com um `id` inexistente na URL.** Se a URL do formulário apontar para um `id` que não existe no banco (ex.: registro já excluído ou nunca criado), a tela abre com o **formulário em branco** (modo de novo registro), em vez de quebrar.
- **Validações de data.** O formulário valida as datas informadas: não é possível registrar **datas no futuro**, e o **horário de acordar deve ser posterior à de dormir**. Se alguma regra for violada, a mensagem de erro correspondente é exibida e o registro não é salvo. A **duração em horas** é calculada automaticamente pela entidade a partir dessas duas datas (você não digita a duração).
- **`show_sql` fica desligado por padrão.** O log de SQL do Hibernate (`hibernate.show_sql`) vem **desligado** por padrão para manter o log limpo; ligue-o apenas quando precisar depurar consultas. O `jakarta.faces.PROJECT_STAGE` (no `web.xml`) está configurado como `Production`, evitando páginas de erro verbosas do JSF (stack traces e detalhes internos) expostas ao usuário final. Ao depurar localmente, você pode trocá-lo temporariamente para `Development`.

---

## 9. Troubleshooting

### `NoSuchMethodError` / `NoClassDefFoundError` no deploy ou ao abrir a página
Geralmente é conflito entre bibliotecas do `.war` e as que o GlassFish já fornece (ex.: Faces/CDI). A solução é fazer o **WAR carregar suas próprias classes primeiro**, desligando a delegação do class loader. Garanta que exista `src/main/webapp/WEB-INF/glassfish-web.xml` com:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE glassfish-web-app PUBLIC
  "-//Eclipse.org//DTD GlassFish Application Server 3.1 Servlet 3.0//EN"
  "https://raw.githubusercontent.com/eclipse-ee4j/glassfish/master/appserver/admin/dtds/glassfish-web-app_3_0-1.dtd">
<glassfish-web-app>
  <class-loader delegate="false"/>
</glassfish-web-app>
```

Depois, refaça o build (passo 3) e o deploy (passo 5).

### `Table ... not found` (tabela não encontrada) ao usar a aplicação
Acontece quando o H2 em memória **fecha a conexão e descarta as tabelas** entre operações. A URL de conexão do banco (no `persistence.xml`, unidade `gestaosonoPU`) deve manter o banco vivo enquanto a JVM estiver rodando, incluindo **`;DB_CLOSE_DELAY=-1`**. Exemplo de URL:

```
jdbc:h2:mem:gestaosono;DB_CLOSE_DELAY=-1
```

Mantenha esse `;DB_CLOSE_DELAY=-1` na URL e o problema desaparece.

### As tags/componentes aparecem como **texto literal** na página (ex.: aparece `<h:form>` em vez do formulário)
O JSF não está processando os componentes porque os **namespaces** das páginas `.xhtml` estão errados. No Jakarta Faces 4, os namespaces são **URNs** (`jakarta.faces.*`), não mais URLs `http://`. Use exatamente:

```xml
xmlns:h="jakarta.faces.html"
xmlns:f="jakarta.faces.core"
xmlns:ui="jakarta.faces.facelets"
```

(Os antigos `http://xmlns.jcp.org/jsf/...` ou `http://java.sun.com/jsf/...` **não funcionam** no Faces 4.)

### Erro de versão de Java (`UnsupportedClassVersionError`, build falhando, etc.)
O build ou o servidor estão rodando em um JDK diferente do 21 (lembre que esta máquina tem 17 e 25). Confira os dois pontos:

```bash
# 1. Maven deve usar o Java 21:
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn -v
# Procure por: "Java version: 21..."

# 2. GlassFish deve usar o Java 21 (confira o AS_JAVA):
grep AS_JAVA ~/servers/glassfish7/glassfish/config/asenv.conf
# Deve apontar para o JDK 21 (ex.: .../temurin-21.jdk/Contents/Home)
```

Se algum estiver errado, refaça os passos 1.3 e 2.2 e repita o build/deploy.

### Deploy falha com `SAXException: ... persistence_3_1.xsd ... is not found in local repository`
O GlassFish 7.1.0 valida o `persistence.xml` contra os schemas que **ele traz embarcados**, e o mais novo disponível é o **`persistence_3_0.xsd`** (não há `persistence_3_1.xsd`, mesmo sendo Jakarta EE 10). Por isso o `src/main/resources/META-INF/persistence.xml` declara **`version="3.0"`** e aponta para `persistence_3_0.xsd` — o conteúdo é idêntico ao da 3.1 e o Hibernate 6.6 aceita normalmente. **Não** troque para `version="3.1"` / `persistence_3_1.xsd`: o deploy falha com esse erro. Mantenha `3.0`.

> Verificado neste projeto: com `version="3.0"`, o deploy conclui, o Hibernate 6.6.53 assume como provider (o EclipseLink padrão do GlassFish não é usado) e o seed automático popula o H2 — tudo funcionando em GlassFish 7.1.0 + JDK 21.
