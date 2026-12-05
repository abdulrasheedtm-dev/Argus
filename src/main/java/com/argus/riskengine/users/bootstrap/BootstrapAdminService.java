package com.argus.riskengine.users.bootstrap;

import com.argus.riskengine.common.enums.UserRole;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Optional;

@Service
public class BootstrapAdminService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final String email;
    private final String password;

    public BootstrapAdminService(PasswordEncoder passwordEncoder, UserRepository userRepository, @Value("${BOOTSTRAP_EMAIL:}") String email, @Value("${BOOTSTRAP_PASSWORD:}") String password) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.email = email;
        this.password = password;
    }

    @Transactional
    public Integer initializeAdmin() {
        Optional<UserEntity> existingCheck = userRepository.findFirstByRoleOrderByIdAsc(UserRole.ADMIN);
        if (existingCheck.isPresent()) {
            return existingCheck.get()
                                .getId();
        }
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new IllegalStateException("Bootstrap credentials are required");
        }
        String normalizedEmail = email.trim()
                                      .toLowerCase(Locale.ROOT);
        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(UserRole.ADMIN);
        user.setAccountStatus(true);
        userRepository.saveAndFlush(user);
        return user.getId();
    }
}
