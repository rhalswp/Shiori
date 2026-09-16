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

        emailVerificationRepository.saveCode(
                email,
                code
        );
        emailVerificationRepository.startCooldown(email);

        try {
            emailSender.sendVerificationCode(email, code);
        } catch (RuntimeException exception) {
            emailVerificationRepository.deleteCode(email);
            emailVerificationRepository.deleteCooldown(email);

            throw exception;
        }

        return new EmailSendResponse(
                CODE_EXPIRATION_SECONDS
        );
    }

    public EmailVerifyResponse verifyCode(
            EmailVerifyRequest request
    ) {
        String email = normalizeEmail(request.email());

        String savedCode =
                emailVerificationRepository
                        .findCode(email)
                        .orElseThrow(() ->
                                createCodeError(
                                        ErrorCode.CODE_EXPIRED
                                )
                        );

        if (!savedCode.equals(request.code())) {
            throw createCodeError(
                    ErrorCode.INVALID_CODE
            );
        }

        emailVerificationRepository.saveVerified(email);
        emailVerificationRepository.deleteCode(email);

        return new EmailVerifyResponse(true);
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

        if (emailVerificationRepository
                .isCooldownActive(email)) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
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