package com.campus.lostfound.config;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.ItemRepository;
import com.campus.lostfound.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataInitializerTest {

    @Test
    void run_seedsAdminAndStudentEvenWhenBootstrappedAdminClaimsAdmin001() {
        ItemRepository itemRepository = mock(ItemRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

        when(userRepository.existsByCollegeEmailIgnoreCase("admin@campus.com")).thenReturn(false);
        when(userRepository.existsByRollNumberIgnoreCase("Admin001")).thenReturn(true);
        when(userRepository.existsByCollegeEmailIgnoreCase("student@campus.com")).thenReturn(false);
        when(userRepository.existsByRollNumberIgnoreCase("Stu2026")).thenReturn(false);
        when(itemRepository.count()).thenReturn(1L);

        DataInitializer initializer = new DataInitializer(itemRepository, userRepository, passwordEncoder);
        initializer.run();

        ArgumentCaptor<User> savedCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(savedCaptor.capture());

        User seededAdmin = savedCaptor.getAllValues().get(0);
        assertThat(seededAdmin.getCollegeEmail()).isEqualTo("admin@campus.com");
        assertThat(seededAdmin.getRollNumber()).isEqualTo("Admin002");
        assertThat(passwordEncoder.matches("admin123", seededAdmin.getPasswordHash())).isTrue();

        User seededStudent = savedCaptor.getAllValues().get(1);
        assertThat(seededStudent.getCollegeEmail()).isEqualTo("student@campus.com");
        assertThat(seededStudent.getRollNumber()).isEqualTo("Stu2026");
        assertThat(passwordEncoder.matches("student123", seededStudent.getPasswordHash())).isTrue();

        verify(itemRepository, times(0)).saveAll(anyList());
        verify(userRepository, times(2)).save(any(User.class));
    }
}
