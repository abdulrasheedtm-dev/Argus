package com.argus.riskengine.users.controller;

import com.argus.riskengine.users.dto.UserCreationDto;
import com.argus.riskengine.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/v1")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/user")
    public ResponseEntity<Void> createUser(@Valid @RequestBody UserCreationDto request) {
        userService.createUser(request.email(), request.password(), request.role());
        return ResponseEntity.status(HttpStatus.CREATED)
                             .build();
    }
}
