package com.shiori.auth.service;

import com.shiori.auth.dto.request.EmailSendRequest;
import com.shiori.auth.dto.request.EmailVerifyRequest;
import com.shiori.auth.dto.response.EmailSendResponse;
import com.shiori.auth.dto.response.EmailVerifyResponse;
import com.shiori.auth.mail.VerificationEmailSender;
import com.shiori.auth.repository.EmailVerificationRepository;
import com.shiori.auth.repository.EmailVerificationResult;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final String CLIENT_IP =
            "127.0.0.1";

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
        when(emailVerificationRepository.trySaveCode(
                EMAIL,
                CODE
        )).thenReturn(true);
        when(codeGenerator.generate()).thenReturn(CODE);

        EmailSendResponse response =
                emailVerificationService.sendCode(request);

        InOrder order = inOrder(
                emailVerificationRepository,
                emailSender
        );

        order.verify(emailVerificationRepository)
                .trySaveCode(EMAIL, CODE);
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
        when(codeGenerator.generate()).thenReturn(CODE);
        when(emailVerificationRepository.trySaveCode(
                EMAIL,
                CODE
        )).thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService
                        .sendCode(request)
        );

        assertEquals(
                ErrorCode.TOO_MANY_REQUESTS,
                exception.getErrorCode()
        );

        verifyNoInteractions(emailSender);
    }

    @Test
    void verifiesMatchingCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(EMAIL, CODE);

        when(emailVerificationRepository.verifyCode(
                EMAIL,
                CODE,
                CLIENT_IP
        )).thenReturn(
                EmailVerificationResult.SUCCESS
        );

        EmailVerifyResponse response =
                emailVerificationService.verifyCode(
                        request,
                        CLIENT_IP
                );

        assertTrue(response.verified());
    }

    @Test
    void rejectsInvalidCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(
                        EMAIL,
                        "111111"
                );

        when(emailVerificationRepository.verifyCode(
                EMAIL,
                "111111",
                CLIENT_IP
        )).thenReturn(
                EmailVerificationResult.INVALID
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyCode(
                        request,
                        CLIENT_IP
                )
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
    }

    @Test
    void rejectsExpiredCode() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(EMAIL, CODE);

        when(emailVerificationRepository.verifyCode(
                EMAIL,
                CODE,
                CLIENT_IP
        )).thenReturn(
                EmailVerificationResult.EXPIRED
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyCode(
                        request,
                        CLIENT_IP
                )
        );

        assertEquals(
                ErrorCode.CODE_EXPIRED,
                exception.getErrorCode()
        );
    }

    @Test
    void rollsBackCodeWhenEmailSendingFails() {
        EmailSendRequest request =
                new EmailSendRequest(EMAIL);

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);
        when(codeGenerator.generate()).thenReturn(CODE);
        when(emailVerificationRepository.trySaveCode(
                EMAIL,
                CODE
        )).thenReturn(true);

        doThrow(new RuntimeException("메일 발송 실패"))
                .when(emailSender)
                .sendVerificationCode(EMAIL, CODE);

        assertThrows(
                RuntimeException.class,
                () -> emailVerificationService.sendCode(request)
        );

        verify(emailVerificationRepository)
                .rollbackCode(EMAIL, CODE);
    }

    @Test
    void rejectsBlockedVerification() {
        EmailVerifyRequest request =
                new EmailVerifyRequest(EMAIL, CODE);

        when(emailVerificationRepository.verifyCode(
                EMAIL,
                CODE,
                CLIENT_IP
        )).thenReturn(
                EmailVerificationResult.BLOCKED
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailVerificationService.verifyCode(
                        request,
                        CLIENT_IP
                )
        );

        assertAll(
                () -> assertEquals(
                        ErrorCode.TOO_MANY_REQUESTS,
                        exception.getErrorCode()
                ),
                () -> assertEquals(
                        ErrorCode.TOO_MANY_REQUESTS.getMessage(),
                        exception.getFields().get("code")
                )
        );
    }
}
