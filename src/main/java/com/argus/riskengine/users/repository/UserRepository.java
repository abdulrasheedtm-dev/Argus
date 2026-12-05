package com.argus.riskengine.users.repository;

import com.argus.riskengine.common.enums.UserRole;
import com.argus.riskengine.users.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Integer> {
    Optional<UserEntity> findByEmail(String email);

    boolean existsByRole(UserRole role);

    Optional<UserEntity> findFirstByRoleOrderByIdAsc(UserRole role);
}
