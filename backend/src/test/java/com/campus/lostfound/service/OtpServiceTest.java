package com.campus.lostfound.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OtpServiceTest {

    private OtpService otpService;

    @BeforeEach
    void setUp() {
        otpService = new OtpService();
    }

    @Test
    void sendVerifyAndConsume_succeedsOnce() {
        String code = otpService.sendOtp("Jordan@Campus.EDU", "555-0100");
        assertThat(code).matches("\\d{6}");

        String token = otpService.verifyOtp("jordan@campus.edu", "555-0100", code);
        assertThat(token).isNotBlank();

        otpService.consumeVerificationToken("jordan@campus.edu", "555-0100", token);

        // Token is one-time use
        assertThatThrownBy(() -> otpService.consumeVerificationToken("jordan@campus.edu", "555-0100", token))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void verifyOtp_exceedingMaxAttempts_clearsOtp() {
        String code = otpService.sendOtp("student@campus.edu", "555-0199");
        String wrong = code.equals("000000") ? "999999" : "000000";

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> otpService.verifyOtp("student@campus.edu", "555-0199", wrong))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        // Even the real code should now fail until re-sent
        assertThatThrownBy(() -> otpService.verifyOtp("student@campus.edu", "555-0199", code))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Too many");
    }
}
