package com.service.packages.controller;

import com.service.packages.dto.ApiResponse;
import com.service.packages.dto.request.CategoryDeleteRequest;
import com.service.packages.dto.request.CategoryRequest;
import com.service.packages.dto.request.SubCategoryRequest;
import com.service.packages.dto.response.CategoryResponse;
import com.service.packages.dto.response.SubCategoryCheckResponse;
import com.service.packages.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Category Management", description = "APIs for managing categories and subcategories")
public class CategoryController {

    private final CategoryService categoryService;

    @PostMapping
    @Operation(summary = "Add a new category", 
               description = "Creates a new root category (category without a parent)")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Category created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input or category name already exists")
    })
    public ResponseEntity<ApiResponse> addCategory(@Valid @RequestBody CategoryRequest request) {
        log.info("Received request to add category: {}", request.getName());
        
        // Ensure no parent category is set for root categories
        if (request.getParentCategoryId() != null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(HttpStatus.BAD_REQUEST, "Root categories cannot have a parent. Use /categories/{parentId}/subcategories endpoint to add subcategories."));
        }
        
        CategoryResponse response = categoryService.addCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED, "Category added successfully", response));
    }

    @PostMapping("/{parentId}/subcategories")
    @Operation(summary = "Add a new subcategory", 
               description = "Creates a new subcategory under the specified parent category")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Subcategory created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input or subcategory name already exists"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Parent category not found")
    })
    public ResponseEntity<ApiResponse> addSubCategory(
            @Parameter(description = "Parent Category ID", required = true)
            @PathVariable Long parentId,
            @Valid @RequestBody SubCategoryRequest request) {
        log.info("Received request to add subcategory: {} under parent category: {}", request.getName(), parentId);
        
        // Create CategoryRequest with parentId set
        CategoryRequest categoryRequest = new CategoryRequest();
        categoryRequest.setName(request.getName());
        categoryRequest.setParentCategoryId(parentId);
        
        CategoryResponse response = categoryService.addCategory(categoryRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED, "Subcategory added successfully", response));
    }

    @GetMapping
    @Operation(summary = "Get all root categories", 
               description = "Retrieves all active root categories (categories without a parent)")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categories retrieved successfully")
    })
    public ResponseEntity<ApiResponse> getAllCategories() {
        log.info("Received request to get all categories");
        List<CategoryResponse> categories = categoryService.getAllCategories();
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Categories retrieved successfully", categories));
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "Get category by ID", 
               description = "Retrieves a specific category by its ID")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Category retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<ApiResponse> getCategoryById(
            @Parameter(description = "Category ID", required = true)
            @PathVariable Long categoryId) {
        log.info("Received request to get category by id: {}", categoryId);
        CategoryResponse response = categoryService.getCategoryById(categoryId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Category retrieved successfully", response));
    }

    @GetMapping("/parent/{parentId}/subcategories")
    @Operation(summary = "Get subcategories by parent category ID", 
               description = "Retrieves all active subcategories for a given parent category ID. Returns empty list with message if no subcategories exist.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Subcategories retrieved successfully or no subcategories found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Parent category not found")
    })
    public ResponseEntity<ApiResponse> getSubCategoriesByParentId(
            @Parameter(description = "Parent Category ID", required = true)
            @PathVariable Long parentId) {
        log.info("Received request to get subcategories for parent id: {}", parentId);
        List<CategoryResponse> subCategories = categoryService.getSubCategoriesByParentId(parentId);
        
        if (subCategories.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, 
                    "There are no active subcategories related to the selected category", subCategories));
        }
        
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Subcategories retrieved successfully", subCategories));
    }

    @GetMapping("/{categoryId}/check-subcategories")
    @Operation(summary = "Check if category has subcategories", 
               description = "Checks if a category has subcategories before deletion")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Subcategory check completed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<ApiResponse> checkSubCategories(
            @Parameter(description = "Category ID", required = true)
            @PathVariable Long categoryId) {
        log.info("Received request to check subcategories for category id: {}", categoryId);
        SubCategoryCheckResponse response = categoryService.checkSubCategories(categoryId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Subcategory check completed", response));
    }

    @PostMapping("/{categoryId}")
    @Operation(summary = "Update category", 
               description = "Updates an existing active category. Can update name and parent category.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Category updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input or category name already exists"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<ApiResponse> updateCategory(
            @Parameter(description = "Category ID", required = true)
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryRequest request) {
        log.info("Received request to update category with id: {}", categoryId);
        CategoryResponse response = categoryService.updateCategory(categoryId, request);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Category updated successfully", response));
    }

    @PostMapping("/{categoryId}/delete")
    @Operation(summary = "Soft delete category", 
               description = "Performs a soft delete on a category. If category has subcategories, requires confirmation to deactivate them as well.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Category deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Category has subcategories and confirmation not provided, or category is already inactive"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<ApiResponse> deleteCategory(
            @Parameter(description = "Category ID", required = true)
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryDeleteRequest deleteRequest) {
        log.info("Received request to delete category with id: {}", categoryId);
        categoryService.deleteCategory(categoryId, deleteRequest.getDeactivateSubCategories());
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Category deleted successfully"));
    }

    @PostMapping("/{parentId}/subcategories/{subCategoryId}/delete")
    @Operation(summary = "Soft delete subcategory", 
               description = "Performs a soft delete on a subcategory. First checks if parent category is active, then shows subcategory list.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Subcategory deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Subcategory is already inactive or no active subcategories found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category or subcategory not found")
    })
    public ResponseEntity<ApiResponse> deleteSubCategory(
            @Parameter(description = "Parent Category ID", required = true)
            @PathVariable Long parentId,
            @Parameter(description = "Subcategory ID", required = true)
            @PathVariable Long subCategoryId) {
        log.info("Received request to delete subcategory with id: {} for parent category: {}", subCategoryId, parentId);
        
        // Verify parent category exists and is active
        categoryService.getCategoryById(parentId);
        
        // Get subcategories to verify the subcategory exists
        List<CategoryResponse> subCategories = categoryService.getSubCategoriesByParentId(parentId);
        
        if (subCategories.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(HttpStatus.BAD_REQUEST, "There are no active subcategories related to that category"));
        }
        
        // Check if the subcategory exists in the list
        boolean subCategoryExists = subCategories.stream()
                .anyMatch(sub -> sub.getCategoryId().equals(subCategoryId));
        
        if (!subCategoryExists) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(HttpStatus.BAD_REQUEST, "Subcategory not found in the category or is already inactive"));
        }
        
        // Delete the subcategory (service will check if it's already inactive)
        categoryService.deleteCategory(subCategoryId, true);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Subcategory deleted successfully"));
    }

    @PostMapping("/{parentId}/subcategories/{subCategoryId}")
    @Operation(summary = "Update subcategory", 
               description = "Updates a subcategory. First shows subcategory list, then allows updating data.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Subcategory updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Parent category or subcategory not found")
    })
    public ResponseEntity<ApiResponse> updateSubCategory(
            @Parameter(description = "Parent Category ID", required = true)
            @PathVariable Long parentId,
            @Parameter(description = "Subcategory ID", required = true)
            @PathVariable Long subCategoryId,
            @Valid @RequestBody CategoryRequest request) {
        log.info("Received request to update subcategory with id: {} for parent category: {}", subCategoryId, parentId);
        
        // Verify parent category exists
        categoryService.getCategoryById(parentId);
        
        // Update the subcategory
        CategoryResponse response = categoryService.updateCategory(subCategoryId, request);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Subcategory updated successfully", response));
    }
}
