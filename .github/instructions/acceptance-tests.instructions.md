---
applyTo: "**/cucumber/**,**/testcontainers/**,**/helper/fixture/**,**/helper/manager/**,**/client/stub/**,**/*.feature"
---

# Instruções — Testes de Aceitação (Cucumber + Spring Boot + Testcontainers)

Escopo exclusivo: testes de aceitação dos módulos `infrastructure` e `alternative-infrastructure`.

## 1. Arquitetura e Paridade entre Módulos
Os dois módulos mantêm suítes espelhadas com o mesmo fluxo arquitetural, variando apenas banco e broker:

| Aspecto | `infrastructure` | `alternative-infrastructure` |
|---|---|---|
| Banco / Manager | Oracle (`OracleManager`, `schema.sql`, `/XEPDB1`) | PostgreSQL (`PostgresManager`) |
| Mensageria / Manager | RabbitMQ (`RabbitMqManager`) | Kafka (`KafkaManager`) |
| Cache / HTTP Stub | Redis (`RedisManager`) + WireMock (`:9090`) | Redis (`RedisManager`) + WireMock (`:9090`) |
| Filas / Tópicos | `authorize-sale-queue`, `sale-callback-queue` | `authorize-sale-topic`, `sale-callback-topic` |
| Coluna Gherkin mensageria | `Queue Name \| Json Key` (`... na fila`) | `Topic Name \| Json Key` (`... no topico`) |
| Step `Quando` assíncrono | `Quando processar autorizacao venda` | `Quando processar autorizacao venda com espera de "3500" milisegundos` (`"6000"` no 1º cenário) |

**Regra:** Todo novo cenário, fixture, `DataTable`, `StepDefs` ou `Verifier` deve ser replicado nos **dois** módulos respeitando as diferenças da tabela acima.

## 2. Anatomia do Pacote `cucumber/`
Base: `src/test/java/br/com/alc/ecommerce/checkout/infrastructure/cucumber/`
- `RunCucumberTest`: Suite JUnit Platform (`@Suite`, `@IncludeEngines("cucumber")`, `cucumber.properties`).
- `SpringContextStepDefs`: `@CucumberContextConfiguration`, `@SpringBootTest`, `@AutoConfigureMockMvc(printOnlyOnFailure = true)`, `@ActiveProfiles("test")`.
  - Inicia os containers em paralelo dentro de `@DynamicPropertySource static void containerProperties(DynamicPropertyRegistry)` e chama `registerProperties(registry)` em cada manager.
  - Define `@DefaultParameterTransformer` / `@DefaultDataTableEntryTransformer` / `@DefaultDataTableCellTransformer` usando `ObjectMapperHelper.getInstance()` (Jackson 3: `tools.jackson.databind.*`).
  - Converte a string literal `"<empty>"` para `""`; célula em branco vira `null`.
  - `@Before` chama `super.initializeContext()`.
- `stepdefs/StepDefs`: Classe base herdada por todos os `*StepDefs`. Mantém o estado do cenário em `protected static TransitionDataTable transitionDataTable` e injeta `EnvironmentConfigurator`.
- `configurator/EnvironmentConfigurator`: Executado antes de **cada** cenário (`initializeContext()`):
  1. Remove FKs, limpa tabelas e **reseta sequences** (por isso `Id` sempre começa em `1` em cada cenário).
  2. Desabilita todos os listeners do broker e limpa filas/tópicos.
  3. Limpa o cache Redis e executa `wireMockServer.resetAll()`.
- `feature/`: Ações de entrada (`AuthorizeSaleFeature` via `MockMvc` `POST /authorize-sale`; `ProcessSaleAuthorizationFeature` habilita o listener e publica na fila/tópico).
- `context/SaleOrderContext`: Pré-popula `SaleOrderEntity` via `SaleOrderRepositoryHelper`.
- `datatable/`: POJOs de entrada/saída Gherkin (`@Data @Builder @NoArgsConstructor @AllArgsConstructor`).
- `verifier/`: Asserções finais (`SaleResponseVerifier`, `ErrorResponseVerifier`, `SaleOrderVerifier`, `MidClientVerifier`, `MessagingVerifier`).
- `client/stub/`: `TaxClientStub` e `MidClientStub` configuram stubs no `WireMockServer`.

## 3. Catálogo de Steps Reutilizáveis (`# language: pt`)
Reutilize os steps existentes antes de criar novos. Arquivos ficam em `src/test/resources/features/` (`authorize-sale.feature`, `process-sale-authorization.feature`).

**Cenario de Fundo (obrigatório para datas determinísticas via `VirtualWatchService`):**
- `Dado que o sistema seja executado na seguinte data e hora` (`Year | Month | Day | Hour | Minute | Second`)

**Dado / E (Setup):**
- `Dado que seja informado os dados de Sale Request` (`Channel Code | Company Code | Store Code | Pos | Order Number | Total Value | Freight Value`)
- `E que seja informado os dados de Customer` (`Name | Document | Document Type | Address | Address Number | Address Complement | Neighborhood | City | State | Country | Zip Code | Phone | Email`)
- `E que seja informado os dados de Shopping Cart Item` (`Code | Quantity | Value`)
- `E que seja informado os dados de Payment` (`Payment Method | Payment Date | Authorization Code | Card Number | Pix Key | Value`)
- `E que existam as Sale Order cadastradas` (`ChannelCode | Company Code | ... | Created Date | Updated Date` — sem `Id`)
- `E que existam os seguintes responses disponiveis no endpoint findByCode` (`Key | Status | Response`)
- `E que existam os seguintes responses disponiveis no endpoint authorize` (`Status | Response`)

