package com.samrisk.data.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "bureau_snapshot")
public class BureauSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false, length = 45)
    private String customerId;

    @Column(name = "bureau_source", nullable = false, length = 32)
    private String bureauSource = "CIBIL";

    @Column(name = "credit_months", nullable = false)
    private Integer creditMonths;

    @Column(name = "num_delinquencies_24m", nullable = false)
    private Integer numDelinquencies24m = 0;

    @Column(name = "total_monthly_obligations", precision = 19, scale = 2)
    private BigDecimal totalMonthlyObligations;

    @Column(name = "pulled_at", nullable = false)
    private LocalDateTime pulledAt;

    @Column(name = "raw_reference", length = 128)
    private String rawReference;

    @PrePersist
    void onCreate() {
        if (pulledAt == null) {
            pulledAt = LocalDateTime.now();
        }
        if (bureauSource == null) {
            bureauSource = "CIBIL";
        }
        if (numDelinquencies24m == null) {
            numDelinquencies24m = 0;
        }
    }
}
