package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.PageResponse;
import com.hariom.enterprise.dto.ProductDto;
import com.hariom.enterprise.dto.ProductRequest;
import com.hariom.enterprise.dto.ProductStatsDto;
import com.hariom.enterprise.dto.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductService {

    PageResponse<ProductDto> getAllProducts(String search, String category, String brand, String unit,
                                            String status, int page, int size);

    ProductDto getProduct(Long id);

    ProductDto createProduct(ProductRequest request);

    ProductDto updateProduct(Long id, ProductRequest request);

    void deleteProduct(Long id);

    ProductStatsDto getProductStats();

    List<String> getAllCategories();

    UploadResponse uploadImage(MultipartFile file);
}
