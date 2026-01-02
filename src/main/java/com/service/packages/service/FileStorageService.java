package com.service.packages.service;

import com.service.packages.dto.request.Base64Image;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@Log4j2
public class FileStorageService {

    private static final long MAX_FILE_SIZE = 3L * 1024 * 1024; // 3MB in bytes
    private static final int MAX_IMAGES = 10;
    private static final List<String> ALLOWED_EXTENSIONS = List.of("jpg", "jpeg", "png", "webp");

    @Value("${file.upload.directory:uploads/images}")
    private String uploadDirectory;

    public List<String> saveImages(List<Base64Image> images, String productId) throws IOException {
        if (images == null || images.isEmpty()) {
            return new ArrayList<>();
        }

        // Validate number of images
        if (images.size() > MAX_IMAGES) {
            throw new IllegalArgumentException("Maximum " + MAX_IMAGES + " images are allowed. You uploaded " + images.size() + " images.");
        }

        List<String> savedImagePaths = new ArrayList<>();
        Path productDir = Paths.get(uploadDirectory, productId);

        // Create product-specific directory if it doesn't exist
        if (!Files.exists(productDir)) {
            Files.createDirectories(productDir);
        }

        for (Base64Image base64Image : images) {
            if (base64Image == null || base64Image.getData() == null || base64Image.getData().trim().isEmpty()) {
                continue;
            }

            String base64Data = base64Image.getData().trim();
            
            // Remove data URI prefix if present (e.g., "data:image/jpeg;base64,")
            String base64String = base64Data;
            String imageExtension = "jpg"; // default
            
            if (base64Data.contains(",")) {
                String[] parts = base64Data.split(",");
                if (parts.length == 2) {
                    String mimeTypePart = parts[0];
                    base64String = parts[1];
                    
                    // Extract extension from MIME type
                    if (mimeTypePart.contains("image/")) {
                        String mimeType = mimeTypePart.substring(mimeTypePart.indexOf("image/") + 6);
                        if (mimeType.contains(";")) {
                            mimeType = mimeType.substring(0, mimeType.indexOf(";"));
                        }
                        imageExtension = mapMimeTypeToExtension(mimeType.trim());
                    }
                }
            }

            // Decode base64
            byte[] imageBytes;
            try {
                imageBytes = Base64.getDecoder().decode(base64String);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid base64 encoding for image data");
            }

            // Validate file size
            if (imageBytes.length > MAX_FILE_SIZE) {
                throw new IllegalArgumentException(
                        "Image exceeds maximum size of 3MB. " +
                        "File size: " + (imageBytes.length / 1024 / 1024) + "MB");
            }

            // Detect image type from file signature (magic bytes)
            String detectedExtension = detectImageType(imageBytes);
            if (detectedExtension == null) {
                throw new IllegalArgumentException(
                        "Invalid file type. Allowed types: jpg, jpeg, png, webp");
            }

            // Use detected extension if available, otherwise use MIME type extension
            String finalExtension = detectedExtension != null ? detectedExtension : imageExtension;

            // Validate extension
            if (!ALLOWED_EXTENSIONS.contains(finalExtension.toLowerCase())) {
                throw new IllegalArgumentException(
                        "Invalid file type. Allowed types: jpg, jpeg, png, webp. Detected: " + finalExtension);
            }

            // Generate unique filename
            String uniqueFilename = UUID.randomUUID().toString() + "." + finalExtension;
            Path filePath = productDir.resolve(uniqueFilename);

            // Save file
            Files.write(filePath, imageBytes);
            
            // Store relative path (e.g., "uploads/images/PROD123/uuid.jpg")
            String relativePath = Paths.get(uploadDirectory, productId, uniqueFilename).toString().replace("\\", "/");
            savedImagePaths.add(relativePath);
            
            log.info("Image saved: {}", relativePath);
        }

        return savedImagePaths;
    }

    private String mapMimeTypeToExtension(String mimeType) {
        return switch (mimeType.toLowerCase()) {
            case "jpeg", "jpg" -> "jpg";
            case "png" -> "png";
            case "webp" -> "webp";
            default -> "jpg"; // default fallback
        };
    }

    private String detectImageType(byte[] imageBytes) {
        if (imageBytes.length < 4) {
            return null;
        }

        // Check file signatures (magic bytes)
        // JPEG: FF D8 FF
        if (imageBytes.length >= 3 && 
            imageBytes[0] == (byte) 0xFF && 
            imageBytes[1] == (byte) 0xD8 && 
            imageBytes[2] == (byte) 0xFF) {
            return "jpg";
        }

        // PNG: 89 50 4E 47
        if (imageBytes.length >= 4 && 
            imageBytes[0] == (byte) 0x89 && 
            imageBytes[1] == (byte) 0x50 && 
            imageBytes[2] == (byte) 0x4E && 
            imageBytes[3] == (byte) 0x47) {
            return "png";
        }

        // WEBP: RIFF...WEBP
        if (imageBytes.length >= 12 && 
            imageBytes[0] == 'R' && 
            imageBytes[1] == 'I' && 
            imageBytes[2] == 'F' && 
            imageBytes[3] == 'F' &&
            imageBytes[8] == 'W' && 
            imageBytes[9] == 'E' && 
            imageBytes[10] == 'B' && 
            imageBytes[11] == 'P') {
            return "webp";
        }

        return null;
    }

    public void deleteProductImages(String productId) {
        try {
            Path productDir = Paths.get(uploadDirectory, productId);
            if (Files.exists(productDir)) {
                Files.walk(productDir)
                        .sorted((a, b) -> b.compareTo(a)) // Delete files before directories
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                                log.info("Deleted file: {}", path);
                            } catch (IOException e) {
                                log.error("Failed to delete file: {}", path, e);
                            }
                        });
            }
        } catch (IOException e) {
            log.error("Failed to delete product images for product: {}", productId, e);
        }
    }
}
