package com.campus.lostfound.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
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
    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String emailFrom;
    private final boolean exposeDemoCode;

    public OtpService() {
        this((JavaMailSender) null, "", "noreply@campusreclaim.local", false);
    }

    @Autowired
    public OtpService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.otp.email-from:noreply@campusreclaim.local}") String emailFrom,
            @Value("${app.otp.expose-demo-code:true}") boolean exposeDemoCode
    ) {
        this(mailSenderProvider.getIfAvailable(), mailHost, emailFrom, exposeDemoCode);
    }

    OtpService(JavaMailSender mailSender, String mailHost, String emailFrom) {
        this(mailSender, mailHost, emailFrom, false);
    }

    OtpService(JavaMailSender mailSender, String mailHost, String emailFrom, boolean exposeDemoCode) {
        this.mailSender = mailSender;
        this.mailHost = mailHost == null ? "" : mailHost.trim();
        this.emailFrom = (emailFrom == null || emailFrom.isBlank()) ? "noreply@campusreclaim.local" : emailFrom.trim();
        this.exposeDemoCode = exposeDemoCode;
    }

    public boolean isEmailDeliveryConfigured() {
        return mailSender != null && !mailHost.isBlank();
    }

    public String sendOtp(String collegeEmail, String mobileNumber) {
        String key = buildKey(collegeEmail, mobileNumber);
        String normalizedEmail = collegeEmail.trim().toLowerCase(Locale.ROOT);
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        otpStore.put(key, new OtpEntry(code, Instant.now().plus(OTP_TTL), 0, null, null));

        if (isEmailDeliveryConfigured()) {
            sendOtpEmail(normalizedEmail, code);
        } else {
            log.info("Generated registration OTP for email={} mobile={}", normalizedEmail, mobileNumber.trim());
        }
        return code;
    }

    private void sendOtpEmail(String recipientEmail, String code) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(emailFrom);
            message.setTo(recipientEmail);
            message.setSubject("CampusReclaim Verification Code");
            message.setText("Your CampusReclaim registration verification code is: " + code
                    + "\n\nThis code expires in 5 minutes. If you did not request this, ignore this email.");
            mailSender.send(message);
            log.info("Dispatched registration OTP email to {}", recipientEmail);
        } catch (MailException ex) {
            if (exposeDemoCode) {
                log.warn("SMTP delivery failed for {} ({}); falling back to demo OTP.", recipientEmail, ex.getMessage());
                return;
            }
            log.error("Failed to send OTP email to {}", recipientEmail, ex);
            throw new IllegalStateException(
                    "Unable to send verification email. Please verify SMTP settings (note: Render Free Tier blocks outbound SMTP ports 25, 465, and 587).",
                    ex
            );
        }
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
