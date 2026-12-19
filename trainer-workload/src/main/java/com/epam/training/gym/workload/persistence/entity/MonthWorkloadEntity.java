package com.epam.training.gym.workload.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "month_workload")
@Getter
@Setter
@NoArgsConstructor
public class MonthWorkloadEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_number", nullable = false)
    private int month;

    @Column(nullable = false)
    private int duration;

    public MonthWorkloadEntity(int month) {
        this.month = month;
    }
}
