package com.argus.riskengine.users.dto;

public record LoginResponseDto(String email, String accessToken, String tokenType, String refreshToken) {
}
