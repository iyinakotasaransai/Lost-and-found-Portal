package com.campus.lostfound.controller;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import com.campus.lostfound.service.ImageStorageService;
import com.campus.lostfound.service.ItemService;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private static final java.util.regex.Pattern SAFE_DATA_IMAGE =
            java.util.regex.Pattern.compile("^data:image/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$");

    private final ItemService itemService;
    private final ImageStorageService imageStorageService;

    public ItemController(ItemService itemService, ImageStorageService imageStorageService) {
        this.itemService = itemService;
        this.imageStorageService = imageStorageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = imageStorageService.storeImage(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("imageUrl", imageUrl));
    }

    @GetMapping("/images/{filename}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        return imageStorageService.loadImage(filename)
                .map(img -> ResponseEntity.ok()
                        .contentType(img.mediaType())
                        .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
                        .body(img.resource()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ItemResponse> createItem(
            @Valid @RequestBody CreateItemRequest request,
            Authentication authentication
    ) {
        validateImageUrl(request.imageUrl());
        LocalDateTime eventTime = request.eventDate() != null ? request.eventDate() : LocalDateTime.now();
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String ownerEmail = (isAdmin && request.userEmail() != null && !request.userEmail().isBlank())
                ? request.userEmail()
                : (authentication != null && authentication.getName() != null && authentication.getName().contains("@"))
                        ? authentication.getName()
                        : request.userEmail();

        Item item = Item.builder()
                .title(request.title())
                .description(request.description())
                .type(request.type())
                .category(request.category())
                .location(request.location())
                .eventDate(eventTime)
                .imageUrl(request.imageUrl())
                .contactInfo(request.contactInfo())
                .userEmail(ownerEmail)
                .status(ItemStatus.OPEN)
                .build();

        Item savedItem = itemService.createItem(item);
        return ResponseEntity.status(HttpStatus.CREATED).body(ItemResponse.fromItem(savedItem));
    }

    @GetMapping
    public ResponseEntity<List<ItemResponse>> getItems(
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) ItemCategory category,
            @RequestParam(required = false) String query
    ) {
        List<ItemResponse> items = itemService.searchItems(type, category, query).stream()
                .map(ItemResponse::fromItem)
                .toList();
        return ResponseEntity.ok(items);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getItemById(@PathVariable Long id) {
        return itemService.getItemById(id)
                .map(item -> ResponseEntity.ok(ItemResponse.fromItem(item)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ItemResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request,
            Authentication authentication
    ) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String actorEmail = authentication != null ? authentication.getName() : null;
        Item updatedItem = itemService.updateItemStatusForActor(id, request.status(), actorEmail, isAdmin);
        return ResponseEntity.ok(ItemResponse.fromItem(updatedItem));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long id) {
        itemService.deleteItem(id);
        return ResponseEntity.noContent().build();
    }

    private void validateImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }
        String trimmed = imageUrl.trim();
        boolean isRelativeUpload = (trimmed.startsWith("/api/items/images/") || trimmed.startsWith("/items/")) && trimmed.length() <= 255;
        boolean isHttpUrl = (trimmed.startsWith("https://") || trimmed.startsWith("http://")) && trimmed.length() <= 2048;
        boolean isSmallDataUri = trimmed.length() <= 300_000 && SAFE_DATA_IMAGE.matcher(trimmed).matches();
        if (!isRelativeUpload && !isHttpUrl && !isSmallDataUri) {
            throw new IllegalArgumentException("Invalid imageUrl format or size. Please upload an image via /api/items/upload.");
        }
    }

    public record CreateItemRequest(
            @NotBlank(message = "Title is required") String title,
            String description,
            @NotNull(message = "Item type is required") ItemType type,
            @NotNull(message = "Item category is required") ItemCategory category,
            @NotBlank(message = "Location is required") String location,
            @JsonFormat(pattern = "yyyy-MM-dd['T'HH:mm[:ss[.SSS]][XXX][X]]") LocalDateTime eventDate,
            String imageUrl,
            @Pattern(regexp = "^$|^\\+\\d{1,4}\\s?\\d{10}$", message = "Contact phone number must include a country code and 10 digits")
            String contactInfo,
            String userEmail
    ) {}

    public record StatusUpdateRequest(
            @NotNull(message = "Status is required") @JsonProperty("status") ItemStatus status
    ) {}

    public record ItemResponse(
            Long id,
            String title,
            String description,
            ItemType type,
            ItemCategory category,
            ItemStatus status,
            String location,
            LocalDateTime eventDate,
            String imageUrl,
            @Pattern(regexp = "^$|^\\+\\d{1,4}\\s?\\d{10}$", message = "Contact phone number must include a country code and 10 digits")
            String contactInfo,
            String userEmail,
            LocalDateTime createdAt
    ) {
        public static ItemResponse fromItem(Item item) {
            return new ItemResponse(
                    item.getId(),
                    item.getTitle(),
                    item.getDescription(),
                    item.getType(),
                    item.getCategory(),
                    item.getStatus(),
                    item.getLocation(),
                    item.getEventDate(),
                    item.getImageUrl(),
                    item.getContactInfo(),
                    item.getUserEmail(),
                    item.getCreatedAt()
            );
        }
    }
}
