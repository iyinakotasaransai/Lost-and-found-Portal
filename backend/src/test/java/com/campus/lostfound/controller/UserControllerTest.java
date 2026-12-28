package com.campus.lostfound.controller;

import com.campus.lostfound.config.GlobalExceptionHandler;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.service.OtpService;
import com.campus.lostfound.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({com.campus.lostfound.config.SecurityConfig.class, GlobalExceptionHandler.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private OtpService otpService;

    @Test
    void registerUser_shouldCreateStudentAndIgnoreRequestedAdminRole() throws Exception {
        User savedUser = User.builder()
                .id(1L)
                .fullName("Alex Smith")
                .rollNumber("Cs2024a")
                .collegeEmail("alex@college.com")
                .mobileNumber("+1 5550102345")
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
                  "rollNumber": "Cs2024a",
                  "collegeEmail": "alex@college.com",
                  "mobileNumber": "+1 5550102345",
                  "password": "password123",
                  "verificationToken": "tok-123",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Alex Smith"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        verify(otpService).consumeVerificationToken("alex@college.com", "+1 5550102345", "tok-123");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void registerUser_withInvalidNameOrRollNumber_shouldReturnBadRequest() throws Exception {
        String badNameRequest = """
                {
                  "fullName": "Alex123",
                  "rollNumber": "Cs2024a",
                  "collegeEmail": "alex@college.com",
                  "mobileNumber": "+1 5550102345",
                  "password": "password123",
                  "verificationToken": "tok-123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badNameRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Full name must contain only uppercase and lowercase letters"));

        String badRollRequest = """
                {
                  "fullName": "Alex Smith",
                  "rollNumber": "CS2024",
                  "collegeEmail": "alex@college.com",
                  "mobileNumber": "+1 5550102345",
                  "password": "password123",
                  "verificationToken": "tok-123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badRollRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Roll number must mix uppercase letters, lowercase letters, and numbers"));
    }

    @Test
    void registerUser_withShortPassword_shouldReturnBadRequest() throws Exception {
        String request = """
                {
                  "fullName": "Alex Smith",
                  "rollNumber": "Cs2024a",
                  "collegeEmail": "alex@college.com",
                  "mobileNumber": "+1 5550102345",
                  "password": "123",
                  "verificationToken": "tok-123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUserAsAdmin_shouldAllowRequestedRole() throws Exception {
        User savedFaculty = User.builder()
                .id(10L)
                .fullName("Jane Lin")
                .rollNumber("Fac01")
                .collegeEmail("lin@campus.com")
                .mobileNumber("+1 5550109988")
                .role(Role.FACULTY)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        when(userService.createUser(any(User.class))).thenReturn(savedFaculty);

        String request = """
                {
                  "fullName": "Jane Lin",
                  "rollNumber": "Fac01",
                  "collegeEmail": "lin@campus.com",
                  "mobileNumber": "+1 5550109988",
                  "password": "password123",
                  "role": "FACULTY"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("FACULTY"));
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
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ACTIVE\", \"verifiedBadge\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.verifiedBadge").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
}
