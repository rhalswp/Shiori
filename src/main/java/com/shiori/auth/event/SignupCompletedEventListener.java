package com.shiori.auth.event;

import com.shiori.auth.repository.EmailVerificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SignupCompletedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    SignupCompletedEventListener.class
            );

    private final EmailVerificationRepository
            emailVerificationRepository;

    public SignupCompletedEventListener(
            EmailVerificationRepository
                    emailVerificationRepository
    ) {
        this.emailVerificationRepository =
                emailVerificationRepository;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(SignupCompletedEvent event) {
        try {
            emailVerificationRepository.deleteVerified(
                    event.email()
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "회원가입 완료 후 이메일 인증 키를 삭제하지 못했습니다.",
                    exception
            );
        }
    }
}