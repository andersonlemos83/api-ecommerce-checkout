package br.com.alc.ecommerce.checkout.core.port.output;

import br.com.alc.ecommerce.checkout.core.domain.tax.TaxResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TaxFinderOutPortTest {

    @Test
    void givenSetOfCodesWhenCallingDefaultBatchExecuteThenShouldMapEachCodeToItsTaxResponse() {
        TaxFinderOutPort port = code -> TaxResponse.builder()
                .ivaCbsValue(new BigDecimal(code))
                .ivaIbsValue(BigDecimal.ONE)
                .build();

        var result = port.execute(Set.of(BigInteger.valueOf(100), BigInteger.valueOf(200)));

        assertEquals(2, result.size());
        assertEquals(BigDecimal.valueOf(100), result.get(BigInteger.valueOf(100)).getIvaCbsValue());
        assertEquals(BigDecimal.valueOf(200), result.get(BigInteger.valueOf(200)).getIvaCbsValue());
    }
}
