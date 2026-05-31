package com.samrisk.data.dao;

import com.samrisk.data.model.ScoringMatrix;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ScoringMatrixRepository extends JpaRepository<ScoringMatrix, Long> {

    Optional<ScoringMatrix> findByIsActiveTrue();

    Optional<ScoringMatrix> findFirstByOrderByVersionDesc();

    List<ScoringMatrix> findAllByOrderByVersionDesc();

    Optional<ScoringMatrix> findByVersion(Integer version);
}
