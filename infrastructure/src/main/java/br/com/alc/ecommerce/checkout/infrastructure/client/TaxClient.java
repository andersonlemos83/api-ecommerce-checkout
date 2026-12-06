package br.com.alc.ecommerce.checkout.infrastructure.client;

import br.com.alc.ecommerce.checkout.infrastructure.dto.tax.TaxResponseDto;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.math.BigInteger;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@HttpExchange
public interface TaxClient {

    @GetExchange(value = "/findByCode", accept = APPLICATION_JSON_VALUE)
    TaxResponseDto findByCode(@RequestParam("code") BigInteger code);
}