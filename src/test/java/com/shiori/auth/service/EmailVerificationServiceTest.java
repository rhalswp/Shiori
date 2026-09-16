package com.shiori.auth.service;

import com.shiori.auth.dto.request.EmailSendRequest;
import com.shiori.auth.dto.request.EmailVerifyRequest;
import com.shiori.auth.dto.response.EmailSendResponse;
import com.shiori.auth.dto.response.EmailVerifyResponse;
import com.shiori.auth.mail.VerificationEmailSender;
import com.shiori.auth.repository.EmailVerificationRepository;
import com.shiori.auth.support.VerificationCodeGenerator;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final String EMAIL =
            "user@example.com";

    private static final String CODE = "482913";

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationRepository
            emailVerificationRepository;

    @Mock
    private VerificationCodeGenerator codeGenerator;

    @Mock
    private VerificationEmailSender emailSender;

    @InjectMocks
    private EmailVerificationService
            emailVerificationService;

    @Test
    void sendsVerificationCode() {
        EmailSendRequest request =
                new EmailSendRequest("USER@EXAMPLE.COM");

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);
        when(emailVerificationRepository
                .isCooldownActive(EMAIL))
                .thenReturn(false);
        when(codeGenerator.generate()).thenReturn(CODE);

        EmailSendResponse response =
                emailVerificationService.sendCode(request);

        InOrder order = inOrder(
                emailVerificationRepository,
                emailSender
        );

        order.verify(emailVerificationRepository)
                .saveCode(EMAIL, CODE);
        order.verify(emailVerificationRepository)
                .startCooldown(EMAIL);
        order.verify(emailSender)
                .sendVerificationCode(EMAIL, CODE);

        assertEquals(300, response.expiresIn());
    }

    @Test
    void rejectsSendingDuringCooldown() {
        EmailSendRequest request =
                new EmailSendRequest(EMAIL);

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);
        when(emailVerificationRepository
                .isCooldownActive(EMAIL))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService
                        .sendCode(request)
        );

        assertEquals(
                ErrorCode.TOO_MANY_REQUESTS,
                exception.getErrorCode()
        );

        verifyNoInteractions(
                codeGenerator,
                emailSender
        );

        verify(emailVerificationRepository, never())
                .saveCode(EMAIL, CODE);
    }

    @Test
    void verifiesMatchingCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(EMAIL, CODE);

        when(emailVerificationRepository
                .findCode(EMAIL))
                .thenReturn(Optional.of(CODE));

        EmailVerifyResponse response =
                emailVerificationService
                        .verifyCode(request);

        InOrder order = inOrder(
                emailVerificationRepository
        );

        order.verify(emailVerificationRepository)
                .saveVerified(EMAIL);
        order.verify(emailVerificationRepository)
                .deleteCode(EMAIL);

        assertTrue(response.verified());
    }

    @Test
    void rejectsInvalidCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(
                        EMAIL,
                        "111111"
                );

        when(emailVerificationRepository
                .findCode(EMAIL))
                .thenReturn(Optional.of(CODE));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService
                        .verifyCode(request)
        );

        assertAll(
                () -> assertEquals(
                        ErrorCode.INVALID_CODE,
                        exception.getErrorCode()
                ),
                () -> assertEquals(
                        ErrorCode.INVALID_CODE.getMessage(),
                        exception.getFields().get("code")
                )
        );

        verify(emailVerificationRepository, never())
                .saveVerified(EMAIL);
    }

    @Test
    void rejectsExpiredCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(EMAIL, CODE);

        when(emailVerificationRepository
                .findCode(EMAIL))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService
                        .verifyCode(request)
        );

        assertEquals(
                ErrorCode.CODE_EXPIRED,
                exception.getErrorCode()
        );

        verify(emailVerificationRepository, never())
                .saveVerified(EMAIL);
    }
}