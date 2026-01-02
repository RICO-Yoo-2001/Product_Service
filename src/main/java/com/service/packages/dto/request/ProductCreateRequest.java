package com.service.packages.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductCreateRequest {

    @NotBlank(message = "Product ID is required")
    @Size(max = 100, message = "Product ID must not exceed 100 characters")
    private String productId;

    @NotBlank(message = "Product name is required")
    @Size(max = 255, message = "Product name must not exceed 255 characters")
    private String name;

    private String description;

    @NotNull(message = "Product value is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Product value must be greater than 0")
    @Digits(integer = 17, fraction = 2, message = "Product value must be a valid number with up to 2 decimal places")
    private BigDecimal value;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    private Long subCategoryId;

    // Images are optional, validation handled in service
    @Valid
    private List<Base64Image> images;
}

