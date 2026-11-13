package com.argus.riskengine.users.service;

import com.argus.riskengine.common.exception.InvalidCredentialException;
import com.argus.riskengine.common.exception.UnauthorizedException;
import com.argus.riskengine.users.dto.RefreshResponseDto;
import com.argus.riskengine.users.model.RefreshEntity;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.RefreshTokenRepository;
import com.argus.riskengine.users.security.AccessTokenIssuer;
import com.argus.riskengine.users.util.HashTokenUtility;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class RefreshTokenService {
    private final long tokenExpiry;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Base64.Encoder encoder = Base64.getUrlEncoder()
                                                 .withoutPadding();
    private final AccessTokenIssuer accessTokenIssuer;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, @Value("${REFRESH_TOKEN_EXPIRY}") long tokenExpiry, AccessTokenIssuer accessTokenIssuer) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenExpiry = tokenExpiry;
        this.accessTokenIssuer = accessTokenIssuer;
    }

    @Transactional
    public String generateRefreshToken(UserEntity user) {
        byte[] rawBytes = new byte[32];
        secureRandom.nextBytes(rawBytes);
        String rawRefreshToken = encoder.encodeToString(rawBytes);
        String hashedToken = HashTokenUtility.hashToken(rawRefreshToken);
        RefreshEntity refresh = new RefreshEntity();
        refresh.setUser(user);
        refresh.setTokenHash(hashedToken);
        refresh.setExpiresAt(LocalDateTime.now()
                                          .plusSeconds(tokenExpiry));
        refresh.setRevoked(false);
        refreshTokenRepository.save(refresh);
        return rawRefreshToken;
    }

    @Transactional
    public RefreshResponseDto refreshAccessToken(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new InvalidCredentialException("Invalid Credentials");
        }
        LocalDateTime now = LocalDateTime.now();
        String hashedToken = HashTokenUtility.hashToken(rawRefreshToken);
        RefreshEntity existingHash = refreshTokenRepository.findByTokenHash(hashedToken)
                                                           .orElseThrow(() -> new InvalidCredentialException("Invalid Credentials"));
        UserEntity user = existingHash.getUser();
        if (existingHash.isRevoked()) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        if (!existingHash.getExpiresAt()
                         .isAfter(now)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        if (!user.isAccountStatus()) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        return new RefreshResponseDto(accessTokenIssuer.generateToken(user.getId(), user.getRole()));
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new InvalidCredentialException("Invalid Credentials");
        }
        String hashedToken = HashTokenUtility.hashToken(rawRefreshToken);
        RefreshEntity existingHash = refreshTokenRepository.findByTokenHash(hashedToken)
                                                           .orElseThrow(() -> new InvalidCredentialException("Invalid Credentials"));
        existingHash.setRevoked(true);
    }
}
