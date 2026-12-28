package com.campus.lostfound.controller;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import com.campus.lostfound.service.ImageStorageService;
import com.campus.lostfound.service.ItemService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
@Import({com.campus.lostfound.config.SecurityConfig.class, com.campus.lostfound.config.GlobalExceptionHandler.class})
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private ImageStorageService imageStorageService;

    @Test
    @WithMockUser
    void createItem_shouldSaveAndReturnWithUserEmail() throws Exception {
        Item item = Item.builder()
                .id(1L)
                .title("MacBook Air")
                .description("Silver, with sticker")
                .type(ItemType.LOST)
                .category(ItemCategory.ELECTRONICS)
                .status(ItemStatus.OPEN)
                .location("Library Floor 3")
                .eventDate(LocalDateTime.now())
                .contactInfo("+1 2345678901")
                .userEmail("student@campus.com")
                .createdAt(LocalDateTime.now())
                .build();

        when(itemService.createItem(any(Item.class))).thenReturn(item);

        String json = """
                {
                    "title": "MacBook Air",
                    "description": "Silver, with sticker",
                    "type": "LOST",
                    "category": "ELECTRONICS",
                    "location": "Library Floor 3",
                    "eventDate": "2026-11-02T10:00:00",
                    "contactInfo": "+1 2345678901",
                    "userEmail": "student@campus.com"
                }
                """;

        mockMvc.perform(post("/api/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("MacBook Air"))
                .andExpect(jsonPath("$.userEmail").value("student@campus.com"));
    }

    @Test
    @WithMockUser
    void createItem_withInvalidPayload_shouldReturnBadRequest() throws Exception {
        String invalidJson = """
                {
                    "title": "",
                    "type": "LOST",
                    "category": "ELECTRONICS",
                    "location": ""
                }
                """;

        mockMvc.perform(post("/api/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @WithMockUser
    void getItems_shouldReturnItemList() throws Exception {
        Item item = Item.builder()
                .id(10L)
                .title("Key Fob")
                .description("Found in cafeteria")
                .type(ItemType.FOUND)
                .category(ItemCategory.KEYS)
                .status(ItemStatus.OPEN)
                .location("Cafeteria")
                .userEmail("admin@campus.edu")
                .build();

        when(itemService.searchItems(eq(ItemType.FOUND), eq(null), eq(null)))
                .thenReturn(List.of(item));

        mockMvc.perform(get("/api/items?type=FOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Key Fob"))
                .andExpect(jsonPath("$[0].category").value("KEYS"));
    }

    @Test
    @WithMockUser
    void updateStatus_shouldUpdateAndReturnItem() throws Exception {
        Item item = Item.builder()
                .id(5L)
                .title("Water Bottle")
                .type(ItemType.FOUND)
                .category(ItemCategory.OTHERS)
                .status(ItemStatus.RESOLVED)
                .location("Gym")
                .build();

        when(itemService.updateItemStatusForActor(eq(5L), eq(ItemStatus.RESOLVED), eq("user"), eq(false)))
                .thenReturn(item);

        mockMvc.perform(patch("/api/items/5/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    @Test
    @WithMockUser(username = "student@campus.edu", roles = "STUDENT")
    void updateStatus_whenDeniedByService_shouldReturnForbidden() throws Exception {
        when(itemService.updateItemStatusForActor(eq(5L), eq(ItemStatus.CLOSED), eq("student@campus.edu"), eq(false)))
                .thenThrow(new AccessDeniedException("Only administrators can close listings."));

        mockMvc.perform(patch("/api/items/5/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CLOSED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only administrators can close listings."));
    }

    @Test
    void getItems_unauthenticated_shouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void deleteItem_asStudent_shouldReturnForbidden() throws Exception {
        mockMvc.perform(delete("/api/items/5").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteItem_asAdmin_shouldReturnNoContent() throws Exception {
        doNothing().when(itemService).deleteItem(5L);

        mockMvc.perform(delete("/api/items/5").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void uploadImage_shouldReturnImageUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "item.jpg", "image/jpeg", new byte[]{1, 2, 3});
        when(imageStorageService.storeImage(any())).thenReturn("/api/items/images/test-id.jpg");

        mockMvc.perform(multipart("/api/items/upload").file(file).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageUrl").value("/api/items/images/test-id.jpg"));
    }

    @Test
    @WithMockUser
    void createItem_withUnsafeImageUrl_shouldReturnBadRequest() throws Exception {
        String json = """
                {
                    "title": "Laptop",
                    "type": "LOST",
                    "category": "ELECTRONICS",
                    "location": "Library",
                    "imageUrl": "javascript:alert(1)"
                }
                """;

        mockMvc.perform(post("/api/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @WithMockUser
    void createItem_withInvalidContactPhone_shouldReturnBadRequest() throws Exception {
        String json = """
                {
                    "title": "Laptop",
                    "type": "LOST",
                    "category": "ELECTRONICS",
                    "location": "Library",
                    "contactInfo": "student@campus.com"
                }
                """;

        mockMvc.perform(post("/api/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Contact phone number must include a country code and 10 digits"));
    }
}
