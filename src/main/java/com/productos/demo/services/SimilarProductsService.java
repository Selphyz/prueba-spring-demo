package com.productos.demo.services;

import java.util.List;

import com.productos.demo.records.ProductDetail;

public interface SimilarProductsService {

    List<ProductDetail> findSimilar(String productId);
}
