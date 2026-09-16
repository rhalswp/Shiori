package com.shiori.auth.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class VerificationEmailSender {

    private static final String SUBJECT =
            "[Shiori] 이메일 인증번호 안내";

    private final JavaMailSender mailSender;
    private final String from;

    public VerificationEmailSender(
            JavaMailSender mailSender,
            @Value("${shiori.mail.from}") String from
    ) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void sendVerificationCode(
            String email,
            String code
    ) {
        validateFromAddress();

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(email);
        message.setSubject(SUBJECT);
        message.setText(createMessage(code));

        mailSender.send(message);
    }

    private String createMessage(String code) {
        return """
                안녕하세요. Shiori입니다.

                이메일 인증번호는 다음과 같습니다.

                %s

                인증번호는 5분 동안 유효합니다.
                본인이 요청하지 않았다면 이 메일을 무시해 주세요.
                """.formatted(code);
    }

    private void validateFromAddress() {
        if (from == null || from.isBlank()) {
            throw new IllegalStateException(
                    "메일 발신자 주소가 설정되지 않았습니다."
            );
        }
    }
}