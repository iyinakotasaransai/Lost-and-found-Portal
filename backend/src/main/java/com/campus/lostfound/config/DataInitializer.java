package com.campus.lostfound.config;

import com.campus.lostfound.entity.Item;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.ItemCategory;
import com.campus.lostfound.enums.ItemStatus;
import com.campus.lostfound.enums.ItemType;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.repository.ItemRepository;
import com.campus.lostfound.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(ItemRepository itemRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Seed default Admin and Student accounts
        if (userRepository.count() == 0) {
            User admin = User.builder()
                    .fullName("Campus Security Admin")
                    .collegeEmail("admin@campus.edu")
                    .rollNumber("ADMIN001")
                    .mobileNumber("+1 (555) 019-9000")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .status(UserStatus.ACTIVE)
                    .verifiedBadge(true)
                    .build();

            User student = User.builder()
                    .fullName("Alex Morgan")
                    .collegeEmail("student@campus.edu")
                    .rollNumber("STU2026")
                    .mobileNumber("+1 (555) 019-2834")
                    .passwordHash(passwordEncoder.encode("student123"))
                    .role(Role.STUDENT)
                    .status(UserStatus.ACTIVE)
                    .verifiedBadge(true)
                    .build();

            userRepository.saveAll(List.of(admin, student));
        }

        if (itemRepository.count() == 0) {
            Item item1 = Item.builder()
                    .title("MacBook Pro M2 Space Gray")
                    .description("Left in Library 2nd floor silent study area near window desk #14. Has a carbon fiber sticker on back.")
                    .type(ItemType.LOST)
                    .category(ItemCategory.ELECTRONICS)
                    .status(ItemStatus.OPEN)
                    .location("Main Library 2nd Floor")
                    .eventDate(LocalDateTime.now().minusDays(2))
                    .imageUrl("https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=800&q=80")
                    .contactInfo("+1 (555) 019-2834 / student@campus.edu")
                    .userEmail("student@campus.edu")
                    .build();

            Item item2 = Item.builder()
                    .title("Car Key with Leather Fob")
                    .description("Found Toyota key fob with a dark brown leather keychain near Student Union Cafeteria entrance.")
                    .type(ItemType.FOUND)
                    .category(ItemCategory.KEYS)
                    .status(ItemStatus.OPEN)
                    .location("Student Union Cafeteria")
                    .eventDate(LocalDateTime.now().minusDays(1))
                    .imageUrl("https://images.unsplash.com/photo-1583485088034-697b5bc54ccd?auto=format&fit=crop&w=800&q=80")
                    .contactInfo("Campus Security Desk (Ext 4002)")
                    .userEmail("admin@campus.edu")
                    .build();

            Item item3 = Item.builder()
                    .title("Black North Face Backpack")
                    .description("Contains notebooks, calculator, and a blue water bottle. Found on sports ground bleachers.")
                    .type(ItemType.FOUND)
                    .category(ItemCategory.CLOTHING)
                    .status(ItemStatus.OPEN)
                    .location("Sports Complex Field")
                    .eventDate(LocalDateTime.now().minusDays(3))
                    .imageUrl("https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80")
                    .contactInfo("sports.desk@campus.edu")
                    .userEmail("sports@campus.edu")
                    .build();

            Item item4 = Item.builder()
                    .title("AirPods Pro 2nd Gen Case")
                    .description("White charging case with engraving 'Sam'. Lost during afternoon lectures in Science Hall.")
                    .type(ItemType.LOST)
                    .category(ItemCategory.ELECTRONICS)
                    .status(ItemStatus.OPEN)
                    .location("Science Hall Room 302")
                    .eventDate(LocalDateTime.now().minusHours(5))
                    .imageUrl("https://images.unsplash.com/photo-1600294037681-c80b4cb5b434?auto=format&fit=crop&w=800&q=80")
                    .contactInfo("student@campus.edu")
                    .userEmail("student@campus.edu")
                    .build();

            Item item5 = Item.builder()
                    .title("Campus Student ID Card")
                    .description("Student ID card belonging to Emily Davis (Class of 2027). Handed to front desk.")
                    .type(ItemType.FOUND)
                    .category(ItemCategory.DOCUMENTS)
                    .status(ItemStatus.OPEN)
                    .location("Administration Block")
                    .eventDate(LocalDateTime.now().minusHours(2))
                    .imageUrl("https://images.unsplash.com/photo-1578632767115-351597cf2477?auto=format&fit=crop&w=800&q=80")
                    .contactInfo("admin.frontdesk@campus.edu")
                    .userEmail("admin@campus.edu")
                    .build();

            itemRepository.saveAll(List.of(item1, item2, item3, item4, item5));
        }
    }
}
