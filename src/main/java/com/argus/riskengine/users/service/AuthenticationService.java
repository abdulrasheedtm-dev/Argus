package com.argus.riskengine.users.service;

import com.argus.riskengine.common.exception.InvalidCredentialException;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.users.dto.LoginResponseDto;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import com.argus.riskengine.users.security.AccessTokenIssuer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthenticationService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenService refreshTokenService;

    public AuthenticationService(PasswordEncoder passwordEncoder, UserRepository userRepository, AccessTokenIssuer accessTokenIssuer, RefreshTokenService refreshTokenService) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public LoginResponseDto authenticate(String email, String password) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new BadRequestException("Check email or password");
        }
        byte[] rawPasswordBytes = password.getBytes(StandardCharsets.UTF_8);
        if (rawPasswordBytes.length > 72) {
            throw new BadRequestException("Invalid password please type in a little smaller password");
        }
        String normalizedEmail = email.trim()
                                      .toLowerCase(Locale.ROOT);
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                                        .orElseThrow(() -> new InvalidCredentialException("Invalid email or password"));
        if (!user.isAccountStatus()) {
            throw new InvalidCredentialException("Invalid email or password");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialException("Invalid email or password");
        }
        String accessToken = accessTokenIssuer.generateToken(user.getId(), user.getRole());
        String refreshToken = refreshTokenService.generateRefreshToken(user);
        return new LoginResponseDto(user.getEmail(), accessToken, "Bearer", refreshToken);
    }
}
