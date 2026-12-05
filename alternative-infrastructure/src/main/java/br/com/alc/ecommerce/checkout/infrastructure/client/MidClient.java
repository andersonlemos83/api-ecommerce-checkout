package br.com.alc.ecommerce.checkout.infrastructure.client;

import br.com.alc.ecommerce.checkout.infrastructure.dto.authorize.AuthorizeSaleRequestDto;
import br.com.alc.ecommerce.checkout.infrastructure.dto.authorize.AuthorizeSaleResponseDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@HttpExchange
public interface MidClient {

    @CircuitBreaker(name = "sale-authorizer-circuitbreaker")
    @PostExchange(value = "/authorize", contentType = APPLICATION_JSON_VALUE, accept = APPLICATION_JSON_VALUE)
    AuthorizeSaleResponseDto authorize(@RequestBody AuthorizeSaleRequestDto authorizeSaleRequestDto);
}