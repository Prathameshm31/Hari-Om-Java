package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.PageResponse;
import com.hariom.enterprise.dto.ProductDto;
import com.hariom.enterprise.dto.ProductRequest;
import com.hariom.enterprise.dto.ProductStatsDto;
import com.hariom.enterprise.dto.UploadResponse;
import com.hariom.enterprise.entity.Brand;
import com.hariom.enterprise.entity.Category;
import com.hariom.enterprise.entity.Product;
import com.hariom.enterprise.entity.ProductStatus;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.BrandRepository;
import com.hariom.enterprise.repository.CategoryRepository;
import com.hariom.enterprise.repository.ProductRepository;
import com.hariom.enterprise.service.ProductService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Value("${app.upload.dir:${user.dir}/uploads}")
    private String uploadDir;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductDto> getAllProducts(String search, String category, String brand, String unit,
                                                   String status, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.or(cb.isFalse(root.get("isDeleted")), cb.isNull(root.get("isDeleted"))));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("productName")), like),
                        cb.like(cb.lower(root.get("description")), like)
                ));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category").get("name")), category.trim().toLowerCase()));
            }
            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("brand").get("name")), brand.trim().toLowerCase()));
            }
            if (unit != null && !unit.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("unit")), "%" + unit.trim().toLowerCase() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseStatus(status)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Product> result = productRepository.findAll(spec,
                PageRequest.of(page, safeSize, Sort.by(Sort.Direction.DESC, "createdDate")));
        return PageResponse.<ProductDto>builder()
                .content(result.getContent().stream().map(this::toDto).collect(Collectors.toList()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto getProduct(Long id) {
        return toDto(getActiveProduct(id));
    }

    @Override
    @Transactional
    public ProductDto createProduct(ProductRequest request) {
        Product product = Product.builder()
                .productName(request.getProductName().trim())
                .description(request.getProductName().trim() + " — " + request.getCategory().trim()
                        + " material supplied by Hari Om Enterprises.")
                .price(request.getPrice())
                .quantity(0)
                .unit(joinUnits(request.getUnits()))
                .category(resolveCategory(request.getCategory()))
                .brand(resolveBrand(request.getBrand()))
                .imageUrl(request.getImageUrl())
                .gst(request.getGst() != null ? request.getGst() : BigDecimal.ZERO)
                .status(parseStatus(request.getStatus()))
                .isDeleted(false)
                .build();
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductDto updateProduct(Long id, ProductRequest request) {
        Product product = getActiveProduct(id);
        product.setProductName(request.getProductName().trim());
        product.setPrice(request.getPrice());
        product.setUnit(joinUnits(request.getUnits()));
        product.setCategory(resolveCategory(request.getCategory()));
        product.setBrand(resolveBrand(request.getBrand()));
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) {
            product.setImageUrl(request.getImageUrl());
        }
        product.setGst(request.getGst() != null ? request.getGst() : BigDecimal.ZERO);
        product.setStatus(parseStatus(request.getStatus()));
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = getActiveProduct(id);
        product.setIsDeleted(true);
        product.setStatus(ProductStatus.INACTIVE);
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductStatsDto getProductStats() {
        return ProductStatsDto.builder()
                .totalProducts(productRepository.countNotDeleted())
                .activeProducts(productRepository.countNotDeletedByStatus(ProductStatus.ACTIVE))
                .inactiveProducts(productRepository.countNotDeletedByStatus(ProductStatus.INACTIVE))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getAllCategories() {
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER))
                .map(Category::getName)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UploadResponse uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("Please choose an image file to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new CustomException("Image size must not exceed 5 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new CustomException("Only JPG, PNG and WEBP images are allowed.");
        }
        String extension = switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String filename = "product-" + UUID.randomUUID() + extension;
        try {
            Path dir = Paths.get(uploadDir, "products").toAbsolutePath();
            Files.createDirectories(dir);
            Path target = dir.resolve(filename);
            file.transferTo(target);
            return UploadResponse.builder().path("/uploads/products/" + filename).build();
        } catch (IOException e) {
            throw new CustomException("Failed to save image: " + e.getMessage());
        }
    }

    private Product getActiveProduct(Long id) {
        return productRepository.findById(id)
                .filter(p -> !Boolean.TRUE.equals(p.getIsDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Category resolveCategory(String name) {
        if (name == null || name.isBlank()) {
            throw new CustomException("Category is required.");
        }
        String trimmed = name.trim();
        return categoryRepository.findByName(trimmed)
                .orElseGet(() -> categoryRepository.save(Category.builder().name(trimmed).build()));
    }

    private Brand resolveBrand(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String trimmed = name.trim();
        return brandRepository.findByName(trimmed)
                .orElseGet(() -> brandRepository.save(Brand.builder().name(trimmed).build()));
    }

    private ProductStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return ProductStatus.ACTIVE;
        try {
            return ProductStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new CustomException("Invalid status. Allowed values: ACTIVE, INACTIVE");
        }
    }

    private String joinUnits(List<String> units) {
        if (units == null || units.isEmpty()) {
            throw new CustomException("At least one unit is required.");
        }
        String joined = units.stream()
                .filter(u -> u != null && !u.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
        if (joined.isEmpty()) {
            throw new CustomException("At least one unit is required.");
        }
        return joined;
    }

    private List<String> splitUnits(String unit) {
        if (unit == null || unit.isBlank()) return new ArrayList<>();
        return java.util.Arrays.stream(unit.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());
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
                .units(splitUnits(p.getUnit()))
                .gst(p.getGst() != null ? p.getGst() : BigDecimal.ZERO)
                .status(p.getStatus() != null ? p.getStatus().name() : "ACTIVE")
                .createdDate(p.getCreatedDate() != null ? p.getCreatedDate().toString() : null)
                .build();
    }
}
