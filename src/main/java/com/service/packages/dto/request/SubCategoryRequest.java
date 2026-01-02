package com.service.packages.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SubCategoryRequest {

    @NotBlank(message = "Subcategory name is required")
    @Size(min = 1, max = 255, message = "Subcategory name must be between 1 and 255 characters")
    private String name;
}