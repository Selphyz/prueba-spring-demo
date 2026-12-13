package com.productos.demo.api;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
class ProductApiConfiguration {

    @Bean(destroyMethod = "close")
    HttpClient productHttpClient(@Value("${products.connect-timeout}") Duration connectTimeout) {
        return HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    @Bean
    RestClient productRestClient(HttpClient productHttpClient,
            @Value("${products.base-url}") String baseUrl,
            @Value("${products.read-timeout}") Duration readTimeout) {
        var requestFactory = new JdkClientHttpRequestFactory(productHttpClient);
        requestFactory.setReadTimeout(readTimeout);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Bean(destroyMethod = "close")
    ExecutorService productDetailExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
