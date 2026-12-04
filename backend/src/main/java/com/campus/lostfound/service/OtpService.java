package com.campus.lostfound.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofMinutes(15);
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, OtpEntry> otpStore = new ConcurrentHashMap<>();

    public String sendOtp(String collegeEmail, String mobileNumber) {
        String key = buildKey(collegeEmail, mobileNumber);
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        otpStore.put(key, new OtpEntry(code, Instant.now().plus(OTP_TTL), 0, null, null));
        log.info("Generated registration OTP for email={} mobile={}", collegeEmail.trim().toLowerCase(Locale.ROOT), mobileNumber.trim());
        return code;
    }

    public String verifyOtp(String collegeEmail, String mobileNumber, String otp) {
        if (otp == null || otp.isBlank()) {
            throw new IllegalArgumentException("Verification code is required.");
        }
        String key = buildKey(collegeEmail, mobileNumber);
        OtpEntry entry = otpStore.get(key);
        if (entry == null || Instant.now().isAfter(entry.expiresAt())) {
            otpStore.remove(key);
            throw new IllegalArgumentException("Verification code expired or not requested. Please request a new code.");
        }
        if (entry.attempts() >= MAX_ATTEMPTS) {
            otpStore.remove(key);
            throw new IllegalArgumentException("Too many incorrect OTP attempts. Please request a new verification code.");
        }

        boolean matches = MessageDigest.isEqual(
                entry.code().getBytes(StandardCharsets.UTF_8),
                otp.trim().getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            otpStore.put(key, new OtpEntry(
                    entry.code(),
                    entry.expiresAt(),
                    entry.attempts() + 1,
                    null,
                    null
            ));
            throw new IllegalArgumentException("Incorrect verification code. Please check the code and try again.");
        }

        String token = UUID.randomUUID().toString();
        otpStore.put(key, new OtpEntry(
                entry.code(),
                entry.expiresAt(),
                entry.attempts(),
                token,
                Instant.now().plus(VERIFICATION_TOKEN_TTL)
        ));
        return token;
    }

    public void consumeVerificationToken(String collegeEmail, String mobileNumber, String verificationToken) {
        if (verificationToken == null || verificationToken.isBlank()) {
            throw new IllegalArgumentException("Mobile/email OTP verification is required.");
        }
        String key = buildKey(collegeEmail, mobileNumber);
        OtpEntry entry = otpStore.get(key);
        if (entry == null
                || entry.verificationToken() == null
                || entry.verifiedExpiresAt() == null
                || Instant.now().isAfter(entry.verifiedExpiresAt())) {
            otpStore.remove(key);
            throw new IllegalArgumentException("Mobile/email OTP verification is required or expired.");
        }

        boolean tokenMatches = MessageDigest.isEqual(
                entry.verificationToken().getBytes(StandardCharsets.UTF_8),
                verificationToken.trim().getBytes(StandardCharsets.UTF_8)
        );
        if (!tokenMatches) {
            throw new IllegalArgumentException("Invalid OTP verification token.");
        }
        otpStore.remove(key);
    }

    private String buildKey(String collegeEmail, String mobileNumber) {
        if (collegeEmail == null || collegeEmail.isBlank() || mobileNumber == null || mobileNumber.isBlank()) {
            throw new IllegalArgumentException("College email and mobile number are required.");
        }
        return collegeEmail.trim().toLowerCase(Locale.ROOT) + "|" + mobileNumber.trim();
    }

    private record OtpEntry(
            String code,
            Instant expiresAt,
            int attempts,
            String verificationToken,
            Instant verifiedExpiresAt
    ) {}
}
