package com.campus.lostfound.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.service.OtpService;
import com.campus.lostfound.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final OtpService otpService;
    private final SecurityContextRepository securityContextRepository;

    public UserController(
            UserService userService,
            OtpService otpService,
            SecurityContextRepository securityContextRepository
    ) {
        this.userService = userService;
        this.otpService = otpService;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterUserRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        otpService.consumeVerificationToken(
                request.collegeEmail(),
                request.mobileNumber(),
                request.verificationToken()
        );

        // Public self-registration always assigns Role.STUDENT to prevent privilege escalation
        User user = User.builder()
                .fullName(request.fullName())
                .rollNumber(request.rollNumber())
                .collegeEmail(request.collegeEmail())
                .mobileNumber(request.mobileNumber())
                .passwordHash(request.password())
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        User savedUser = userService.createUser(user);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                savedUser.getCollegeEmail(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + savedUser.getRole().name()))
        ));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.fromUser(savedUser));
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUserAsAdmin(@Valid @RequestBody AdminCreateUserRequest request) {
        User user = User.builder()
                .fullName(request.fullName())
                .rollNumber(request.rollNumber())
                .collegeEmail(request.collegeEmail())
                .mobileNumber(request.mobileNumber())
                .passwordHash(request.password())
                .role(request.role() != null ? request.role() : Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();

        User savedUser = userService.createUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.fromUser(savedUser));
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = userService.getAllUsers().stream()
                .map(UserResponse::fromUser)
                .toList();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        Optional<UserResponse> user = userService.getUserById(id).map(UserResponse::fromUser);
        return user.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long id,
            @RequestBody UpdateStatusRequest request
    ) {
        User saved = userService.updateUserStatus(id, request.status(), request.verifiedBadge(), request.role());
        return ResponseEntity.ok(UserResponse.fromUser(saved));
    }

    public record LoginRequest(
            String identifier,
            String password
    ) {}

    public record RegisterUserRequest(
            @NotBlank(message = "Full name is required")
            @Pattern(regexp = "^[A-Za-z]+(?: [A-Za-z]+)*$", message = "Full name must contain only uppercase and lowercase letters")
            String fullName,
            @NotBlank(message = "Roll number is required")
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[A-Za-z0-9]+$", message = "Roll number must mix uppercase letters, lowercase letters, and numbers")
            String rollNumber,
            @NotBlank(message = "Email is required")
            @Pattern(regexp = "^(?i)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.com$", message = "Email must be a valid .com address")
            String collegeEmail,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^\\+\\d{1,4}\\s?\\d{10}$", message = "Mobile number must include a country code and 10 digits")
            String mobileNumber,
            @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            @NotBlank(message = "OTP verification token is required") String verificationToken,
            Role role
    ) {}

    public record AdminCreateUserRequest(
            @NotBlank(message = "Full name is required")
            @Pattern(regexp = "^[A-Za-z]+(?: [A-Za-z]+)*$", message = "Full name must contain only uppercase and lowercase letters")
            String fullName,
            @NotBlank(message = "Roll number is required")
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[A-Za-z0-9]+$", message = "Roll number must mix uppercase letters, lowercase letters, and numbers")
            String rollNumber,
            @NotBlank(message = "Email is required")
            @Pattern(regexp = "^(?i)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.com$", message = "Email must be a valid .com address")
            String collegeEmail,
            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^\\+\\d{1,4}\\s?\\d{10}$", message = "Mobile number must include a country code and 10 digits")
            String mobileNumber,
            @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            Role role
    ) {}

    public record UpdateStatusRequest(
            UserStatus status,
            Boolean verifiedBadge,
            Role role
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String rollNumber,
            String collegeEmail,
            String mobileNumber,
            Role role,
            UserStatus status,
            boolean verifiedBadge,
            java.time.LocalDateTime createdAt
    ) {
        public static UserResponse fromUser(User user) {
            return new UserResponse(
                    user.getId(),
                    user.getFullName(),
                    user.getRollNumber(),
                    user.getCollegeEmail(),
                    user.getMobileNumber(),
                    user.getRole(),
                    user.getStatus(),
                    user.isVerifiedBadge(),
                    user.getCreatedAt()
            );
        }
    }
}
