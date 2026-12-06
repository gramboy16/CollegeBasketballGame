package com.program.coach;

import com.program.career.CareerEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "coaches")
public class CoachEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id", unique = true)
    public CareerEntity career;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false)
    public String focus;

    @Column(nullable = false)
    public int reputation;
}
