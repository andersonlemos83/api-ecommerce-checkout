---
applyTo: "core/src/test/**/*.java,infrastructure/src/test/**/*Test.java,infrastructure/src/test/**/*Tests.java,alternative-infrastructure/src/test/**/*Test.java,alternative-infrastructure/src/test/**/*Tests.java"
---

# Instruções — Testes Unitários (JUnit 5 + Mockito + Instancio + ArchUnit)

Escopo exclusivo: testes unitários e de arquitetura nos módulos `core`, `infrastructure` e `alternative-infrastructure`. Para testes de aceitação (Cucumber/Testcontainers/WireMock), siga `acceptance-tests.instructions.md`.

## 1. Descoberta de Testes pelo Maven Surefire (REGRA CRÍTICA)
Todos os 3 módulos configuram `maven-surefire-plugin` com:
```xml
<includes>
    <include>**/*AllTests*.java</include>
</includes>
```
**Consequência:** Um novo arquivo `*Test.java` **NÃO será executado** no `mvn test` nem contabilizado no JaCoCo/SonarCloud se não for registrado na hierarquia de Suites (`@Suite` + `@SelectClasses`)!

### Hierarquia de Suites por Módulo
- **`core`:**
  - `AllTests` → `UnitTests` →
    - `exception/AllExceptionUnitTests`
    - `port/input/AllInputPortUnitTests`
    - `service/AllServiceUnitTests`
    - `util/AllUtilUnitTests`
  - *(Ao criar testes em um novo pacote no `core`, crie uma suite `All<Pacote>UnitTests` e registre-a em `UnitTests`, ou adicione a classe diretamente em `UnitTests`.)*
- **`infrastructure` e `alternative-infrastructure`:**
  - `AllTests` →
    1. `BeforeTests` (`StaticContextTest` — ajusta `TimeZone` default para `America/Fortaleza`; **nunca altere a ordem**)
    2. `UnitTests` (registra todos os testes unitários do módulo: `BeanConfigurationTest`, `MessagingProducerImplTest`, etc.)
    3. `RunCucumberTest` (aceitação)

**Por que as classes de teste são `public`:** Como as Suites `@SelectClasses` ficam em pacotes superiores, toda classe `*Test` precisa ser `public` e anotada com:
```java
@SuppressWarnings("java:S5786") // Public required for JUnit test suite
```
Classes `@Suite` devem usar `@SuppressWarnings("squid:S2187")`.

## 2. Stack e Convenções de Escrita
- **JDK:** Java 25 (ver `.sdkmanrc`).
- **Assertions:** Exclusivamente JUnit Jupiter (`org.junit.jupiter.api.Assertions.*`: `assertEquals`, `assertNull`, `assertTrue`, `assertThrows`, `assertDoesNotThrow`).
- **Mocks:** `@ExtendWith(MockitoExtension.class)` + `@InjectMocks` no SUT + `@Mock` nas dependências com sufixo `Mock` (ex.: `saleValidatorServiceMock`, `rabbitTemplateMock`, `kafkaTemplateMock`).
- **Instanciação direta:** Para classes sem dependências externas (ex.: `SaleValidatorServiceImpl`, `AuthorizePaymentFactoryImpl`), instancie no `@BeforeEach void setUp()`.
- **Massa de dados:**
  - Use **Instancio** para objetos complexos onde apenas alguns campos importam:
    ```java
    SaleRequest saleRequest = Instancio.of(SaleRequest.class)
            .set(Select.field("orderNumber"), "987654322")
            .create();
    ```
  - Use Lombok `.builder()` quando valores numéricos/monetários exatos precisarem fechar (ex.: soma de itens + frete = total em `SaleValidatorServiceImplTest`).
- **Nomenclatura de métodos (padrão BDD camelCase):**
  - `given<Precondicao>When<Acao>Then<ResultadoEsperado>`
  - Ex.: `givenAnProcessedSaleOrderWhenExecutingTheSaleProcessorUseCaseThenShouldCallSaleCallbackIntegrateOutPort`
  - Para testes simples sem pré-condição complexa: `when<Acao>Then<ResultadoEsperado>`.
- **Verificações comportamentais:**
  - Use `ArgumentCaptor.forClass(...)` para validar o estado real dos objetos enviados aos `OutPort`s (status `IN_PROCESSING`, `PROCESSED`, `ERROR`, `errorReason`, etc.).
  - Valide ausência de efeitos colaterais com `verifyNoInteractions(...)` nos fluxos de curto-circuito (ex.: idempotência ou erro de validação).
  - Em fluxos de exceção, capture o retorno de `assertThrows(...)` e valide `getMessage()` e interações ocorridas antes da falha.

## 3. Golden Example (`SaleProcessorUseCaseImplTest`)
Use `core/src/test/java/br/com/alc/ecommerce/checkout/core/port/input/impl/SaleProcessorUseCaseImplTest.java` como referência canônica. Ele demonstra os 6 cenários típicos de um UseCase:
1. Idempotência (`PROCESSED`): reenvia callback e `verifyNoInteractions` nos demais mocks.
2. Em andamento (`IN_PROCESSING`): `verifyNoInteractions` em todas as dependências.
3. Fluxo feliz (sem registro prévio): valida ordem das chamadas (`IN_PROCESSING` → `PROCESSED`), payload capturado e callback.
4. Reprocessamento de pedido com `ERROR`: executa fluxo completo normalmente.
5. Erro de negócio/integração (`IllegalArgumentException`, `TotalItemValueMismatchException`, `TotalPaymentValueMismatchException`, `DefaultOutPortException`): grava `SaleOrder` com status `ERROR`, `errorReason` e envia callback.
6. Erro técnico inesperado (`RuntimeException`): relança a exceção via `assertThrows`, não envia callback (`verifyNoInteractions`).

