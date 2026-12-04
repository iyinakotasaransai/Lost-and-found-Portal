package com.campus.lostfound.service;

import com.campus.lostfound.entity.UploadedImage;
import com.campus.lostfound.repository.UploadedImageRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ImageStorageService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile("^[a-fA-F0-9-]+\\.(jpg|png|webp|gif)$");
    private static final Map<String, String> ALLOWED_MIME_TO_EXT = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path uploadRoot;
    private final UploadedImageRepository uploadedImageRepository;
    private final boolean useDatabaseStorage;

    public ImageStorageService(String uploadDir) {
        this(uploadDir, "filesystem", (UploadedImageRepository) null);
    }

    @Autowired
    public ImageStorageService(
            @Value("${app.upload.dir:uploads}") String uploadDir,
            @Value("${app.upload.storage:database}") String storageMode,
            ObjectProvider<UploadedImageRepository> repositoryProvider
    ) {
        this(uploadDir, storageMode, repositoryProvider.getIfAvailable());
    }

    ImageStorageService(String uploadDir, String storageMode, UploadedImageRepository uploadedImageRepository) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.uploadedImageRepository = uploadedImageRepository;
        this.useDatabaseStorage = "database".equalsIgnoreCase(storageMode) && uploadedImageRepository != null;
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Image size must be 5MB or less.");
        }

        String contentType = file.getContentType();
        String normalizedType = contentType == null ? "" : contentType.trim().toLowerCase();
        String extension = ALLOWED_MIME_TO_EXT.get(normalizedType);
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported image format. Please upload JPG, PNG, WEBP, or GIF.");
        }

        String filename = UUID.randomUUID() + extension;
        try {
            if (useDatabaseStorage) {
                uploadedImageRepository.save(new UploadedImage(filename, normalizedType, file.getBytes()));
                return "/api/items/images/" + filename;
            }

            Files.createDirectories(uploadRoot);
            Path target = uploadRoot.resolve(filename).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new IllegalArgumentException("Invalid upload path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/api/items/images/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image.", ex);
        }
    }

    public Optional<StoredImage> loadImage(String filename) {
        if (filename == null || !SAFE_FILENAME_PATTERN.matcher(filename).matches()) {
            return Optional.empty();
        }

        if (useDatabaseStorage) {
            return uploadedImageRepository.findById(filename)
                    .map(img -> new StoredImage(
                            new ByteArrayResource(img.getData()),
                            MediaType.parseMediaType(img.getContentType())
                    ));
        }

        Path filePath = uploadRoot.resolve(filename).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath) || !Files.isReadable(filePath)) {
            return Optional.empty();
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return Optional.empty();
            }
            return Optional.of(new StoredImage(resource, mediaTypeForFilename(filename)));
        } catch (MalformedURLException ex) {
            return Optional.empty();
        }
    }

    private MediaType mediaTypeForFilename(String filename) {
        if (filename.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (filename.endsWith(".gif")) return MediaType.IMAGE_GIF;
        if (filename.endsWith(".webp")) return MediaType.valueOf("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    public record StoredImage(Resource resource, MediaType mediaType) {}
}
