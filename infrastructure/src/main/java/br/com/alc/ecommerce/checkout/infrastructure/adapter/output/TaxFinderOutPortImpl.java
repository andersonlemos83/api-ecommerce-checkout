package br.com.alc.ecommerce.checkout.infrastructure.adapter.output;

import br.com.alc.ecommerce.checkout.core.domain.tax.TaxResponse;
import br.com.alc.ecommerce.checkout.core.exception.DefaultOutPortException;
import br.com.alc.ecommerce.checkout.core.port.output.TaxFinderOutPort;
import br.com.alc.ecommerce.checkout.infrastructure.client.TaxClient;
import br.com.alc.ecommerce.checkout.infrastructure.dto.tax.TaxResponseDto;
import io.github.resilience4j.retry.Retry;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigInteger;

import static br.com.alc.ecommerce.checkout.core.util.ObjectMapperUtil.generateJson;
import static br.com.alc.ecommerce.checkout.infrastructure.util.ConstantesUtil.TAX_FINDER_CACHE;

@Log4j2
@Component
@AllArgsConstructor
public class TaxFinderOutPortImpl implements TaxFinderOutPort {

    private final Retry retry;
    private final TaxClient taxClient;
    private final ModelMapper modelMapper;

    @Override
    @Cacheable(cacheNames = TAX_FINDER_CACHE, key = "#code", unless = "#result == null")
    public TaxResponse execute(BigInteger code) {
        log.debug("Incoming into TaxFinderOutPortImpl: {}", generateJson(code));
        return retry.executeSupplier(() -> {
            log.info("---> Request GET /findByCode: {}", code);
            TaxResponseDto taxResponseDto = findByCode(code);
            log.info("<--- Response GET /findByCode: {}", generateJson(taxResponseDto));
            log.info("Save cache {}:{} - {}", TAX_FINDER_CACHE, code, generateJson(taxResponseDto));
            TaxResponse taxResponse = modelMapper.map(taxResponseDto, TaxResponse.class);
            log.debug("Outgoing from TaxFinderOutPortImpl: {}", generateJson(taxResponse));
            return taxResponse;
        });
    }

    private TaxResponseDto findByCode(BigInteger code) {
        try {
            return taxClient.findByCode(code);
        } catch (RestClientResponseException ex) {
            throw new DefaultOutPortException(ex.getResponseBodyAsString(), ex);
        }
    }
}