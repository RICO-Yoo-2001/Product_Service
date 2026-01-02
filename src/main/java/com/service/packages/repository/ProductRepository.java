package com.service.packages.repository;

import com.service.packages.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.productId = :productId")
    Optional<Product> findByIdAndNotDeleted(@Param("productId") String productId);

    @Query("SELECT p FROM Product p WHERE p.deleted = false")
    List<Product> findAllNotDeleted();

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.category.categoryId = :categoryId")
    List<Product> findByCategoryId(@Param("categoryId") Long categoryId);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.subCategory.categoryId = :subCategoryId")
    List<Product> findBySubCategoryId(@Param("subCategoryId") Long subCategoryId);

    boolean existsByProductIdAndDeletedFalse(String productId);
}

