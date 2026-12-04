package com.campus.lostfound.entity;

import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Roll number is required")
    @Column(name = "roll_number", unique = true, nullable = false)
    private String rollNumber;

    @NotBlank(message = "College email is required")
    @Email(message = "Invalid email format")
    @Column(name = "college_email", unique = true, nullable = false)
    private String collegeEmail;

    @Column(name = "mobile_number")
    private String mobileNumber;

    @NotBlank(message = "Full name is required")
    @Column(name = "full_name", nullable = false)
    private String fullName;

    @NotBlank(message = "Password is required")
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.STUDENT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status = UserStatus.PENDING_APPROVAL;

    @Column(name = "verified_badge")
    private boolean verifiedBadge = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public User() {
    }

    public User(Long id, String rollNumber, String collegeEmail, String mobileNumber, String fullName, String passwordHash, Role role, UserStatus status, boolean verifiedBadge, LocalDateTime createdAt) {
        this.id = id;
        this.rollNumber = rollNumber;
        this.collegeEmail = collegeEmail;
        this.mobileNumber = mobileNumber;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role != null ? role : Role.STUDENT;
        this.status = status != null ? status : UserStatus.PENDING_APPROVAL;
        this.verifiedBadge = verifiedBadge;
        this.createdAt = createdAt;
    }

    public static UserBuilder builder() {
        return new UserBuilder();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }

    public String getCollegeEmail() { return collegeEmail; }
    public void setCollegeEmail(String collegeEmail) { this.collegeEmail = collegeEmail; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }

    public boolean isVerifiedBadge() { return verifiedBadge; }
    public void setVerifiedBadge(boolean verifiedBadge) { this.verifiedBadge = verifiedBadge; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static class UserBuilder {
        private Long id;
        private String rollNumber;
        private String collegeEmail;
        private String mobileNumber;
        private String fullName;
        private String passwordHash;
        private Role role = Role.STUDENT;
        private UserStatus status = UserStatus.PENDING_APPROVAL;
        private boolean verifiedBadge = false;
        private LocalDateTime createdAt;

        public UserBuilder id(Long id) { this.id = id; return this; }
        public UserBuilder rollNumber(String rollNumber) { this.rollNumber = rollNumber; return this; }
        public UserBuilder collegeEmail(String collegeEmail) { this.collegeEmail = collegeEmail; return this; }
        public UserBuilder mobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; return this; }
        public UserBuilder fullName(String fullName) { this.fullName = fullName; return this; }
        public UserBuilder passwordHash(String passwordHash) { this.passwordHash = passwordHash; return this; }
        public UserBuilder role(Role role) { this.role = role; return this; }
        public UserBuilder status(UserStatus status) { this.status = status; return this; }
        public UserBuilder verifiedBadge(boolean verifiedBadge) { this.verifiedBadge = verifiedBadge; return this; }
        public UserBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public User build() {
            return new User(id, rollNumber, collegeEmail, mobileNumber, fullName, passwordHash, role, status, verifiedBadge, createdAt);
        }
    }
}
