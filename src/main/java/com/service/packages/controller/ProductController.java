package com.service.packages.controller;

import com.service.packages.dto.ApiResponse;
import com.service.packages.dto.request.ProductCreateRequest;
import com.service.packages.dto.request.ProductRequest;
import com.service.packages.dto.response.ProductResponse;
import com.service.packages.service.ProductService;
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

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Product Management", description = "APIs for managing products")
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @Operation(summary = "Add a new product with base64 encoded images", 
               description = "Creates a new product with JSON body containing base64 encoded images. " +
                       "First checks if product ID exists. Validates all fields including images " +
                       "(0-10 images, max 3MB each, jpg/jpeg/png/webp only). " +
                       "Images should be base64 encoded strings in the 'images' array. " +
                       "Each image can include data URI prefix (e.g., 'data:image/jpeg;base64,...') or just the base64 string.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Product created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input, product ID already exists, or image validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category or subcategory not found")
    })
    public ResponseEntity<ApiResponse> addProduct(@Valid @RequestBody ProductCreateRequest request) throws IOException {
        log.info("Received request to add product with base64 images: {}", request.getProductId());
        ProductResponse response = productService.addProductWithImages(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED, "Product added successfully", response));
    }

    @GetMapping
    @Operation(summary = "Get all active products", 
               description = "Retrieves all active products")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products retrieved successfully")
    })
    public ResponseEntity<ApiResponse> getAllProducts() {
        log.info("Received request to get all products");
        List<ProductResponse> products = productService.getAllProducts();
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Products retrieved successfully", products));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get product by ID", 
               description = "Retrieves a specific product by its ID. Checks if product is active.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found or inactive")
    })
    public ResponseEntity<ApiResponse> getProductById(
            @Parameter(description = "Product ID", required = true)
            @PathVariable String productId) {
        log.info("Received request to get product by id: {}", productId);
        ProductResponse response = productService.getProductById(productId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Product retrieved successfully", response));
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Get products by category", 
               description = "Retrieves all active products for a given category")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<ApiResponse> getProductsByCategory(
            @Parameter(description = "Category ID", required = true)
            @PathVariable Long categoryId) {
        log.info("Received request to get products by category id: {}", categoryId);
        List<ProductResponse> products = productService.getProductsByCategory(categoryId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Products retrieved successfully", products));
    }

    @GetMapping("/subcategory/{subCategoryId}")
    @Operation(summary = "Get products by subcategory", 
               description = "Retrieves all active products for a given subcategory")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Subcategory not found")
    })
    public ResponseEntity<ApiResponse> getProductsBySubCategory(
            @Parameter(description = "Subcategory ID", required = true)
            @PathVariable Long subCategoryId) {
        log.info("Received request to get products by subcategory id: {}", subCategoryId);
        List<ProductResponse> products = productService.getProductsBySubCategory(subCategoryId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Products retrieved successfully", products));
    }

    @PostMapping("/{productId}")
    @Operation(summary = "Update product", 
               description = "Updates an existing product. Validates all fields.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found or inactive")
    })
    public ResponseEntity<ApiResponse> updateProduct(
            @Parameter(description = "Product ID", required = true)
            @PathVariable String productId,
            @Valid @RequestBody ProductRequest request) {
        log.info("Received request to update product with id: {}", productId);
        ProductResponse response = productService.updateProduct(productId, request);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Product updated successfully", response));
    }

    @PostMapping("/{productId}/delete")
    @Operation(summary = "Soft delete product", 
               description = "Performs a soft delete on a product (sets to inactive)")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Product is already inactive")
    })
    public ResponseEntity<ApiResponse> deleteProduct(
            @Parameter(description = "Product ID", required = true)
            @PathVariable String productId) {
        log.info("Received request to delete product with id: {}", productId);
        productService.deleteProduct(productId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, "Product deleted successfully"));
    }
}

