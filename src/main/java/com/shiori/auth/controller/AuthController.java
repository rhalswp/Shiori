package com.shiori.auth.controller;

import com.shiori.auth.dto.request.EmailSendRequest;
import com.shiori.auth.dto.request.EmailVerifyRequest;
import com.shiori.auth.dto.request.NicknameCheckRequest;
import com.shiori.auth.dto.request.SignupRequest;
import com.shiori.auth.dto.response.EmailSendResponse;
import com.shiori.auth.dto.response.EmailVerifyResponse;
import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.auth.dto.response.SignupResponse;
import com.shiori.auth.service.EmailVerificationService;
import com.shiori.auth.service.SignupService;
import com.shiori.global.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final SignupService signupService;
    private final EmailVerificationService emailVerificationService;

    public AuthController(
            SignupService signupService,
            EmailVerificationService emailVerificationService
    ) {
        this.signupService = signupService;
        this.emailVerificationService =
                emailVerificationService;
    }

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignupResponse>> signup(
            @Valid @RequestBody SignupRequest request
    ) {
        SignupResponse response =
                signupService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/email/send")
    public ResponseEntity<ApiResponse<EmailSendResponse>>
    sendVerificationCode(
            @Valid @RequestBody EmailSendRequest request
    ) {
        EmailSendResponse response =
                emailVerificationService.sendCode(request);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PostMapping("/email/verify")
    public ResponseEntity<ApiResponse<EmailVerifyResponse>>
    verifyEmailCode(
            @Valid @RequestBody EmailVerifyRequest request
    ) {
        EmailVerifyResponse response =
                emailVerificationService.verifyCode(request);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @GetMapping("/nickname/check")
    public ResponseEntity<ApiResponse<NicknameCheckResponse>>
    checkNickname(
            @Valid @ModelAttribute
            NicknameCheckRequest request
    ) {
        NicknameCheckResponse response =
                signupService.checkNickname(
                        request.nickname()
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}