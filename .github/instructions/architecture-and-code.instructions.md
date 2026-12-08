---
applyTo: "core/src/main/**,infrastructure/src/main/**,alternative-infrastructure/src/main/**"
---

# Instruções — Código de Produção e Arquitetura Hexagonal

Escopo exclusivo: código de produção (`src/main/**`) nos módulos `core`, `infrastructure` e `alternative-infrastructure`.

## 1. Arquitetura Hexagonal (Ports & Adapters)
O projeto separa regras de negócio da infraestrutura em 3 módulos Maven (Java 25 + Spring Boot 4):

| Módulo | Responsabilidade | Stack |
|---|---|---|
| `core` | Domínio, UseCases (`port/input`), OutPorts (`port/output`), Services e Exceções | **Java 25 puro** (Lombok, Jackson 3, Apache Commons, Log4j2) |
| `infrastructure` | Adaptadores de entrada/saída, configurações Spring, DTOs, persistência e brokers | Spring Boot 4, **Oracle**, **RabbitMQ**, Redis, RestClient, ModelMapper, Springdoc |
| `alternative-infrastructure` | Implementação paralela dos mesmos ports do `core` | Spring Boot 4, **PostgreSQL**, **Kafka**, Redis, RestClient, ModelMapper, Springdoc |

### Regra de Dependência
```text
infrastructure / alternative-infrastructure  ───▶  core
```
- O `core` **nunca** conhece Spring (`org.springframework.*`), JPA (`jakarta.persistence.*`), brokers ou classes de `infrastructure.*`. `ArchitectureTest` verifica Spring, JPA e o pacote de infraestrutura, mas ainda não está registrado na suite; confirme sua execução. A regra não verifica explicitamente pacotes de brokers.
- UseCases e Services do `core` **não levam `@Service`/`@Component`**: eles são registrados manualmente em `BeanConfiguration` com `@Lazy @Bean`.

## 2. Mapa de Pacotes e Fluxos
### `core` (`br.com.alc.ecommerce.checkout.core`)
- `domain/`: Modelos de domínio puros (`sale/`, `order/`, `authorize/`, `callback/`, `tax/`). Contêm factory methods de estado (ex.: `SaleOrder.inProcessing(...)`, `SaleOrder.processed(...)`, `SaleOrder.error(...)`) e predicados (`isProcessed()`, `isInProcessing()`).
- `port/input/` + `impl/`: Interfaces `*UseCase` e implementações `public final class *UseCaseImpl` (`SaleIntegratorUseCase`, `SaleProcessorUseCase`).
- `port/output/`: Contratos `*OutPort` (`MostRecentSaleOrderFinderOutPort`, `SaleOrderInserterOutPort`, `TaxFinderOutPort`, `SaleAuthorizerOutPort`, `SaleIntegratorOutPort`, `SaleCallbackIntegratorOutPort`).
- `service/`: Serviços de domínio (`SaleValidatorService`, `SaleAuthorizerService`, `AuthorizePaymentFactory`, `WatchService`).
- `exception/`: Exceções de domínio/integração (`DefaultOutPortException`, `TotalItemValueMismatchException`, `TotalPaymentValueMismatchException`).
- `util/`: `ObjectMapperUtil`, `DateUtil`, `EnumUtil`.

### `infrastructure` e `alternative-infrastructure` (`br.com.alc.ecommerce.checkout.infrastructure`)
- **Fluxo REST síncrono:** `web/controller/SaleController` (`@Valid` → `201 CREATED`) → `adapter/input/SaleIntegratorInAdapter` (converte DTO ↔ Domain com `ModelMapper`) → `SaleIntegratorUseCase` → `adapter/output/SaleIntegratorOutPortImpl` → `messaging/producer/MessagingProducer` (RabbitMQ/Kafka).
- **Fluxo assíncrono:** `messaging/listener/SaleListener` → `adapter/input/SaleProcessorInAdapter` → `SaleProcessorUseCase` → `SaleValidatorService` + `SaleAuthorizerService` + `OutPort`s (`persistence/`, `client/TaxClient`, `client/MidClient`, `MessagingProducer`).
- `configuration/`: `BeanConfiguration`, `CacheConfiguration` (Redis), `ClientConfiguration`, `RetryConfiguration`, `MonitoringConfiguration`, `InfoConfiguration` e `RabbitConfiguration` (infra) / `KafkaConfiguration` (alt-infra).
- `dto/`: DTOs anotados com `@Schema` (OpenAPI) e Jakarta Validation (`@NotNull`, `@NotBlank`, `@Valid`).
- `web/handler/EcommerceCheckoutExceptionHandler`: `@RestControllerAdvice @Order(HIGHEST_PRECEDENCE)` padronizando erros de validação.

