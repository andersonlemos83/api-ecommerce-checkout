# Arquitetura C4 Model — `api-ecommerce-checkout`

Diagramas baseados na estrutura real dos módulos `core`, `infrastructure` e `alternative-infrastructure`.

---

## Nível 1 — Contexto do Sistema (C1)

Visão macro do sistema de checkout e suas integrações externas.

```mermaid
flowchart TB
    Client["Cliente / E-commerce\n(Sistema Consumidor)"]
    API["api-ecommerce-checkout\n(Spring Boot + Java 25)\nProcessamento assíncrono de checkout"]
    TaxService["Tax Service\n(API Externa - HTTP)\nCálculo de impostos"]
    MidClient["Sale Authorizer / MID\n(API Externa - HTTP)\nAutorização e emissão fiscal"]
    CallbackConsumer["Sistema de Callback\n(Consumidor Assíncrono)\nRecebe status final da venda"]

    Client -->|"POST /authorize-sale (SaleRequestDto)"| API
    API -->|"Consulta impostos (HTTP)"| TaxService
    API -->|"Autoriza venda (HTTP)"| MidClient
    API -->|"Publica evento SaleCallbackRequest"| CallbackConsumer
```

---

## Nível 2 — Containers (C2)

Containers de execução e armazenamento. O projeto possui duas implementações paralelas de infraestrutura (`infrastructure` e `alternative-infrastructure`).

```mermaid
flowchart TB
    Client["Cliente / E-commerce"]

    subgraph System["api-ecommerce-checkout"]
        App["API Checkout\n(Java 25 / Spring Boot)\nREST + Mensageria + Core"]
        DB["Banco Relacional\nOracle XE (infrastructure)\nou PostgreSQL (alt-infra)"]
        Broker["Message Broker\nRabbitMQ (infrastructure)\nou Kafka (alt-infra)"]
        Cache["Cache\nRedis"]
    end

    TaxService["Tax Service (HTTP)"]
    MidClient["Sale Authorizer / MID (HTTP)"]

    Client -->|"REST / HTTP"| App
    App -->|"JPA / JDBC"| DB
    App <-->|"Publica & Consome eventos"| Broker
    App <-->|"Cache de dados"| Cache
    App -->|"RestClient"| TaxService
    App -->|"RestClient"| MidClient
```

---

## Nível 3 — Componentes (C3)

Arquitetura Hexagonal (Ports & Adapters) dentro da aplicação, separando o `core` (Java puro) dos adaptadores de infraestrutura.

```mermaid
flowchart LR
    subgraph InputAdapters["Input Adapters (Infra)"]
        InIntegrator["SaleIntegratorInAdapterImpl\n(REST Controller)"]
        InProcessor["SaleProcessorInAdapterImpl\n(RabbitMQ / Kafka Listener)"]
    end

    subgraph Core["Módulo core (Java Puro)"]
        UCIntegrator["SaleIntegratorUseCaseImpl"]
        UCProcessor["SaleProcessorUseCaseImpl"]
        Validator["SaleValidatorServiceImpl"]
        Authorizer["SaleAuthorizerServiceImpl"]
        PayFactory["AuthorizePaymentFactoryImpl"]
    end

    subgraph OutputAdapters["Output Adapters (Infra)"]
        OutIntegrator["SaleIntegratorOutPortImpl\n(Broker Producer)"]
        OutFinder["MostRecentSaleOrderFinderOutPortImpl\n(JPA Repository)"]
        OutInserter["SaleOrderInserterOutPortImpl\n(JPA Repository)"]
        OutTax["TaxFinderOutPortImpl\n(RestClient + Redis)"]
        OutAuth["SaleAuthorizerOutPortImpl\n(RestClient)"]
        OutCallback["SaleCallbackIntegratorOutPortImpl\n(Broker Producer)"]
    end

    InIntegrator --> UCIntegrator
    UCIntegrator --> OutIntegrator

    InProcessor --> UCProcessor
    UCProcessor --> OutFinder
    UCProcessor --> Validator
    UCProcessor --> OutInserter
    UCProcessor --> Authorizer
    Authorizer --> OutTax
    Authorizer --> PayFactory
    Authorizer --> OutAuth
    UCProcessor --> OutCallback
```

---

## Nível 4 — Código (C4)

Diagrama de classes focado no fluxo principal de processamento (`SaleProcessorUseCaseImpl`).

```mermaid
classDiagram
    class SaleProcessorUseCase {
        <<interface>>
        +execute(SaleRequest saleRequest) void
    }

    class SaleProcessorUseCaseImpl {
        -MostRecentSaleOrderFinderOutPort mostRecentSaleOrderFinderOutPort
        -SaleValidatorService saleValidatorService
        -SaleOrderInserterOutPort saleOrderInserterOutPort
        -SaleAuthorizerService saleAuthorizerService
        -SaleCallbackIntegratorOutPort saleCallbackIntegratorOutPort
        -WatchService watchService
        +execute(SaleRequest saleRequest) void
        -integrateSaleCallback(SaleOrder saleOrder) void
        -buildSaleCallbackRequest(SaleOrder saleOrder) SaleCallbackRequest
    }

    class MostRecentSaleOrderFinderOutPort {
        <<interface>>
        +execute(String orderNumber) Optional~SaleOrder~
    }

    class SaleValidatorService {
        <<interface>>
        +execute(SaleRequest saleRequest) void
    }

    class SaleOrderInserterOutPort {
        <<interface>>
        +execute(SaleOrder saleOrder) void
    }

    class SaleAuthorizerService {
        <<interface>>
        +execute(SaleRequest saleRequest) AuthorizeSaleResponse
    }

    class SaleCallbackIntegratorOutPort {
        <<interface>>
        +execute(SaleCallbackRequest request) void
    }

    class WatchService {
        <<interface>>
        +nowLocalDateTime() LocalDateTime
    }

    SaleProcessorUseCase <|.. SaleProcessorUseCaseImpl
    SaleProcessorUseCaseImpl --> MostRecentSaleOrderFinderOutPort
    SaleProcessorUseCaseImpl --> SaleValidatorService
    SaleProcessorUseCaseImpl --> SaleOrderInserterOutPort
    SaleProcessorUseCaseImpl --> SaleAuthorizerService
    SaleProcessorUseCaseImpl --> SaleCallbackIntegratorOutPort
    SaleProcessorUseCaseImpl --> WatchService
```
