package com.campus.lostfound.service;

import com.campus.lostfound.entity.UploadedImage;
import com.campus.lostfound.repository.UploadedImageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    @Test
    void databaseStorageMode_persistsAndLoadsImage() throws Exception {
        UploadedImageRepository repo = mock(UploadedImageRepository.class);
        when(repo.save(any(UploadedImage.class))).thenAnswer(inv -> inv.getArgument(0));
        ImageStorageService service = new ImageStorageService(tempDir.toString(), "database", repo);

        MockMultipartFile file = new MockMultipartFile("file", "pic.png", "image/png", new byte[]{9, 8, 7});
        String url = service.storeImage(file);
        String filename = url.substring("/api/items/images/".length());

        when(repo.findById(filename)).thenReturn(Optional.of(new UploadedImage(filename, "image/png", new byte[]{9, 8, 7})));
        Optional<ImageStorageService.StoredImage> loaded = service.loadImage(filename);

        assertThat(loaded).isPresent();
        assertThat(loaded.get().resource().getContentAsByteArray()).containsExactly(9, 8, 7);
    }
}
