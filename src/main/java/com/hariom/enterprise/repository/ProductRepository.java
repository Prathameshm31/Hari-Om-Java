package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Product;
import com.hariom.enterprise.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Query("SELECT COUNT(p) FROM Product p WHERE p.isDeleted = false OR p.isDeleted IS NULL")
    long countNotDeleted();

    @Query("SELECT COUNT(p) FROM Product p WHERE (p.isDeleted = false OR p.isDeleted IS NULL) AND p.status = :status")
    long countNotDeletedByStatus(@Param("status") ProductStatus status);
}
