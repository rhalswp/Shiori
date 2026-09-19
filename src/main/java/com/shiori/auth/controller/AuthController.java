package com.shiori.auth.controller;

import com.shiori.auth.dto.request.*;
import com.shiori.auth.dto.response.*;
import com.shiori.auth.service.EmailVerificationService;
import com.shiori.auth.service.LoginResult;
import com.shiori.auth.service.LoginService;
import com.shiori.auth.service.SignupService;
import com.shiori.auth.support.RefreshTokenCookieFactory;
import com.shiori.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final SignupService signupService;
    private final EmailVerificationService emailVerificationService;
    private final LoginService loginService;
    private final RefreshTokenCookieFactory refreshTokenCookieFactory;

    public AuthController(
            SignupService signupService,
            EmailVerificationService emailVerificationService,
            LoginService loginService,
            RefreshTokenCookieFactory refreshTokenCookieFactory
    ) {
        this.signupService = signupService;
        this.emailVerificationService =
                emailVerificationService;
        this.loginService = loginService;
        this.refreshTokenCookieFactory =
                refreshTokenCookieFactory;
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
            @Valid @RequestBody EmailVerifyRequest request,
            HttpServletRequest servletRequest
    ) {
        EmailVerifyResponse response =
                emailVerificationService.verifyCode(
                        request,
                        servletRequest.getRemoteAddr()
                );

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

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        LoginResult result = loginService.login(request);

        ResponseCookie refreshTokenCookie =
                refreshTokenCookieFactory.create(
                        result.refreshToken()
                );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshTokenCookie.toString()
                )
                .body(
                        ApiResponse.success(
                                result.response()
                        )
                );
    }
}