## 4. Diferenças entre Módulos nos Testes Unitários
- **`core` (Java puro):**
  - Zero Spring, zero JPA, zero Docker. Roda em poucos segundos.
  - `ArchitectureTest` (ArchUnit `1.4.0`) proíbe dependências de `org.springframework..`, `jakarta.persistence..` e `br.com.alc.ecommerce.checkout.infrastructure..`, mas ainda não está registrado em `UnitTests`. Até registrá-lo, a suite normal não executa essa regra; confirme a execução no relatório.
- **`infrastructure` vs `alternative-infrastructure`:**
  - Mantenha **paridade** de testes unitários entre os dois módulos.
  - Adapte apenas o mock específico do broker/banco:
    - `infrastructure`: `RabbitTemplate` (`MessagingProducerImplTest` testa sobrecargas com 2 e 3 parâmetros e `MessageBuilder`).
    - `alternative-infrastructure`: `KafkaTemplate<String, Object>` (`MessagingProducerImplTest` testa `send(topic, payload)`).
  - Para testes de deserialização JSON (ex.: `ErrorResponseDtoTest`), use `ObjectMapperHelper.getInstance()` (Jackson 3: `tools.jackson.databind.*`).
  - Só use `@ExtendWith(SpringExtension.class)` quando estritamente necessário (ex.: `BeanConfigurationTest`); **nunca** use `@SpringBootTest` em teste unitário.

## 5. Cobertura (JaCoCo) e Regras SonarCloud
- O agente JaCoCo é injetado no `<argLine>${surefireJacocoAgent} -Xms512M -Xmx2G -Xss4M</argLine>` dos `pom.xml`. **Nunca** passe `-DargLine=...` na CLI ao rodar cobertura, pois pode interferir no agente.
- Ao alterar código de produção, cubra **todos os branches novos** (incluindo `catch` de erro técnico, valores `null`, strings com/sem delimitador em deserializers) e inspecione os relatórios. Os POMs configuram `report`, mas não `jacoco:check`; sucesso do Maven, por si só, não comprova 100% de cobertura nem aprovação do Quality Gate remoto.
- Regras Sonar obrigatórias em testes:
  - `java:S8715`: Nunca importe `org.junit.Assert.*` (JUnit 4).
  - `java:S5786`: Mantenha `@SuppressWarnings("java:S5786")` em classes `public` de teste.
  - `java:S7467`: Use `catch (Exception _)` para exceções não utilizadas.
  - `java:S1612`: Prefira method reference a lambda simples.
  - `java:S1128`: Remova imports não utilizados.

## 6. Regras Invioláveis (NUNCA faça)
1. **Nunca** crie um `*Test.java` sem registrá-lo na Suite (`All*UnitTests` / `UnitTests`) correspondente.
2. **Nunca** importe `org.springframework.*`, `jakarta.persistence.*` ou `infrastructure.*` dentro de `core`.
3. **Nunca** suba containers Docker, Testcontainers, WireMock ou `@SpringBootTest` em testes unitários.
4. **Nunca** dependa de relógio real (`LocalDateTime.now()`) em asserções — mocke `WatchService`.
5. **Nunca** use `Thread.sleep` em testes unitários.
6. **Nunca** inclua dados sensíveis reais (PAN, CVV, CPF/CNPJ reais, tokens) em fixtures ou builders.
7. **Nunca** altere a ordem de `BeforeTests.class` em `AllTests` dos módulos de infraestrutura.

## 7. Checklist — Novo Teste Unitário
1. Crie `<ClasseAlvo>Test.java` no mesmo pacote da classe testada em `src/test/java/`.
2. Use `@SuppressWarnings("java:S5786")` em classes públicas; adicione `@ExtendWith(MockitoExtension.class)` quando usar mocks Mockito.
3. Cubra fluxo feliz, casos de borda (`null`, vazio, limites) e exceções (negócio e técnicas).
4. Registre a classe na Suite correspondente (`All*UnitTests` no `core` ou `UnitTests` na infra).
5. Se o teste for em `infrastructure`, avalie e replique a paridade em `alternative-infrastructure`.
6. Execute a validação rápida e confirme 0 falhas e 0 warnings de compilação.

## 8. Execução Rápida (PowerShell / Bash)
> **PowerShell:** Sempre coloque flags `-D` com ponto entre aspas. Requer JDK 25.

```powershell
# Suíte completa do core (camada 1 - segundos, sem Docker)
.\scripts\test-fast.ps1
# ou diretamente:
mvn -B -pl core test "-Dmaven.test.redirectTestOutputToFile=true"

# Classe específica (útil durante desenvolvimento; ainda exige registro na Suite para CI!)
mvn -B -pl core test "-Dtest=SaleProcessorUseCaseImplTest" "-Dmaven.test.redirectTestOutputToFile=true"

# Apenas unitários de um módulo de infra (sem subir Cucumber/Docker)
mvn -B -pl infrastructure test "-Dtest=UnitTests" "-Dmaven.test.redirectTestOutputToFile=true"
mvn -B -pl alternative-infrastructure test "-Dtest=UnitTests" "-Dmaven.test.redirectTestOutputToFile=true"

# Verificação completa do core com relatório JaCoCo
mvn -B -pl core verify "-Dmaven.test.redirectTestOutputToFile=true"
```

Relatórios JaCoCo: `<módulo>/target/site/jacoco/index.html`.
Logs redirecionados: `<módulo>/target/surefire-reports/*-output.txt`.
