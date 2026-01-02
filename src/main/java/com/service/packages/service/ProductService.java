package com.service.packages.service;

import com.service.packages.dto.request.ProductCreateRequest;
import com.service.packages.dto.request.ProductRequest;
import com.service.packages.dto.response.ProductResponse;
import com.service.packages.entity.Category;
import com.service.packages.entity.Product;
import com.service.packages.exception.ResourceNotFoundException;
import com.service.packages.repository.CategoryRepository;
import com.service.packages.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Log4j2
public class ProductService {

    private static final String PRODUCT_NOT_FOUND_MESSAGE = "Product not found with id: ";
    private static final String PRODUCT_ALREADY_EXISTS_MESSAGE = "Product with ID '";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public ProductResponse addProduct(ProductRequest request) {
        log.info("Adding new product: {}", request.getProductId());

        // Check if product ID already exists
        if (productRepository.existsByProductIdAndDeletedFalse(request.getProductId())) {
            throw new IllegalArgumentException(PRODUCT_ALREADY_EXISTS_MESSAGE + request.getProductId() + "' already exists and cannot be used");
        }

        Product product = new Product();
        product.setProductId(request.getProductId());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setValue(request.getValue());
        product.setDeleted(false);

        // Set category
        Category category = categoryRepository.findByIdAndNotDeleted(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));
        product.setCategory(category);

        // Set subcategory if provided
        if (request.getSubCategoryId() != null) {
            Category subCategory = categoryRepository.findByIdAndNotDeleted(request.getSubCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + request.getSubCategoryId()));
            // Validate that subcategory belongs to the category
            if (!subCategory.getParentCategory().getCategoryId().equals(category.getCategoryId())) {
                throw new IllegalArgumentException("Subcategory does not belong to the selected category");
            }
            product.setSubCategory(subCategory);
        }

        // Set images (can be empty, 1, or many) - for URL-based images
        if (request.getImages() != null) {
            product.setImages(request.getImages());
        }

        Product savedProduct = productRepository.save(product);
        log.info("Product added successfully with id: {}", savedProduct.getProductId());

        return mapToResponse(savedProduct);
    }

    @Transactional
    public ProductResponse addProductWithImages(ProductCreateRequest request) throws IOException {
        log.info("Adding new product with images: {}", request.getProductId());

        // Check if product ID already exists
        if (productRepository.existsByProductIdAndDeletedFalse(request.getProductId())) {
            throw new IllegalArgumentException(PRODUCT_ALREADY_EXISTS_MESSAGE + request.getProductId() + "' already exists and cannot be used");
        }

        Product product = new Product();
        product.setProductId(request.getProductId());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setValue(request.getValue());
        product.setDeleted(false);

        // Set category
        Category category = categoryRepository.findByIdAndNotDeleted(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));
        product.setCategory(category);

        // Set subcategory if provided
        if (request.getSubCategoryId() != null) {
            Category subCategory = categoryRepository.findByIdAndNotDeleted(request.getSubCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + request.getSubCategoryId()));
            // Validate that subcategory belongs to the category
            if (!subCategory.getParentCategory().getCategoryId().equals(category.getCategoryId())) {
                throw new IllegalArgumentException("Subcategory does not belong to the selected category");
            }
            product.setSubCategory(subCategory);
        }

        // Save images and get their paths
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            List<String> imagePaths = fileStorageService.saveImages(request.getImages(), request.getProductId());
            product.setImages(imagePaths);
        }

        Product savedProduct = productRepository.save(product);
        log.info("Product added successfully with id: {}", savedProduct.getProductId());

        return mapToResponse(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        log.info("Fetching all active products");
        List<Product> products = productRepository.findAllNotDeleted();
        return products.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(String productId) {
        log.info("Fetching product by id: {}", productId);
        Product product = productRepository.findByIdAndNotDeleted(productId)
                .orElseThrow(() -> new ResourceNotFoundException(PRODUCT_NOT_FOUND_MESSAGE + productId));
        return mapToResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(Long categoryId) {
        log.info("Fetching products by category id: {}", categoryId);
        
        // Verify category exists
        categoryRepository.findByIdAndNotDeleted(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        List<Product> products = productRepository.findByCategoryId(categoryId);
        return products.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsBySubCategory(Long subCategoryId) {
        log.info("Fetching products by subcategory id: {}", subCategoryId);
        
        // Verify subcategory exists
        categoryRepository.findByIdAndNotDeleted(subCategoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + subCategoryId));

        List<Product> products = productRepository.findBySubCategoryId(subCategoryId);
        return products.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public ProductResponse updateProduct(String productId, ProductRequest request) {
        log.info("Updating product with id: {}", productId);

        Product product = productRepository.findByIdAndNotDeleted(productId)
                .orElseThrow(() -> new ResourceNotFoundException(PRODUCT_NOT_FOUND_MESSAGE + productId + " or product is inactive"));

        // Update product details
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setValue(request.getValue());

        // Update category
        Category category = categoryRepository.findByIdAndNotDeleted(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));
        product.setCategory(category);

        // Update subcategory if provided
        if (request.getSubCategoryId() != null) {
            Category subCategory = categoryRepository.findByIdAndNotDeleted(request.getSubCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + request.getSubCategoryId()));
            if (!subCategory.getParentCategory().getCategoryId().equals(category.getCategoryId())) {
                throw new IllegalArgumentException("Subcategory does not belong to the selected category");
            }
            product.setSubCategory(subCategory);
        } else {
            product.setSubCategory(null);
        }

        // Update images
        if (request.getImages() != null) {
            product.setImages(request.getImages());
        }

        Product updatedProduct = productRepository.save(product);
        log.info("Product updated successfully with id: {}", updatedProduct.getProductId());

        return mapToResponse(updatedProduct);
    }

    @Transactional
    public void deleteProduct(String productId) {
        log.info("Soft deleting product with id: {}", productId);

        Product product = productRepository.findByIdAndNotDeleted(productId)
                .orElseThrow(() -> new ResourceNotFoundException(PRODUCT_NOT_FOUND_MESSAGE + productId));

        if (Boolean.TRUE.equals(product.getDeleted())) {
            throw new IllegalArgumentException("Product is already inactive");
        }

        product.setDeleted(true);
        productRepository.save(product);

        log.info("Product soft deleted successfully with id: {}", productId);
    }

    private ProductResponse mapToResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setProductId(product.getProductId());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setValue(product.getValue());
        
        if (product.getCategory() != null) {
            response.setCategoryId(product.getCategory().getCategoryId());
            response.setCategoryName(product.getCategory().getName());
        }
        
        if (product.getSubCategory() != null) {
            response.setSubCategoryId(product.getSubCategory().getCategoryId());
            response.setSubCategoryName(product.getSubCategory().getName());
        }
        
        if (product.getImages() != null) {
            response.setImages(product.getImages());
        }
        
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        return response;
    }
}

