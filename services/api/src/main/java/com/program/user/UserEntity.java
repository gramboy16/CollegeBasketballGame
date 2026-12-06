package com.program.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    public UUID id;

    @Column(name = "cognito_sub", nullable = false, unique = true)
    public String cognitoSub;

    @Column(name = "display_name", nullable = false)
    public String displayName;
}
