package com.shiori.auth.repository;

public enum EmailVerificationResult {
    SUCCESS,
    INVALID,
    EXPIRED,
    BLOCKED
}