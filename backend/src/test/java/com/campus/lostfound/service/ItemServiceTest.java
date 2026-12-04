package com.campus.lostfound.service;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import com.campus.lostfound.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(itemRepository);
    }

    @Test
    void updateItemStatusForActor_nonOwnerCannotCloseItem() {
        Item item = Item.builder()
                .id(1L)
                .title("Laptop")
                .type(ItemType.LOST)
                .category(ItemCategory.ELECTRONICS)
                .status(ItemStatus.OPEN)
                .location("Library")
                .userEmail("owner@campus.edu")
                .build();

        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> itemService.updateItemStatusForActor(1L, ItemStatus.CLOSED, "other@campus.edu", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateItemStatusForActor_nonOwnerCannotReopenOtherUsersItem() {
        Item item = Item.builder()
                .id(1L)
                .title("Laptop")
                .type(ItemType.LOST)
                .category(ItemCategory.ELECTRONICS)
                .status(ItemStatus.RESOLVED)
                .location("Library")
                .userEmail("owner@campus.edu")
                .build();

        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> itemService.updateItemStatusForActor(1L, ItemStatus.OPEN, "other@campus.edu", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateItemStatusForActor_ownerCanReopenOwnItem() {
        Item item = Item.builder()
                .id(1L)
                .title("Laptop")
                .type(ItemType.LOST)
                .category(ItemCategory.ELECTRONICS)
                .status(ItemStatus.RESOLVED)
                .location("Library")
                .userEmail("owner@campus.edu")
                .build();

        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

        Item updated = itemService.updateItemStatusForActor(1L, ItemStatus.OPEN, "owner@campus.edu", false);

        assertThat(updated.getStatus()).isEqualTo(ItemStatus.OPEN);
    }

    @Test
    void updateItemStatusForActor_adminCanCloseAnyItem() {
        Item item = Item.builder()
                .id(1L)
                .title("Laptop")
                .type(ItemType.LOST)
                .category(ItemCategory.ELECTRONICS)
                .status(ItemStatus.OPEN)
                .location("Library")
                .userEmail("owner@campus.edu")
                .build();

        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

        Item updated = itemService.updateItemStatusForActor(1L, ItemStatus.CLOSED, "admin@campus.edu", true);

        assertThat(updated.getStatus()).isEqualTo(ItemStatus.CLOSED);
    }
}
