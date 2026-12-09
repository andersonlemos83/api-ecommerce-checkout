# AGENTS.md

Guia canônico para agentes de IA e desenvolvedores trabalhando neste repositório.

## Propósito
API de checkout de e-commerce em **Java 25** e **Spring Boot 4**, estruturada em Arquitetura Hexagonal (Ports & Adapters) com duas implementações paralelas de infraestrutura.

## Documentação e Instructions Obrigatórios
Antes de alterar código ou testes, consulte o guia específico da área:
- **Domínio e estados:** `docs/domain.md` (glossário, transições de `SaleStatus`, invariantes e golden example).
- **Código de produção e arquitetura:** `.github/instructions/architecture-and-code.instructions.md` (hexagonal, `BeanConfiguration`, adapters, paridade e tratamento de erros).
- **Testes unitários:** `.github/instructions/unit-tests.instructions.md` (suites `AllTests`, Mockito, Instancio, ArchUnit, JaCoCo).
- **Testes de aceitação:** `.github/instructions/acceptance-tests.instructions.md` (Cucumber PT, catálogo de steps, `JsonFixture`, Testcontainers + `@DynamicPropertySource`).

## Mapa de Módulos
- `core`: Regras de negócio, entidades de domínio, `UseCase`s (`port/input`) e `OutPort`s (`port/output`). **Java puro** (sem Spring, JPA ou brokers).
- `infrastructure`: Adaptadores REST, persistência **Oracle**, mensageria **RabbitMQ** e cache **Redis**.
- `alternative-infrastructure`: Adaptadores REST, persistência **PostgreSQL**, mensageria **Kafka** e cache **Redis**.

## Princípios de Design e Desenvolvimento
1. **Simple Design de Kent Beck (nesta ordem de prioridade):**
   1) Todos os testes passam; 2) Sem duplicação; 3) Expressa claramente a intenção; 4) Mínimo de classes e métodos (nunca sacrifique os 3 primeiros).
2. **SRP (Princípio da Responsabilidade Única):** cada classe/módulo deve ter um único motivo para mudar (não é sobre contagem de métodos, mas sobre coesão de responsabilidade).
3. **Sem Train Wreck e sem Feature Envy:** aplique *Tell, Don't Ask* e Lei de Demeter — evite cadeias de getters atravessando objetos (`a.getB().getC().acao()`) e mova lógicas que manipulam fortemente os dados de outra classe para dentro do dono dos dados.
4. **Clean Architecture:** políticas de domínio (`core`) isoladas de mecanismos (web, banco, broker); dependências apontam sempre para o `core` (verifique também a execução efetiva do ArchUnit na suite).
5. **GOOS (*Outside-In* guiado por testes):** para todo comportamento observável de sistema, comece pelo **teste de aceitação** descrevendo o comportamento externo, implemente em ciclos pequenos de teste unitário (Red → Green → Refactor) e valide o fluxo ponta a ponta.

## Comandos Oficiais
> **Atenção (PowerShell):** Sempre coloque flags `-D` com ponto entre aspas: `"-Dpropriedade=valor"`.

| Camada | Comando | Quando usar |
|---|---|---|
| 1. Rápida (`core`) | `mvn -B -pl core test "-Dmaven.test.redirectTestOutputToFile=true"` | A cada mudança no domínio/regras |
| 2. Verificação (`core`) | `mvn -B -pl core verify "-Dmaven.test.redirectTestOutputToFile=true"` | ArchUnit + JaCoCo no `core` |
| 3. Módulo infra | `mvn -B -pl infrastructure test "-Dmaven.test.redirectTestOutputToFile=true"` | Ao mexer em um módulo de infra |
| 4. Validação final (Pronto) | `mvn -U -B clean install "-Dmaven.test.redirectTestOutputToFile=true"` | **Obrigatório** para concluir qualquer feature (requer Docker) |

Scripts prontos: `.\scripts\test-fast.ps1` (Windows) ou `./scripts/test-fast.sh` (Linux/macOS).

