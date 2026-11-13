package com.argus.riskengine.users.repository;

import com.argus.riskengine.users.model.RefreshEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshEntity, Integer> {
    Optional<RefreshEntity> findByTokenHash(String tokenHash);
}
