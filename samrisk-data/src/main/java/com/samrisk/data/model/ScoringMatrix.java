package com.samrisk.data.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "scoring_matrix")
public class ScoringMatrix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "cibil_weight", nullable = false)
    private Double cibilWeight;

    @Column(name = "income_weight", nullable = false)
    private Double incomeWeight;

    @Column(name = "employment_weight", nullable = false)
    private Double employmentWeight;

    @Column(name = "dti_weight", nullable = false)
    private Double dtiWeight;

    @Column(name = "credit_months_weight", nullable = false)
    private Double creditMonthsWeight;

    @Column(name = "low_risk_threshold", nullable = false)
    private Double lowRiskThreshold;

    @Column(name = "medium_risk_threshold", nullable = false)
    private Double mediumRiskThreshold;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "matrix_id")
    private List<ScoringMatrixBand> bands = new ArrayList<>();

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
