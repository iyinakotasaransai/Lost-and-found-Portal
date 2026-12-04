package com.campus.lostfound.service;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import com.campus.lostfound.repository.ItemRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Transactional
    public Item createItem(Item item) {
        if (item.getStatus() == null) {
            item.setStatus(ItemStatus.OPEN);
        }
        return itemRepository.save(item);
    }

    public List<Item> searchItems(ItemType type, ItemCategory category, String query) {
        String searchQuery = (query != null && !query.trim().isEmpty()) ? "%" + query.trim().toLowerCase() + "%" : null;
        return itemRepository.searchItems(type, category, searchQuery);
    }

    public Optional<Item> getItemById(Long id) {
        if (id == null) return Optional.empty();
        return itemRepository.findById(id);
    }

    @Transactional
    public Item updateItemStatus(Long id, ItemStatus status) {
        if (id == null) throw new IllegalArgumentException("Item id must not be null");
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item not found with id: " + id));
        item.setStatus(status);
        return itemRepository.save(item);
    }

    /**
     * Enforces role and ownership rules for item status transitions:
     * admins may set any status; owners may reopen their own items; other users may only claim/resolve open items.
     */
    @Transactional
    public Item updateItemStatusForActor(Long id, ItemStatus newStatus, String actorEmail, boolean isAdmin) {
        if (id == null) throw new IllegalArgumentException("Item id must not be null");
        if (newStatus == null) throw new IllegalArgumentException("Status is required");

        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item not found with id: " + id));

        if (!isAdmin) {
            boolean isOwner = actorEmail != null
                    && item.getUserEmail() != null
                    && actorEmail.equalsIgnoreCase(item.getUserEmail());

            if (newStatus == ItemStatus.CLOSED) {
                throw new AccessDeniedException("Only administrators can close listings.");
            }
            if (newStatus == ItemStatus.OPEN && !isOwner) {
                throw new AccessDeniedException("Only administrators or the listing owner can reopen an item.");
            }
            if (!isOwner && item.getStatus() != ItemStatus.OPEN) {
                throw new AccessDeniedException("Only administrators or the listing owner can modify an already claimed item.");
            }
        }

        item.setStatus(newStatus);
        return itemRepository.save(item);
    }

    @Transactional
    public void deleteItem(Long id) {
        if (id == null || !itemRepository.existsById(id)) {
            throw new IllegalArgumentException("Item not found with id: " + id);
        }
        itemRepository.deleteById(id);
    }
}
