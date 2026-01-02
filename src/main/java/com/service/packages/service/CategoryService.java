package com.service.packages.service;

import com.service.packages.dto.request.CategoryRequest;
import com.service.packages.dto.response.CategoryResponse;
import com.service.packages.dto.response.SubCategoryCheckResponse;
import com.service.packages.entity.Category;
import com.service.packages.exception.ResourceNotFoundException;
import com.service.packages.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Log4j2
public class CategoryService {

    private static final String CATEGORY_NOT_FOUND_MESSAGE = "Category not found with id: ";
    private static final String PARENT_CATEGORY_NOT_FOUND_MESSAGE = "Parent category not found with id: ";

    private final CategoryRepository categoryRepository;

    @Transactional
    public CategoryResponse addCategory(CategoryRequest request) {
        log.info("Adding new category: {}", request.getName());

        // Check if category with same name already exists
        if (categoryRepository.existsByNameAndDeletedFalse(request.getName())) {
            throw new IllegalArgumentException("Category with name '" + request.getName() + "' already exists");
        }

        Category category = new Category();
        category.setName(request.getName());
        category.setDeleted(false);

        // Set parent category if provided
        if (request.getParentCategoryId() != null) {
            Category parentCategory = categoryRepository.findByIdAndNotDeleted(request.getParentCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(PARENT_CATEGORY_NOT_FOUND_MESSAGE + request.getParentCategoryId()));
            category.setParentCategory(parentCategory);
        }

        Category savedCategory = categoryRepository.save(category);
        log.info("Category added successfully with id: {}", savedCategory.getCategoryId());

        return mapToResponse(savedCategory);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        log.info("Fetching all categories");
        List<Category> categories = categoryRepository.findAllNotDeleted();
        return categories.stream()
                .filter(c -> c.getParentCategory() == null) // Only root categories
                .map(this::mapToResponseWithSubCategories)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getSubCategoriesByParentId(Long parentId) {
        log.info("Fetching subcategories for parent category id: {}", parentId);

        // Verify parent category exists
        categoryRepository.findByIdAndNotDeleted(parentId)
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORY_NOT_FOUND_MESSAGE + parentId));

        List<Category> subCategories = categoryRepository.findByParentCategoryId(parentId);
        
        if (subCategories.isEmpty()) {
            // Return empty list - client will handle the message
            return List.of();
        }
        
        return subCategories.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long categoryId) {
        log.info("Fetching category by id: {}", categoryId);
        Category category = categoryRepository.findByIdAndNotDeleted(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORY_NOT_FOUND_MESSAGE + categoryId));
        return mapToResponseWithSubCategories(category);
    }

    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest request) {
        log.info("Updating category with id: {}", categoryId);

        Category category = categoryRepository.findByIdAndNotDeleted(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORY_NOT_FOUND_MESSAGE + categoryId));

        // Check if name is being changed and if new name already exists
        if (!category.getName().equals(request.getName()) && 
            categoryRepository.existsByNameAndDeletedFalse(request.getName())) {
            throw new IllegalArgumentException("Category with name '" + request.getName() + "' already exists");
        }

        category.setName(request.getName());
        // Update parent category if provided
        if (request.getParentCategoryId() != null) {
            if (request.getParentCategoryId().equals(categoryId)) {
                throw new IllegalArgumentException("Category cannot be its own parent");
            }
            Category parentCategory = categoryRepository.findByIdAndNotDeleted(request.getParentCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(PARENT_CATEGORY_NOT_FOUND_MESSAGE + request.getParentCategoryId()));
            category.setParentCategory(parentCategory);
        } else {
            category.setParentCategory(null);
        }

        Category updatedCategory = categoryRepository.save(category);
        log.info("Category updated successfully with id: {}", updatedCategory.getCategoryId());

        return mapToResponseWithSubCategories(updatedCategory);
    }

    @Transactional(readOnly = true)
    public SubCategoryCheckResponse checkSubCategories(Long categoryId) {
        log.info("Checking subcategories for category id: {}", categoryId);
        
        Category category = categoryRepository.findByIdAndNotDeleted(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORY_NOT_FOUND_MESSAGE + categoryId));

        List<Category> subCategories = categoryRepository.findByParentCategoryId(categoryId);
        boolean hasSubCategories = !subCategories.isEmpty();
        
        SubCategoryCheckResponse response = new SubCategoryCheckResponse();
        response.setCategoryId(category.getCategoryId());
        response.setCategoryName(category.getName());
        response.setHasSubCategories(hasSubCategories);
        response.setSubCategoryCount(subCategories.size());
        
        if (hasSubCategories) {
            List<CategoryResponse> subCategoryResponses = subCategories.stream()
                    .map(this::mapToResponse)
                    .toList();
            response.setSubCategories(subCategoryResponses);
        }
        
        return response;
    }

    @Transactional
    public void deleteCategory(Long categoryId, Boolean deactivateSubCategories) {
        log.info("Soft deleting category with id: {}, deactivateSubCategories: {}", categoryId, deactivateSubCategories);

        Category category = categoryRepository.findByIdAndNotDeleted(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORY_NOT_FOUND_MESSAGE + categoryId));

        // Check if category is already inactive
        if (Boolean.TRUE.equals(category.getDeleted())) {
            throw new IllegalArgumentException("Category is already inactive. No need to delete.");
        }

        // Check if category has subcategories
        List<Category> subCategories = categoryRepository.findByParentCategoryId(categoryId);
        if (!subCategories.isEmpty() && !deactivateSubCategories) {
            throw new IllegalArgumentException("Category has subcategories. Please confirm to deactivate them as well.");
        }

        // Soft delete the category and all its subcategories recursively if confirmed
        if (deactivateSubCategories && !subCategories.isEmpty()) {
            softDeleteCategoryRecursive(categoryId);
        }
        
        category.setDeleted(true);
        categoryRepository.save(category);

        log.info("Category soft deleted successfully with id: {}", categoryId);
    }

    private void softDeleteCategoryRecursive(Long categoryId) {
        // Get all subcategories including deleted ones for recursive deletion
        List<Category> subCategories = categoryRepository.findAllByParentCategoryIdIncludingDeleted(categoryId);
        for (Category subCategory : subCategories) {
            if (Boolean.FALSE.equals(subCategory.getDeleted())) {
                // Recursively delete subcategories first
                softDeleteCategoryRecursive(subCategory.getCategoryId());
                subCategory.setDeleted(true);
                categoryRepository.save(subCategory);
            }
        }
    }

    private CategoryResponse mapToResponse(Category category) {
        CategoryResponse response = new CategoryResponse();
        response.setCategoryId(category.getCategoryId());
        response.setName(category.getName());
        if (category.getParentCategory() != null) {
            response.setParentCategoryId(category.getParentCategory().getCategoryId());
            response.setParentCategoryName(category.getParentCategory().getName());
        }
        response.setCreatedAt(category.getCreatedAt());
        response.setUpdatedAt(category.getUpdatedAt());
        return response;
    }

    private CategoryResponse mapToResponseWithSubCategories(Category category) {
        CategoryResponse response = mapToResponse(category);
        
        // Recursively map subcategories
        if (category.getSubCategories() != null && !category.getSubCategories().isEmpty()) {
            List<CategoryResponse> subCategoryResponses = category.getSubCategories().stream()
                    .filter(sub -> Boolean.FALSE.equals(sub.getDeleted()))
                    .map(this::mapToResponseWithSubCategories)
                    .toList();
            response.setSubCategories(subCategoryResponses);
        }
        
        return response;
    }
}

