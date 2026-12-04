package com.campus.lostfound.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeAndLoadImage_succeedsForValidJpeg() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[]{1, 2, 3, 4}
        );

        String url = service.storeImage(file);
        assertThat(url).startsWith("/api/items/images/").endsWith(".jpg");

        String filename = url.substring("/api/items/images/".length());
        Optional<ImageStorageService.StoredImage> loaded = service.loadImage(filename);
        assertThat(loaded).isPresent();
    }

    @Test
    void storeImage_rejectsUnsupportedMimeType() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "script.svg",
                "image/svg+xml",
                "<svg/>".getBytes()
        );

        assertThatThrownBy(() -> service.storeImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported image format");
    }

    @Test
    void loadImage_rejectsPathTraversal() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());
        assertThat(service.loadImage("../application.properties")).isEmpty();
        assertThat(service.loadImage("..\\secret.jpg")).isEmpty();
    }
}
