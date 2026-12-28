package com.campus.lostfound.service;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void updateUserStatus_preservesExistingPasswordHash() {
        String originalHash = passwordEncoder.encode("student123");
        User existing = User.builder()
                .id(2L)
                .fullName("Alex Morgan")
                .rollNumber("STU2026")
                .collegeEmail("student@campus.edu")
                .passwordHash(originalHash)
                .role(Role.STUDENT)
                .status(UserStatus.PENDING_APPROVAL)
                .verifiedBadge(false)
                .build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = userService.updateUserStatus(2L, UserStatus.ACTIVE, true, null);

        assertThat(updated.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(updated.isVerifiedBadge()).isTrue();
        assertThat(updated.getPasswordHash()).isEqualTo(originalHash);
        assertThat(passwordEncoder.matches("student123", updated.getPasswordHash())).isTrue();
    }

    @Test
    void updateUser_withSamePasswordHash_doesNotDoubleEncode() {
        String originalHash = passwordEncoder.encode("student123");
        User existing = User.builder()
                .id(2L)
                .fullName("Alex Morgan")
                .rollNumber("STU2026")
                .collegeEmail("student@campus.edu")
                .passwordHash(originalHash)
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = userService.updateUser(2L, existing);

        assertThat(updated.getPasswordHash()).isEqualTo(originalHash);
        assertThat(passwordEncoder.matches("student123", updated.getPasswordHash())).isTrue();
    }

    @Test
    void authenticate_rejectsRawHashAsPassword() {
        String hash = passwordEncoder.encode("student123");
        User user = User.builder()
                .id(2L)
                .collegeEmail("student@campus.edu")
                .passwordHash(hash)
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.findByCollegeEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.authenticate("student@campus.edu", hash))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void authenticate_matchesEmailCaseInsensitively() {
        String hash = passwordEncoder.encode("student123");
        User user = User.builder()
                .id(2L)
                .collegeEmail("student@campus.edu")
                .passwordHash(hash)
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.findByCollegeEmailIgnoreCase("Student@Campus.EDU")).thenReturn(Optional.of(user));

        User authenticated = userService.authenticate("  Student@Campus.EDU  ", "student123");

        assertThat(authenticated.getCollegeEmail()).isEqualTo("student@campus.edu");
    }

    @Test
    void authenticate_matchesRollNumberCaseInsensitively() {
        String hash = passwordEncoder.encode("admin123");
        User admin = User.builder()
                .id(1L)
                .rollNumber("Admin001")
                .collegeEmail("admin@campus.com")
                .passwordHash(hash)
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.findByCollegeEmailIgnoreCase("admin001")).thenReturn(Optional.empty());
        when(userRepository.findByRollNumberIgnoreCase("admin001")).thenReturn(Optional.of(admin));

        User authenticated = userService.authenticate("  admin001  ", "admin123");

        assertThat(authenticated.getRollNumber()).isEqualTo("Admin001");
        assertThat(authenticated.getCollegeEmail()).isEqualTo("admin@campus.com");
    }

    @Test
    void authenticate_rejectsInactiveUser() {
        String hash = passwordEncoder.encode("student123");
        User user = User.builder()
                .id(3L)
                .collegeEmail("pending@campus.edu")
                .passwordHash(hash)
                .role(Role.STUDENT)
                .status(UserStatus.PENDING_APPROVAL)
                .build();

        when(userRepository.findByCollegeEmailIgnoreCase("pending@campus.edu")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.authenticate("pending@campus.edu", "student123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not active");
    }

    @Test
    void deleteUser_rejectsAdminAccount() {
        User admin = User.builder()
                .id(1L)
                .collegeEmail("admin@campus.edu")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Administrator accounts cannot be deleted");
    }
}
