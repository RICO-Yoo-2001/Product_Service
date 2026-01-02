package com.service.packages.repository;

import com.service.packages.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("SELECT c FROM Category c WHERE c.deleted = false AND c.parentCategory IS NULL")
    List<Category> findAllRootCategories();

    @Query("SELECT c FROM Category c WHERE c.deleted = false AND c.parentCategory IS NOT NULL AND c.parentCategory.categoryId = :parentId AND c.parentCategory.deleted = false")
    List<Category> findByParentCategoryId(@Param("parentId") Long parentId);
    
    @Query("SELECT c FROM Category c WHERE c.parentCategory IS NOT NULL AND c.parentCategory.categoryId = :parentId")
    List<Category> findAllByParentCategoryIdIncludingDeleted(@Param("parentId") Long parentId);

    @Query("SELECT c FROM Category c WHERE c.deleted = false AND c.categoryId = :categoryId")
    Optional<Category> findByIdAndNotDeleted(@Param("categoryId") Long categoryId);

    @Query("SELECT c FROM Category c WHERE c.deleted = false")
    List<Category> findAllNotDeleted();

    boolean existsByNameAndDeletedFalse(String name);
}

