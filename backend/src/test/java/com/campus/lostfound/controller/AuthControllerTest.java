package com.campus.lostfound.controller;

import com.campus.lostfound.config.GlobalExceptionHandler;
import com.campus.lostfound.config.SecurityConfig;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.service.OtpService;
import com.campus.lostfound.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private OtpService otpService;

    @Test
    void csrf_endpoint_setsXsrfTokenCookie() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void config_returnsAuthFlags() throws Exception {
        when(otpService.isEmailDeliveryConfigured()).thenReturn(false);

        mockMvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoLoginEnabled").value(true))
                .andExpect(jsonPath("$.otpDemoMode").value(true))
                .andExpect(jsonPath("$.emailOtpEnabled").value(false));
    }

    @Test
    void sendAndVerifyOtp_succeeds() throws Exception {
        when(userService.getUserByCollegeEmail("new@campus.edu")).thenReturn(Optional.empty());
        when(otpService.sendOtp("new@campus.edu", "555-0101")).thenReturn("654321");
        when(otpService.verifyOtp("new@campus.edu", "555-0101", "654321")).thenReturn("tok-123");

        mockMvc.perform(post("/api/auth/otp/send")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"collegeEmail\": \"new@campus.edu\", \"mobileNumber\": \"555-0101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoOtp").value("654321"));

        mockMvc.perform(post("/api/auth/otp/verify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"collegeEmail\": \"new@campus.edu\", \"mobileNumber\": \"555-0101\", \"otp\": \"654321\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.verificationToken").value("tok-123"));
    }

    @Test
    void login_withoutCsrfToken_returnsForbidden() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\": \"admin@campus.edu\", \"password\": \"admin123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_withValidCredentials_returnsUser() throws Exception {
        User admin = User.builder()
                .id(1L)
                .fullName("Campus Security Admin")
                .rollNumber("ADMIN001")
                .collegeEmail("admin@campus.edu")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        when(userService.authenticate("admin@campus.edu", "admin123")).thenReturn(admin);

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\": \"admin@campus.edu\", \"password\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collegeEmail").value("admin@campus.edu"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void login_withInvalidCredentials_returnsUnauthorized() throws Exception {
        when(userService.authenticate("admin@campus.edu", "wrong"))
                .thenThrow(new IllegalArgumentException("Invalid email/roll number or password."));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\": \"admin@campus.edu\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void me_unauthenticated_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student@campus.edu", roles = "STUDENT")
    void me_authenticated_returnsCurrentUser() throws Exception {
        User student = User.builder()
                .id(2L)
                .fullName("Alex Morgan")
                .rollNumber("STU2026")
                .collegeEmail("student@campus.edu")
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        when(userService.getUserByCollegeEmail("student@campus.edu")).thenReturn(Optional.of(student));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collegeEmail").value("student@campus.edu"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    @WithMockUser(username = "suspended@campus.edu", roles = "STUDENT")
    void me_suspendedAccount_invalidatesSessionWithUnauthorized() throws Exception {
        User suspended = User.builder()
                .id(3L)
                .collegeEmail("suspended@campus.edu")
                .role(Role.STUDENT)
                .status(UserStatus.SUSPENDED)
                .build();

        when(userService.getUserByCollegeEmail("suspended@campus.edu")).thenReturn(Optional.of(suspended));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Session invalidated. Account is inactive or removed."));
    }
}
