package com.argus.riskengine.users.dto;

import com.argus.riskengine.common.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserCreationDto(
        @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
        @NotBlank @Pattern(regexp = "^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9]).{8,}$", message = "Must contain digits, upper/lower case, and special characters") String password,
        @NotNull UserRole role) {
}
