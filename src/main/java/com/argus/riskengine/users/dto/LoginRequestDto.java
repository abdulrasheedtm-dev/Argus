package com.argus.riskengine.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDto(
        @NotBlank(message = "Email cant be null") @Email(message = "Invalid email format") String email,
        @NotBlank(message = "Password cant be null") String password) {
}
