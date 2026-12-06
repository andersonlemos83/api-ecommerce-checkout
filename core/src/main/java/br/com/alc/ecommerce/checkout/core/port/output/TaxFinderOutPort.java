package br.com.alc.ecommerce.checkout.core.port.output;

import br.com.alc.ecommerce.checkout.core.domain.tax.TaxResponse;

import java.math.BigInteger;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public interface TaxFinderOutPort {

    TaxResponse execute(BigInteger code);

    default Map<BigInteger, TaxResponse> execute(Set<BigInteger> codes) {
        return codes.stream()
                .collect(Collectors.toMap(Function.identity(), this::execute));
    }

}