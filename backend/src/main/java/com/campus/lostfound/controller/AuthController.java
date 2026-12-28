package com.campus.lostfound.controller;

import com.campus.lostfound.controller.UserController.LoginRequest;
import com.campus.lostfound.controller.UserController.UserResponse;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.OtpService;
import com.campus.lostfound.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final OtpService otpService;
    private final SecurityContextRepository securityContextRepository;
    private final boolean exposeDemoOtp;
    private final boolean exposeDemoLogin;

    public AuthController(
            UserService userService,
            OtpService otpService,
            SecurityContextRepository securityContextRepository,
            @Value("${app.otp.expose-demo-code:true}") boolean exposeDemoOtp,
            @Value("${app.auth.expose-demo-login:true}") boolean exposeDemoLogin
    ) {
        this.userService = userService;
        this.otpService = otpService;
        this.securityContextRepository = securityContextRepository;
        this.exposeDemoOtp = exposeDemoOtp;
        this.exposeDemoLogin = exposeDemoLogin;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf() {
        return ResponseEntity.ok(Map.of("status", "ok"));
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Boolean>> config() {
        return ResponseEntity.ok(Map.of(
                "demoLoginEnabled", exposeDemoLogin,
                "otpDemoMode", exposeDemoOtp,
                "emailOtpEnabled", otpService.isEmailDeliveryConfigured()
        ));
    }

    @PostMapping("/otp/send")
    public ResponseEntity<Map<String, Object>> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        if (userService.getUserByCollegeEmail(request.collegeEmail()).isPresent()) {
            throw new IllegalArgumentException("College email already exists");
        }
        String code = otpService.sendOtp(request.collegeEmail(), request.mobileNumber());
        Map<String, Object> body = new HashMap<>();
        body.put("message", "Verification OTP sent to " + request.mobileNumber().trim() + " and " + request.collegeEmail().trim());
        if (exposeDemoOtp) {
            body.put("demoOtp", code);
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<Map<String, Object>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        String verificationToken = otpService.verifyOtp(
                request.collegeEmail(),
                request.mobileNumber(),
                request.otp()
        );
        return ResponseEntity.ok(Map.of(
                "verified", true,
                "verificationToken", verificationToken
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        try {
            User user = userService.authenticate(request.identifier(), request.password());

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new UsernamePasswordAuthenticationToken(
                    user.getCollegeEmail(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
            ));
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, httpRequest, httpResponse);

            return ResponseEntity.ok(UserResponse.fromUser(user));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest httpRequest) {
        SecurityContextHolder.clearContext();
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("message", "Signed out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        return userService.getUserByCollegeEmail(authentication.getName())
                .<ResponseEntity<?>>map(user -> ResponseEntity.ok(UserResponse.fromUser(user)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Session user not found")));
    }

    public record SendOtpRequest(
            @NotBlank(message = "Email is required")
            @Pattern(regexp = "^(?i)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.com$", message = "Email must be a valid .com address")
            String collegeEmail,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^\\+\\d{1,4}\\s?\\d{10}$", message = "Mobile number must include a country code and 10 digits")
            String mobileNumber
    ) {}

    public record VerifyOtpRequest(
            @NotBlank(message = "Email is required")
            @Pattern(regexp = "^(?i)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.com$", message = "Email must be a valid .com address")
            String collegeEmail,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^\\+\\d{1,4}\\s?\\d{10}$", message = "Mobile number must include a country code and 10 digits")
            String mobileNumber,
            @NotBlank(message = "Verification code is required") String otp
    ) {}
}
