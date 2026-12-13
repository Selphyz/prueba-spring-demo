package com.productos.demo.controllers;

import java.util.List;

import com.productos.demo.records.ProductDetail;
import com.productos.demo.services.SimilarProductsService;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SimilarProductsController {

    private final SimilarProductsService service;

    public SimilarProductsController(SimilarProductsService service) {
        this.service = service;
    }

    @GetMapping(path = "/product/{productId}/similar", produces = MediaType.APPLICATION_JSON_VALUE)
    List<ProductDetail> similarProducts(@PathVariable String productId) {
        return service.findSimilar(productId);
    }
}
