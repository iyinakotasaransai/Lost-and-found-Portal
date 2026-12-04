package com.campus.lostfound.service;

import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createUser(User user) {
        String collegeEmail = user.getCollegeEmail() == null ? null : user.getCollegeEmail().trim();
        String rollNumber = user.getRollNumber() == null ? null : user.getRollNumber().trim();

        if (collegeEmail != null && userRepository.existsByCollegeEmail(collegeEmail)) {
            throw new IllegalArgumentException("College email already exists");
        }

        if (rollNumber != null && userRepository.existsByRollNumber(rollNumber)) {
            throw new IllegalArgumentException("Roll number already exists");
        }

        user.setCollegeEmail(collegeEmail);
        user.setRollNumber(rollNumber);
        if (user.getPasswordHash() != null) {
            user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
        }

        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        if (id == null) return Optional.empty();
        return userRepository.findById(id);
    }

    public Optional<User> getUserByCollegeEmail(String collegeEmail) {
        if (collegeEmail == null) return Optional.empty();
        return userRepository.findByCollegeEmail(collegeEmail);
    }

    public Optional<User> getUserByRollNumber(String rollNumber) {
        if (rollNumber == null) return Optional.empty();
        return userRepository.findByRollNumber(rollNumber);
    }

    public User authenticate(String identifier, String rawPassword) {
        if (identifier == null || identifier.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Identifier and password are required");
        }
        String cleanId = identifier.trim();
        Optional<User> userOpt = userRepository.findByCollegeEmail(cleanId);
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findByRollNumber(cleanId);
        }

        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid email/roll number or password.");
        }

        User user = userOpt.get();
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email/roll number or password.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Account is not active (status: " + user.getStatus() + "). Please contact an administrator.");
        }

        return user;
    }

    @Transactional
    public User updateUser(Long id, User updatedUser) {
        if (id == null) throw new IllegalArgumentException("User id must not be null");
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));

        if (updatedUser.getFullName() != null) {
            existingUser.setFullName(updatedUser.getFullName());
        }

        if (updatedUser.getCollegeEmail() != null) {
            String newEmail = updatedUser.getCollegeEmail().trim();
            if (!newEmail.equals(existingUser.getCollegeEmail()) && userRepository.existsByCollegeEmail(newEmail)) {
                throw new IllegalArgumentException("College email already exists");
            }
            existingUser.setCollegeEmail(newEmail);
        }

        if (updatedUser.getRollNumber() != null) {
            String newRollNumber = updatedUser.getRollNumber().trim();
            if (!newRollNumber.equals(existingUser.getRollNumber()) && userRepository.existsByRollNumber(newRollNumber)) {
                throw new IllegalArgumentException("Roll number already exists");
            }
            existingUser.setRollNumber(newRollNumber);
        }

        if (updatedUser.getPasswordHash() != null
                && !updatedUser.getPasswordHash().isBlank()
                && !updatedUser.getPasswordHash().equals(existingUser.getPasswordHash())) {
            existingUser.setPasswordHash(passwordEncoder.encode(updatedUser.getPasswordHash()));
        }

        if (updatedUser.getRole() != null) {
            existingUser.setRole(updatedUser.getRole());
        }

        if (updatedUser.getStatus() != null) {
            existingUser.setStatus(updatedUser.getStatus());
        }

        existingUser.setVerifiedBadge(updatedUser.isVerifiedBadge());

        return userRepository.save(existingUser);
    }

    /**
     * Updates status, verification badge, or role without altering the user's password hash.
     */
    @Transactional
    public User updateUserStatus(Long id, UserStatus status, Boolean verifiedBadge, Role role) {
        if (id == null) throw new IllegalArgumentException("User id must not be null");
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));

        if (status != null) {
            existingUser.setStatus(status);
        }
        if (verifiedBadge != null) {
            existingUser.setVerifiedBadge(verifiedBadge);
        }
        if (role != null) {
            existingUser.setRole(role);
        }

        return userRepository.save(existingUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (id == null || !userRepository.existsById(id)) {
            throw new IllegalArgumentException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }
}
