package com.productos.demo.services;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import com.productos.demo.api.ProductApiClient;
import com.productos.demo.records.ProductDetail;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SimilarProductsServiceImpl implements SimilarProductsService {

    private final ProductApiClient products;
    private final ExecutorService executor;

    public SimilarProductsServiceImpl(ProductApiClient products, ExecutorService productDetailExecutor) {
        this.products = products;
        this.executor = productDetailExecutor;
    }

    @Override
    public List<ProductDetail> findSimilar(String productId) {
        var requests = products.similarIds(productId).stream()
                .distinct()
                .map(id -> CompletableFuture.supplyAsync(() -> loadDetail(id), executor))
                .toList();

        List<ProductDetail> details = new ArrayList<>();
        ResponseStatusException failure = null;
        for (var request : requests) {
            DetailResult result = request.join();
            if (result.detail() != null) {
                details.add(result.detail());
            } else if (failure == null) {
                failure = result.failure();
            }
        }
        if (details.isEmpty() && failure != null) {
            throw failure;
        }
        return details;
    }

    private DetailResult loadDetail(String productId) {
        try {
            return new DetailResult(products.detail(productId), null);
        } catch (ResponseStatusException error) {
            if (error.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                return new DetailResult(null, null);
            }
            return new DetailResult(null, error);
        }
    }

    private record DetailResult(ProductDetail detail, ResponseStatusException failure) {}
}