## Definição de Pronto (Critérios Obrigatórios)
Uma feature **só é considerada concluída** quando atender **todos** os critérios abaixo:
1. **`mvn -U -B clean install` passando 100%** (zero falhas ou erros nos 3 módulos).
2. **Cobertura de 100%:** inspecione os relatórios JaCoCo após `mvn -U -B clean install`; os POMs geram relatórios, mas não configuram uma regra `jacoco:check` que imponha esse percentual.
3. **Teste de aceitação obrigatório** para todo comportamento observável do sistema (em `infrastructure` e `alternative-infrastructure`).
4. Todos os novos `*Test.java` registrados nas Suites (`All*UnitTests` / `UnitTests`), pois o Surefire executa apenas `**/*AllTests*.java`.
5. Nenhuma violação de ArchUnit ou SonarCloud introduzida.

## Regras Invioláveis (NUNCA faça)
1. **Nunca** importe `org.springframework.*`, `jakarta.persistence.*` ou `infrastructure.*` dentro do `core`.
2. **Nunca** implemente ou altere um `OutPort`, `InAdapter`, DTO ou cenário de aceitação em apenas um módulo de infraestrutura — mantenha paridade entre `infrastructure` e `alternative-infrastructure`.
3. **Nunca** dê uma feature por concluída sem rodar `mvn -U -B clean install` com 100% de cobertura e todos os testes passando, nem desabilite testes/checks para forçar sucesso.
4. **Nunca** introduza *Train Wreck* (cadeias de navegação entre objetos) ou *Feature Envy* (lógica operando sobre dados de outra classe); encapsule comportamento no domínio.
5. **Nunca** crie código de comportamento observável sem teste de aceitação correspondente.
6. **Nunca** fixe portas de host (`setPortBindings`) no Testcontainers; use portas dinâmicas com `@DynamicPropertySource`.
7. **Nunca** use assertions do JUnit 4 (`org.junit.Assert.*`); use JUnit Jupiter (`org.junit.jupiter.api.Assertions.*`).
8. **Nunca** use `LocalDateTime.now()` em regras de negócio; injete `WatchService`.
9. **Nunca** passe `-DargLine=...` na CLI (sobrescreve o agente JaCoCo configurado nos `pom.xml`).
10. **Nunca** logue dados sensíveis de pagamento (PAN, CVV, tokens) nem commite `.env` ou credenciais.

## Fluxo para agentes
- Inspecione `git status` e preserve alterações preexistentes; não reverta nem sobrescreva trabalho alheio.
- Consulte os guias por escopo e confirme detalhes no código e nos POMs: exemplos e documentação podem ficar defasados.
- Comece por testes de aceitação para comportamento observável, implemente em ciclos pequenos e execute as verificações pertinentes.
- Relate comandos executados, resultados e bloqueios reais. Se Docker, JDK, rede ou cobertura impedirem a validação final, não declare a feature concluída.
- Revise logs e fixtures para não expor dados sensíveis; não reproduza segredos na resposta.

## Armadilhas Conhecidas e Manutenção
- **PowerShell:** `-Dpropriedade.com.ponto=valor` sem aspas quebra o parse do Maven. Use aspas.
- **JDK 25:** Se `mvn` falhar com `release version 25 not supported`, aponte `JAVA_HOME` para o JDK 25 (ver `.sdkmanrc`).
- **Logs grandes:** Use `-Dmaven.test.redirectTestOutputToFile=true`; logs completos ficam em `target/surefire-reports/*-output.txt`.
- **ArchUnit:** `ArchitectureTest` está registrado em `AllTests`. Use versão compatível com Java 25 (1.4.1 ou superior) e confira sua execução no relatório de testes; não permita análise vazia para contornar falhas.
- **Golden Example:** `SaleProcessorUseCaseImpl` e `SaleProcessorUseCaseImplTest`.
- **Exceções e lambdas:** Use `catch (Exception _)` (`java:S7467`) e method references (`java:S1612`).
- **Manutenção:** Se alterar comandos, estrutura de módulos, instructions ou convenções, atualize este `AGENTS.md` no mesmo PR.
