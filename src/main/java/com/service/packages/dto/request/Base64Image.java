package com.service.packages.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Base64Image {

    @NotBlank(message = "Base64 image data is required")
    private String data; // Base64 encoded image string (with or without data URI prefix)
}

