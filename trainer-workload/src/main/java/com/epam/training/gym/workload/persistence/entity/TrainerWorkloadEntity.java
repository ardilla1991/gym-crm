package com.epam.training.gym.workload.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trainer_workload")
@Getter
@Setter
@NoArgsConstructor
public class TrainerWorkloadEntity {

    @Id
    private String username;

    private String firstName;

    private String lastName;

    @Column(name = "active", nullable = false)
    private boolean active;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "trainer_username", nullable = false)
    @OrderBy("year")
    private List<YearWorkloadEntity> years = new ArrayList<>();

    public TrainerWorkloadEntity(String username) {
        this.username = username;
    }
}
