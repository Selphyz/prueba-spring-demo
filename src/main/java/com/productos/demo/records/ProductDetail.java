package com.productos.demo.records;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ProductDetail(
        @NotEmpty String id,
        @NotEmpty String name,
        @NotNull BigDecimal price,
        @NotNull Boolean availability) {
}
