package com.bank.auth.dto;

public record TokenResponse(String token, long expiresInSeconds) {
}
