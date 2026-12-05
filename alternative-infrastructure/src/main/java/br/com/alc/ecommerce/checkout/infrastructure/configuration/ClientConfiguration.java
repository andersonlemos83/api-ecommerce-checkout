package br.com.alc.ecommerce.checkout.infrastructure.configuration;

import br.com.alc.ecommerce.checkout.infrastructure.client.MidClient;
import br.com.alc.ecommerce.checkout.infrastructure.client.TaxClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;

@Configuration
public class ClientConfiguration {

    @Bean
    public TaxClient taxClient(@Value("${client.tax.url}") String baseUrl) {
        var restClient = buildRestClient(baseUrl);
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(TaxClient.class);
    }

    @Bean
    public MidClient midClient(@Value("${client.mid-client.url}") String baseUrl) {
        var restClient = buildRestClient(baseUrl);
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(MidClient.class);
    }

    private RestClient buildRestClient(String baseUrl) {
        var httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }
}