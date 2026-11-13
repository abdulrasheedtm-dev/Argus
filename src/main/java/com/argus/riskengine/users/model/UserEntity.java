package com.argus.riskengine.users.model;

import com.argus.riskengine.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false,unique = true)
    private String email;
    @Column(nullable = false)
    private String password;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private UserRole role;
    @Column(nullable = false)
    private boolean accountStatus=true;
    @Column(nullable = false,updatable = false,insertable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false,updatable = false,insertable = false)
    private LocalDateTime updatedAt;

}
