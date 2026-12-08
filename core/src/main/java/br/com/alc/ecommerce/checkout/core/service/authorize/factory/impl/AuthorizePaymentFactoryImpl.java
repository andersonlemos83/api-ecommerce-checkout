package br.com.alc.ecommerce.checkout.core.service.authorize.factory.impl;

import br.com.alc.ecommerce.checkout.core.domain.authorize.AuthorizePayment;
import br.com.alc.ecommerce.checkout.core.domain.sale.Payment;
import br.com.alc.ecommerce.checkout.core.service.authorize.factory.AuthorizePaymentFactory;
import br.com.alc.ecommerce.checkout.core.util.DateUtil;
import lombok.extern.log4j.Log4j2;

import static br.com.alc.ecommerce.checkout.core.util.ObjectMapperUtil.generateJson;

@Log4j2
public final class AuthorizePaymentFactoryImpl implements AuthorizePaymentFactory {

    @Override
    public AuthorizePayment createAuthorizePayment(Payment payment, int sequence) {
        log.info("Incoming into AuthorizePaymentFactoryImpl: {} - {}", generateJson(payment), sequence);
        AuthorizePayment authorizePayment = buildAuthorizePayment(payment, sequence);
        log.info("Outgoing from AuthorizePaymentFactoryImpl: {}", generateJson(authorizePayment));
        return authorizePayment;
    }

    private AuthorizePayment buildAuthorizePayment(Payment payment, int sequence) {
        if (payment.getPaymentMethod() == null) {
            throw new IllegalArgumentException("Método de pagamento não suportado: null");
        }
        AuthorizePayment.AuthorizePaymentBuilder builder = buildAuthorizePaymentBuilder(payment, sequence);
        return switch (payment.getPaymentMethod()) {
            case CREDIT, DEBIT -> builder.cardNumber(payment.getCardNumber()).build();
            case CASH -> builder.build();
            case PIX -> builder.pixKey(payment.getPixKey()).build();
        };
    }

    private AuthorizePayment.AuthorizePaymentBuilder buildAuthorizePaymentBuilder(Payment payment, int sequence) {
        return AuthorizePayment.builder()
                .sequence(sequence)
                .type(payment.fetchNamePaymentMethod())
                .date(DateUtil.format(payment.getPaymentDate()))
                .authorizationCode(payment.getAuthorizationCode())
                .value(payment.getValue());
    }
}