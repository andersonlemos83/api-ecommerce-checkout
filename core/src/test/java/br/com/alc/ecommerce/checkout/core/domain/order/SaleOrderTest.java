package br.com.alc.ecommerce.checkout.core.domain.order;

import br.com.alc.ecommerce.checkout.core.domain.authorize.AuthorizeSaleResponse;
import br.com.alc.ecommerce.checkout.core.domain.sale.SaleRequest;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static br.com.alc.ecommerce.checkout.core.domain.sale.SaleStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class SaleOrderTest {

    @Test
    void givenSaleRequestWhenCreatingInProcessingOrderThenShouldSetStatusAndTimestamps() {
        var saleRequest = Instancio.create(SaleRequest.class);
        var now = LocalDateTime.of(2026, 12, 5, 20, 0);

        var order = SaleOrder.inProcessing(saleRequest, now);

        assertEquals(IN_PROCESSING, order.getStatus());
        assertTrue(order.isInProcessing());
        assertFalse(order.isProcessed());
        assertEquals(saleRequest.getOrderNumber(), order.getOrderNumber());
        assertEquals(now, order.getCreatedDate());
        assertEquals(now, order.getUpdatedDate());
        assertNull(order.getErrorReason());
    }

    @Test
    void givenSaleRequestAndAuthorizeResponseWhenCreatingProcessedOrderThenShouldSetInvoiceAndStatus() {
        var saleRequest = Instancio.create(SaleRequest.class);
        var authorizeResponse = Instancio.create(AuthorizeSaleResponse.class);
        var now = LocalDateTime.of(2026, 12, 5, 20, 5);

        var order = SaleOrder.processed(saleRequest, authorizeResponse, now);

        assertEquals(PROCESSED, order.getStatus());
        assertTrue(order.isProcessed());
        assertFalse(order.isInProcessing());
        assertEquals(authorizeResponse.getInvoiceKey(), order.getInvoiceKey());
        assertEquals(authorizeResponse.getInvoiceNumber(), order.getInvoiceNumber());
        assertEquals(authorizeResponse.getIssuanceDate(), order.getIssuanceDate());
        assertEquals(authorizeResponse.getInvoiceBase64(), order.getInvoiceBase64());
        assertEquals(now, order.getCreatedDate());
        assertEquals(now, order.getUpdatedDate());
    }

    @Test
    void givenSaleRequestAndErrorReasonWhenCreatingErrorOrderThenShouldSetErrorStatusAndReason() {
        var saleRequest = Instancio.create(SaleRequest.class);
        var now = LocalDateTime.of(2026, 12, 5, 20, 10);

        var order = SaleOrder.error(saleRequest, "Validation failed", now);

        assertEquals(ERROR, order.getStatus());
        assertFalse(order.isProcessed());
        assertFalse(order.isInProcessing());
        assertEquals("Validation failed", order.getErrorReason());
        assertEquals(now, order.getCreatedDate());
        assertEquals(now, order.getUpdatedDate());
    }
}
