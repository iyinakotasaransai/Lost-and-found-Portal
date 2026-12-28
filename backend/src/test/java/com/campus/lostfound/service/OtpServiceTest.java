package com.campus.lostfound.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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

    @Test
    void sendOtp_whenMailConfigured_dispatchesEmail() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        OtpService mailOtpService = new OtpService(mailSender, "smtp.campus.edu", "noreply@campus.edu");

        String code = mailOtpService.sendOtp("student@campus.edu", "555-0155");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).containsExactly("student@campus.edu");
        assertThat(sent.getText()).contains(code);
    }

    @Test
    void sendOtp_whenMailFailsAndDemoFallbackEnabled_returnsCode() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP port blocked")).when(mailSender).send(any(SimpleMailMessage.class));
        OtpService mailOtpService = new OtpService(mailSender, "smtp.gmail.com", "noreply@campus.com", true);

        String code = mailOtpService.sendOtp("student@campus.com", "+1 5550192834");

        assertThat(code).matches("\\d{6}");
        String token = mailOtpService.verifyOtp("student@campus.com", "+1 5550192834", code);
        assertThat(token).isNotBlank();
    }

    @Test
    void sendOtp_whenMailFailsAndDemoFallbackDisabled_throwsHelpfulError() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP port blocked")).when(mailSender).send(any(SimpleMailMessage.class));
        OtpService mailOtpService = new OtpService(mailSender, "smtp.gmail.com", "noreply@campus.com", false);

        assertThatThrownBy(() -> mailOtpService.sendOtp("student@campus.com", "+1 5550192834"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Render Free Tier blocks outbound SMTP ports");
    }
}
