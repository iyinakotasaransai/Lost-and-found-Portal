package com.campus.lostfound.entity;

import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Title is required")
    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull(message = "Item type is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemType type;

    @NotNull(message = "Item category is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemStatus status = ItemStatus.OPEN;

    @NotBlank(message = "Location is required")
    @Column(nullable = false)
    private String location;

    @Column(name = "event_date")
    private LocalDateTime eventDate;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Column(name = "contact_info")
    private String contactInfo;

    @Column(name = "user_email")
    private String userEmail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public Item() {
    }

    public Item(Long id, String title, String description, ItemType type, ItemCategory category, ItemStatus status, String location, LocalDateTime eventDate, String imageUrl, String contactInfo, String userEmail, User user, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.category = category;
        this.status = status != null ? status : ItemStatus.OPEN;
        this.location = location;
        this.eventDate = eventDate;
        this.imageUrl = imageUrl;
        this.contactInfo = contactInfo;
        this.userEmail = userEmail;
        this.user = user;
        this.createdAt = createdAt;
    }

    public static ItemBuilder builder() {
        return new ItemBuilder();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ItemType getType() { return type; }
    public void setType(ItemType type) { this.type = type; }

    public ItemCategory getCategory() { return category; }
    public void setCategory(ItemCategory category) { this.category = category; }

    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public LocalDateTime getEventDate() { return eventDate; }
    public void setEventDate(LocalDateTime eventDate) { this.eventDate = eventDate; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static class ItemBuilder {
        private Long id;
        private String title;
        private String description;
        private ItemType type;
        private ItemCategory category;
        private ItemStatus status = ItemStatus.OPEN;
        private String location;
        private LocalDateTime eventDate;
        private String imageUrl;
        private String contactInfo;
        private String userEmail;
        private User user;
        private LocalDateTime createdAt;

        public ItemBuilder id(Long id) { this.id = id; return this; }
        public ItemBuilder title(String title) { this.title = title; return this; }
        public ItemBuilder description(String description) { this.description = description; return this; }
        public ItemBuilder type(ItemType type) { this.type = type; return this; }
        public ItemBuilder category(ItemCategory category) { this.category = category; return this; }
        public ItemBuilder status(ItemStatus status) { this.status = status; return this; }
        public ItemBuilder location(String location) { this.location = location; return this; }
        public ItemBuilder eventDate(LocalDateTime eventDate) { this.eventDate = eventDate; return this; }
        public ItemBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public ItemBuilder contactInfo(String contactInfo) { this.contactInfo = contactInfo; return this; }
        public ItemBuilder userEmail(String userEmail) { this.userEmail = userEmail; return this; }
        public ItemBuilder user(User user) { this.user = user; return this; }
        public ItemBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Item build() {
            return new Item(id, title, description, type, category, status, location, eventDate, imageUrl, contactInfo, userEmail, user, createdAt);
        }
    }
}
