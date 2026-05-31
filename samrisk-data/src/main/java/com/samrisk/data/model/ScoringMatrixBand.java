package com.samrisk.data.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "scoring_matrix_band")
public class ScoringMatrixBand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "feature_name", nullable = false, length = 50)
    private String featureName;

    @Column(name = "min_value", nullable = false)
    private Double minValue;

    @Column(name = "max_value", nullable = false)
    private Double maxValue;

    @Column(name = "risk_points", nullable = false)
    private Double riskPoints;
}
