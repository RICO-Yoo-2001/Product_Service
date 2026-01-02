package com.service.packages.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SubCategoryCheckResponse {

    private Long categoryId;
    private String categoryName;
    private Boolean hasSubCategories;
    private Integer subCategoryCount;
    private List<CategoryResponse> subCategories;
}

