package com.productos.demo.api;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.function.Supplier;

import com.productos.demo.records.ProductDetail;

import jakarta.validation.Validator;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductApiClient {

    private static final ParameterizedTypeReference<List<String>> PRODUCT_IDS =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;
    private final Validator validator;

    public ProductApiClient(RestClient productRestClient, Validator validator) {
        this.client = productRestClient;
        this.validator = validator;
    }

    public List<String> similarIds(String productId) {
        List<String> ids = fetch(() -> client.get()
                .uri("/product/{productId}/similarids", productId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(PRODUCT_IDS));
        if (ids.stream().anyMatch(id -> id == null || id.isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product API returned an invalid ID");
        }
        return ids;
    }

    public ProductDetail detail(String productId) {
        ProductDetail detail = fetch(() -> client.get()
                .uri("/product/{productId}", productId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(ProductDetail.class));
        if (!validator.validate(detail).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product API returned an invalid detail");
        }
        return detail;
    }

    private <T> T fetch(Supplier<T> request) {
        try {
            T body = request.get();
            if (body == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product API returned an empty body");
            }
            return body;
        } catch (HttpClientErrorException.NotFound error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found", error);
        } catch (RestClientException error) {
            Throwable cause = error.getMostSpecificCause();
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Product API timed out", error);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product API request failed", error);
        }
    }
}
