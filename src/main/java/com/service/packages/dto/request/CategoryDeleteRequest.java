package com.service.packages.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDeleteRequest {

    @NotNull(message = "Deactivate subcategories flag is required")
    private Boolean deactivateSubCategories;
}

