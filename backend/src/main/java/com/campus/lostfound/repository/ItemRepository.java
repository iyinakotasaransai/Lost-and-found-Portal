package com.campus.lostfound.repository;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByType(ItemType type);

    List<Item> findByCategory(ItemCategory category);

    List<Item> findByStatus(ItemStatus status);

    @Query("SELECT i FROM Item i WHERE " +
           "(:type IS NULL OR i.type = :type) AND " +
           "(:category IS NULL OR i.category = :category) AND " +
           "(:query IS NULL OR LOWER(i.title) LIKE :query OR LOWER(i.location) LIKE :query OR (i.description IS NOT NULL AND LOWER(i.description) LIKE :query)) " +
           "ORDER BY i.createdAt DESC, i.id DESC")
    List<Item> searchItems(
            @Param("type") ItemType type,
            @Param("category") ItemCategory category,
            @Param("query") String query
    );
}
