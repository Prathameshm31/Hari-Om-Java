package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ProductDto;
import com.hariom.enterprise.entity.Product;
import com.hariom.enterprise.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class ProductController {

    @Autowired
    private ProductRepository productRepository;

    @GetMapping
    public ResponseEntity<List<ProductDto>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category) {
        List<Product> products = productRepository.findAll().stream()
                .filter(p -> search == null || search.isBlank()
                        || p.getProductName().toLowerCase().contains(search.trim().toLowerCase()))
                .filter(p -> category == null || category.isBlank()
                        || (p.getCategory() != null && category.equalsIgnoreCase(p.getCategory().getName())))
                .collect(Collectors.toList());
        return ResponseEntity.ok(products.stream().map(this::toDto).collect(Collectors.toList()));
    }

    private ProductDto toDto(Product p) {
        return ProductDto.builder()
                .id(p.getId())
                .productName(p.getProductName())
                .description(p.getDescription())
                .price(p.getPrice())
                .quantity(p.getQuantity())
                .imageUrl(p.getImageUrl())
                .category(p.getCategory() != null ? p.getCategory().getName() : null)
                .brand(p.getBrand() != null ? p.getBrand().getName() : null)
                .unit(p.getUnit())
                .build();
    }
}
