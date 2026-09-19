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
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;

@Service
public class EmailVerificationService {

    private static final long CODE_EXPIRATION_SECONDS = 300;

    private final UserRepository userRepository;
    private final EmailVerificationRepository
            emailVerificationRepository;
    private final VerificationCodeGenerator codeGenerator;
    private final VerificationEmailSender emailSender;

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationRepository
                    emailVerificationRepository,
            VerificationCodeGenerator codeGenerator,
            VerificationEmailSender emailSender
    ) {
        this.userRepository = userRepository;
        this.emailVerificationRepository =
                emailVerificationRepository;
        this.codeGenerator = codeGenerator;
        this.emailSender = emailSender;
    }

    public EmailSendResponse sendCode(
            EmailSendRequest request
    ) {
        String email = normalizeEmail(request.email());

        validateEmailForSending(email);

        String code = codeGenerator.generate();

        boolean saved =
                emailVerificationRepository.trySaveCode(
                        email,
                        code
                );

        if (!saved) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }

        try {
            emailSender.sendVerificationCode(email, code);
        } catch (RuntimeException exception) {
            emailVerificationRepository.rollbackCode(
                    email,
                    code
            );

            throw exception;
        }

        return new EmailSendResponse(
                CODE_EXPIRATION_SECONDS
        );
    }

    public EmailVerifyResponse verifyCode(
            EmailVerifyRequest request,
            String clientIp
    ) {
        String email = normalizeEmail(request.email());

        EmailVerificationResult result =
                emailVerificationRepository.verifyCode(
                        email,
                        request.code(),
                        clientIp
                );

        return switch (result) {
            case SUCCESS ->
                    new EmailVerifyResponse(true);
            case INVALID ->
                    throw createCodeError(
                            ErrorCode.INVALID_CODE
                    );
            case EXPIRED ->
                    throw createCodeError(
                            ErrorCode.CODE_EXPIRED
                    );
            case BLOCKED ->
                    throw createCodeError(
                            ErrorCode.TOO_MANY_REQUESTS
                    );
        };
    }

    private void validateEmailForSending(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_EMAIL,
                    Map.of(
                            "email",
                            ErrorCode.DUPLICATE_EMAIL.getMessage()
                    )
            );
        }
    }

    private BusinessException createCodeError(
            ErrorCode errorCode
    ) {
        return new BusinessException(
                errorCode,
                Map.of("code", errorCode.getMessage())
        );
    }

    private String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}