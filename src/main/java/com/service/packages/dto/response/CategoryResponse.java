package com.service.packages.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryResponse {

    private Long categoryId;
    private String name;
    private Long parentCategoryId;
    private String parentCategoryName;
    private List<CategoryResponse> subCategories = new ArrayList<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
