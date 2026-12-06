package com.program.command;

import com.program.career.CareerEntity;
import com.program.user.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "commands")
public class CommandEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id")
    public UserEntity user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @Column(name = "idempotency_key", nullable = false)
    public String idempotencyKey;

    @Column(name = "response_body", nullable = false)
    public String responseBody;
}
