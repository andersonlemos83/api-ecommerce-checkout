package br.com.alc.ecommerce.checkout.core.domain.order;

import br.com.alc.ecommerce.checkout.core.domain.authorize.AuthorizeSaleResponse;
import br.com.alc.ecommerce.checkout.core.domain.sale.SaleRequest;
import br.com.alc.ecommerce.checkout.core.domain.sale.SaleStatus;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static br.com.alc.ecommerce.checkout.core.domain.sale.SaleStatus.*;

@Data
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public final class SaleOrder implements Serializable {

    private Long id;
    private String channelCode;
    private String companyCode;
    private String storeCode;
    private Integer pos;
    private String orderNumber;
    private BigDecimal totalValue;
    private BigDecimal freightValue;

    private String invoiceKey;
    private String invoiceNumber;
    private LocalDateTime issuanceDate;
    private String invoiceBase64;

    private SaleStatus status;
    private String errorReason;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;

    public boolean isProcessed() {
        return PROCESSED.equals(status);
    }

    public boolean isInProcessing() {
        return IN_PROCESSING.equals(status);
    }

    public static SaleOrder inProcessing(SaleRequest saleRequest, LocalDateTime now) {
        return baseBuilder(saleRequest, now)
                .status(IN_PROCESSING)
                .build();
    }

    public static SaleOrder processed(SaleRequest saleRequest, AuthorizeSaleResponse authorizeSaleResponse, LocalDateTime now) {
        return baseBuilder(saleRequest, now)
                .invoiceKey(authorizeSaleResponse.getInvoiceKey())
                .invoiceNumber(authorizeSaleResponse.getInvoiceNumber())
                .issuanceDate(authorizeSaleResponse.getIssuanceDate())
                .invoiceBase64(authorizeSaleResponse.getInvoiceBase64())
                .status(PROCESSED)
                .build();
    }

    public static SaleOrder error(SaleRequest saleRequest, String errorReason, LocalDateTime now) {
        return baseBuilder(saleRequest, now)
                .status(ERROR)
                .errorReason(errorReason)
                .build();
    }

    private static SaleOrderBuilder baseBuilder(SaleRequest saleRequest, LocalDateTime now) {
        return SaleOrder.builder()
                .channelCode(saleRequest.getChannelCode())
                .companyCode(saleRequest.getCompanyCode())
                .storeCode(saleRequest.getStoreCode())
                .pos(saleRequest.getPos())
                .orderNumber(saleRequest.getOrderNumber())
                .totalValue(saleRequest.getTotalValue())
                .freightValue(saleRequest.getFreightValue())
                .createdDate(now)
                .updatedDate(now);
    }
}