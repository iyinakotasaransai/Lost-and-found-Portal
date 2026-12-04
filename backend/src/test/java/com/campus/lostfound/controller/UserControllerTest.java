package com.campus.lostfound.controller;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(com.campus.lostfound.config.SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void registerUser_shouldCreateStudentAndIgnoreRequestedAdminRole() throws Exception {
        User savedUser = User.builder()
                .id(1L)
                .fullName("Alex Smith")
                .rollNumber("CS-2024-101")
                .collegeEmail("alex@college.edu")
                .passwordHash("hashedPassword")
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userService.createUser(captor.capture())).thenReturn(savedUser);

        String request = """
                {
                  "fullName": "Alex Smith",
                  "rollNumber": "CS-2024-101",
                  "collegeEmail": "alex@college.edu",
                  "password": "password123",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Alex Smith"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        assertThat(captor.getValue().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_asAdmin_shouldReturnList() throws Exception {
        User savedUser = User.builder()
                .id(1L)
                .fullName("Alex Smith")
                .rollNumber("CS-2024-101")
                .collegeEmail("alex@college.edu")
                .role(Role.STUDENT)
                .status(UserStatus.PENDING_APPROVAL)
                .verifiedBadge(false)
                .build();

        when(userService.getAllUsers()).thenReturn(java.util.List.of(savedUser));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Alex Smith"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void getAllUsers_asStudent_shouldReturnForbidden() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_unauthenticated_shouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getUserById_asAdmin_shouldReturnUser() throws Exception {
        User savedUser = User.builder()
                .id(1L)
                .fullName("Alex Smith")
                .rollNumber("CS-2024-101")
                .collegeEmail("alex@college.edu")
                .role(Role.STUDENT)
                .status(UserStatus.PENDING_APPROVAL)
                .verifiedBadge(false)
                .build();

        when(userService.getUserById(1L)).thenReturn(java.util.Optional.of(savedUser));

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alex Smith"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateUserStatus_asAdmin_shouldUpdateStatusAndVerifiedBadge() throws Exception {
        User updatedUser = User.builder()
                .id(1L)
                .fullName("Alex Smith")
                .rollNumber("CS-2024-101")
                .collegeEmail("alex@college.edu")
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        when(userService.updateUserStatus(eq(1L), eq(UserStatus.ACTIVE), eq(true), eq(null)))
                .thenReturn(updatedUser);

        mockMvc.perform(patch("/api/users/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ACTIVE\", \"verifiedBadge\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.verifiedBadge").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
}
