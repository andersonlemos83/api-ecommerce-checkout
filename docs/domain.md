# Domínio — API Ecommerce Checkout

## Glossário
- **SaleRequest:** Solicitação de checkout contendo cliente, itens do carrinho e pagamentos.
- **SaleOrder:** Registro persistido do processamento de uma venda, com status e dados da nota fiscal ou motivo de erro.
- **AuthorizeSaleResponse:** Resposta da autorização externa (chave da nota, número, data de emissão, base64).
- **SaleCallbackRequest:** Evento enviado assincronamente (RabbitMQ ou Kafka) após o processamento.

## Estados de `SaleOrder` (`SaleStatus`)

```mermaid
stateDiagram-v2
    [*] --> IN_PROCESSING : Validação concluída
    [*] --> ERROR : Falha de validação
    IN_PROCESSING --> PROCESSED : Autorização concluída
    IN_PROCESSING --> ERROR : Erro de validação ou integração
    ERROR --> IN_PROCESSING : Reprocessamento permitido
    PROCESSED --> PROCESSED : Idempotência (reenvia callback)
```

## Invariantes Críticas
1. **Idempotência:** Se já existir `SaleOrder` com status `PROCESSED`, não reprocessa — apenas reenvia o callback. Se `IN_PROCESSING`, ignora.
2. **Consistência de valores:** A soma dos pagamentos deve ser igual ao total da venda; a soma dos itens deve ser igual ao total menos o frete (`TotalItemValueMismatchException`, `TotalPaymentValueMismatchException`).
3. **Erros de negócio vs técnicos:** Erros de negócio/integração esperados gravam `SaleOrder` com status `ERROR` e enviam callback; erros técnicos inesperados são relançados.

A consulta do pedido anterior ocorre antes do bloco de tratamento do processamento. Uma falha técnica inesperada é propagada; não se deve presumir que nenhum efeito anterior tenha ocorrido. O status `IN_PROCESSING` evita reprocessamento quando já observado, mas essa verificação isolada não demonstra garantia atômica contra concorrência.

## Golden Example
- **UseCase:** `core/src/main/java/br/com/alc/ecommerce/checkout/core/port/input/impl/SaleProcessorUseCaseImpl.java`
- **Teste:** `core/src/test/java/br/com/alc/ecommerce/checkout/core/port/input/impl/SaleProcessorUseCaseImplTest.java`
