package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;
    @Test
    void sendPasswordResetEmail_ShouldSendEmail() {
        emailService.sendPasswordResetEmail(
                "test@example.com",
                "http://localhost:3000/reset-password?token=abc123");

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
    @Test
    void sendPasswordResetEmail_ShouldSetCorrectRecipient() {
        emailService.sendPasswordResetEmail(
                "test@example.com",
                "http://localhost:3000/reset-password?token=abc123");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertArrayEquals(
                new String[]{"test@example.com"},
                captor.getValue().getTo());
    }
    @Test
    void sendPasswordResetEmail_ShouldSetCorrectSubject() {
        emailService.sendPasswordResetEmail(
                "test@example.com",
                "http://localhost:3000/reset-password?token=abc123");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertEquals(
                "JobTrack - Password Reset",
                captor.getValue().getSubject());
    }
    @Test
    void sendPasswordResetEmail_ShouldIncludeResetLinkInBody() {
        String resetLink =
                "http://localhost:3000/reset-password?token=abc123";

        emailService.sendPasswordResetEmail(
                "test@example.com", resetLink);

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertTrue(captor.getValue().getText().contains(resetLink));
    }
    @Test
    void sendPasswordResetEmail_ShouldMention15MinuteExpiry() {
        emailService.sendPasswordResetEmail(
                "test@example.com", "https://example.com/reset");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertTrue(captor.getValue().getText()
                .contains("This link expires in 15 minutes."));
    }
    @Test
    void sendPasswordResetEmail_ShouldIncludeGreeting() {
        emailService.sendPasswordResetEmail(
                "test@example.com", "https://example.com/reset");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertTrue(captor.getValue().getText().startsWith("Hello,"));
    }
    @Test
    void sendPasswordResetEmail_ShouldIncludeTeamSignature() {
        emailService.sendPasswordResetEmail(
                "test@example.com", "https://example.com/reset");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        assertTrue(captor.getValue().getText()
                .contains("Regards,\nJobTrack Team"));
    }
    @Test
    void sendPasswordResetEmail_ShouldSendExactlyOneEmail() {
        emailService.sendPasswordResetEmail(
                "test@example.com", "https://example.com/reset");

        verify(mailSender, times(1))
                .send(any(SimpleMailMessage.class));
    }
    
    
    
}