**Quando (Execução):**
- `Quando autorizar venda`
- `Quando processar autorizacao venda` (RabbitMQ) / `Quando processar autorizacao venda com espera de "<ms>" milisegundos` (Kafka)

**Entao / E (Verificação):**
- `Entao deveria receber os dados de Sale Response` (valida HTTP `201 Created` + `Status | Date`)
- `Entao deveria receber os dados de Error Response` (`Http Status | Message`)
- `Entao deveria existir as seguintes Sale Order na base` (ordena por `orderNumber` + `createdDate` e compara todos os 16 campos, incluindo `Id`)
- `E nao deveria existir nenhuma Sale Order na base`
- `E deveria enviar para o endpoint authorize os requests esperados` (`Request`)
- `E nao deveria enviar nenhum request para o endpoint authorize`
- `E deveria publicar o JSON esperado na fila` / `E nao deveria publicar nenhum JSON na fila` (RabbitMQ)
- `E deveria publicar o JSON esperado no topico` / `E nao deveria publicar nenhum JSON no topico` (Kafka)

## 4. Fixtures e `JsonFixture`
Arquivos em `src/test/resources/fixtures/`:
- `JsonRequestDataTable.getRequest()`, `JsonResponseDataTable.getResponse()` e `SaleOrderDataTable.getInvoiceBase64()` carregam automaticamente qualquer valor que comece com `/fixtures/` via `ResourceFixture`.
- **Atenção:** `MessagingVerifier` busca o JSON esperado em `JsonFixture.oneJson(MessagingDataTable)`. Ao criar um cenário com novo `Order Number`/`Json Key`:
  1. Crie o JSON esperado em `src/test/resources/fixtures/` (ex.: `SaleCallbackRequest-<orderNumber>.json`).
  2. Registre a entrada no bloco `static` de `JsonFixture` nos **dois** módulos (`queueName` em `infrastructure`, `topicName` em `alternative-infrastructure`).

## 5. Regras Invioláveis (NUNCA faça)
1. **Nunca** fixe portas de host (`setPortBindings`) em Testcontainers; use `withExposedPorts(...)` e publique host/porta/URL em `registerProperties(DynamicPropertyRegistry)`.
2. **Nunca** use `OracleContainer.getJdbcUrl()` (usa SID `xe`); monte `jdbc:oracle:thin:@//<host>:<mappedPort>/XEPDB1`.
3. **Nunca** engula exceções em `AbstractContainerManager.start()`; sempre relance `IllegalStateException`.
4. **Nunca** use assertions do JUnit 4 (`org.junit.Assert.*`) em código novo — use JUnit Jupiter (`org.junit.jupiter.api.Assertions.*`, regra Sonar `java:S8715`). *(Verifiers legados ainda usam JUnit 4; ao tocá-los, migre para Jupiter.)*
5. **Nunca** deixe parâmetro de exceção sem uso nomeado: use `catch (Exception _)` (`java:S7467`).
6. **Nunca** substitua method reference por lambda simples (`java:S1612`).
7. **Nunca** use dados reais de cartão, CPF/CNPJ reais ou credenciais em `.feature` ou `fixtures/`.
8. **Nunca** remova o reset de ambiente do `@Before`; cenários devem ser 100% isolados e independentes de ordem.

## 6. Checklist — Novo Cenário de Aceitação
1. Escolha um `Order Number` único (ex.: próximo sequencial após `987654330`).
2. Adicione o cenário nos dois `.feature` (ajustando `fila`/`topico` e espera do Kafka).
3. Crie os arquivos em `src/test/resources/fixtures/` nos dois módulos e registre em ambos `JsonFixture.java` (se validar publicação).
4. Se precisar de novos steps: herde de `StepDefs`, use `@AllArgsConstructor` para injeção Spring, anote com `io.cucumber.java.pt.*`, delegue lógica para `feature/` ou `verifier/`.
5. Rode os dois módulos e confirme 0 falhas. Os dois usam WireMock na porta 9090: execute-os sequencialmente para evitar conflito.

## 7. Execução (PowerShell / Bash)
> **PowerShell:** Sempre coloque flags `-D` com ponto entre aspas. Requer Docker e JDK 25.

```powershell
# infrastructure (Oracle + RabbitMQ + Redis)
mvn -B -pl infrastructure test "-Dtest=RunCucumberTest" "-Dmaven.test.redirectTestOutputToFile=true"

# alternative-infrastructure (PostgreSQL + Kafka + Redis)
mvn -B -pl alternative-infrastructure test "-Dtest=RunCucumberTest" "-Dmaven.test.redirectTestOutputToFile=true"
```

Logs completos: `<módulo>/target/surefire-reports/io.cucumber.junit.platform.engine.CucumberTestEngine-output.txt`.
Relatório HTML: `<módulo>/target/cucumber-reports/cucumber-report.html`.
