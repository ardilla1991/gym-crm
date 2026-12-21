package com.epam.training.gym.workload.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "year_workload")
@Getter
@Setter
@NoArgsConstructor
public class YearWorkloadEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "year_number", nullable = false)
    private int year;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "year_id", nullable = false)
    @OrderBy("month")
    private List<MonthWorkloadEntity> months = new ArrayList<>();

    public YearWorkloadEntity(int year) {
        this.year = year;
    }
}