## 3. Paridade entre `infrastructure` e `alternative-infrastructure`
Os dois módulos implementam exatamente os mesmos `OutPort`s e `InAdapter`s.
- **Exemplos de diferenças existentes:**
  1. Classe main (`EcommerceCheckoutInfrastructureApplication` vs `EcommerceCheckoutAlternativeInfrastructureApplication`).
  2. Configuração de broker (`RabbitConfiguration` vs `KafkaConfiguration`), `MessagingProducerImpl`, `SaleListener` e `SaleIntegratorOutPortImpl`/`SaleCallbackIntegratorOutPortImpl`.
  3. `SaleOrderEntity`: schema `ECOMMERCE_CHECKOUT_OWNER` + `@SequenceGenerator` no Oracle (`infrastructure`) vs schema `public` no PostgreSQL (`alternative-infrastructure`).
- **Regra:** Toda alteração em `OutPort`, `InAdapter`, `BeanConfiguration`, DTO, `Controller`, `Client` ou `ExceptionHandler` deve ser aplicada nos **dois** módulos no mesmo PR.

## 4. Regras de Domínio, Erros e Resiliência
- **Estados e Idempotência (`SaleProcessorUseCaseImpl` — Golden Example):**
  - `PROCESSED`: não reprocessa; apenas reenvia o callback.
  - `IN_PROCESSING`: ignora para evitar processamento concorrente duplicado.
  - `ERROR` ou inexistente: valida, persiste `IN_PROCESSING`, autoriza, persiste `PROCESSED` e envia callback.
- **Erros de negócio/integração vs erros técnicos:**
  - Erros esperados (`TotalItemValueMismatchException`, `TotalPaymentValueMismatchException`, `IllegalArgumentException`, `DefaultOutPortException`) são capturados no UseCase, gravam `SaleOrder.error(..., StringUtils.truncate(msg, 999), ...)` e disparam callback.
  - Erros técnicos inesperados (`Exception`) são logados e **relançados**.
- **Adapters de saída HTTP (`TaxFinderOutPortImpl`, `SaleAuthorizerOutPortImpl`):**
  - Capture `RestClientResponseException` e encapsule em `DefaultOutPortException(ex.getResponseBodyAsString(), ex)`.
  - Mantenha retry (`RetryTemplate` / `RetryConfiguration`) e cache Redis (`CacheConfiguration`) na camada de infraestrutura, nunca no `core`.
- **Erros HTTP de validação (`EcommerceCheckoutExceptionHandler`):**
  - Formato obrigatório: `"O campo <field> <defaultMessage>"`, ordenado alfabeticamente, sem duplicatas, unido por `", "` e finalizado com `"."` em `ErrorResponseDto`.
- **Tempo determinístico:** Nunca chame `LocalDateTime.now()` em regras de negócio — injete `WatchService` (`watchService.nowLocalDateTime()`).

## 5. Convenções de Código e Qualidade (Java 25 + SonarCloud)
- **Lombok:** Prefira `@AllArgsConstructor` (injeção por construtor), `@Builder`, `@Data`, `@NoArgsConstructor`, `@Log4j2`. Evite injeção de campo (`@Autowired` em atributo).
- **Jackson 3:** Use `tools.jackson.databind.*` para `ObjectMapper`, `JsonMapper`, `ValueDeserializer`, `@JsonDeserialize`; anotações de serialização (`@JsonInclude`) continuam em `com.fasterxml.jackson.annotation.*`.
- **Logs:** preserve o padrão existente quando apropriado, mas nunca serialize objetos completos que possam conter dados sensíveis de pagamento. Registre apenas dados necessários e seguros.
- **Regras SonarCloud:**
  - `java:S7467`: Use `catch (Exception _)` para parâmetros de exceção não utilizados.
  - `java:S1612`: Substitua lambdas simples por method references.
  - `java:S1128`: Remova imports não utilizados.
  - Classes `impl` de UseCases devem ser `public final class`.

## 6. Regras Invioláveis (NUNCA faça)
1. **Nunca** importe `org.springframework.*`, `jakarta.persistence.*` ou `infrastructure.*` dentro do `core`.
2. **Nunca** acesse `SaleOrderRepository`, `RabbitTemplate`, `KafkaTemplate` ou `RestClient` direto de um `Controller`, `Listener` ou `UseCase` — passe sempre pelos `InAdapter`s e `OutPort`s.
3. **Nunca** exponha entidades JPA (`SaleOrderEntity`) ou DTOs de infraestrutura na assinatura de interfaces do `core`.
4. **Nunca** altere um `OutPort` ou DTO em apenas um módulo de infraestrutura.
5. **Nunca** use `LocalDateTime.now()` no `core` (use `WatchService`).
6. **Nunca** logue dados sensíveis de pagamento (PAN, CVV, tokens) nem commite `.env` ou credenciais.

## 7. Checklist — Nova Feature / UseCase
1. Defina/atualize domínio, exceções, `OutPort` e `UseCase` no `core` (Java puro) usando `SaleProcessorUseCaseImpl` como referência.
2. Registre os novos beans do `core` (`@Lazy @Bean`) em `BeanConfiguration` nos **dois** módulos de infraestrutura.
3. Quando necessários, implemente `InAdapter`, `OutPortImpl`, DTOs e endpoints/listeners mantendo o comportamento equivalente nos **dois** módulos.
4. Valide com `mvn -B -pl core verify` (ArchUnit + testes unitários) antes de rodar os módulos de infraestrutura.
