package com.argus.riskengine.users.service;

import com.argus.riskengine.common.enums.UserRole;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.UserAlreadyExistsException;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class UserService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    public UserService(PasswordEncoder passwordEncoder, UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void createUser(String email, String password, UserRole role) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new BadRequestException("Check email or password");
        }
        byte[] rawPasswordBytes = password.getBytes(StandardCharsets.UTF_8);
        if (rawPasswordBytes.length > 72) {
            throw new BadRequestException("Invalid password please type in a little smaller password");
        }
        if (role == null) {
            throw new BadRequestException("Invalid role");
        }
        if (role == UserRole.ADMIN) {
            throw new BadRequestException("Invalid role");
        }
        String normalizedEmail = email.trim()
                                      .toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(normalizedEmail)
                          .isPresent()) {
            throw new UserAlreadyExistsException("User with this email already exist");
        }
        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setAccountStatus(true);
        userRepository.save(user);
    }
}

