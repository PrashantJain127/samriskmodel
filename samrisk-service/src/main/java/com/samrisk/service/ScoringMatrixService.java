package com.samrisk.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samrisk.data.dao.ScoringMatrixRepository;
import com.samrisk.data.model.ScoringMatrix;
import com.samrisk.data.model.ScoringMatrixBand;

@Service
public class ScoringMatrixService {

    private final ScoringMatrixRepository scoringMatrixRepository;

    public ScoringMatrixService(ScoringMatrixRepository scoringMatrixRepository) {
        this.scoringMatrixRepository = scoringMatrixRepository;
    }

    /** Retrieves the current active scoring matrix. */
    public ScoringMatrix getActiveMatrix() {
        return scoringMatrixRepository.findByIsActiveTrue()
                .orElseThrow(() -> new IllegalStateException("No active scoring matrix configuration exists in the database."));
    }

    /** Saves a new version of the scoring matrix, dynamically rolling over active statuses. */
    @Transactional
    public ScoringMatrix saveNewMatrix(ScoringMatrix matrix) {
        validateMatrixWeights(matrix);
        validateBands(matrix.getBands());

        // Deactivate the currently active version
        scoringMatrixRepository.findByIsActiveTrue().ifPresent(active -> {
            active.setIsActive(false);
            scoringMatrixRepository.save(active);
        });

        // Resolve next version index
        Integer nextVersion = scoringMatrixRepository.findFirstByOrderByVersionDesc()
                .map(ScoringMatrix::getVersion)
                .map(v -> v + 1)
                .orElse(1);

        matrix.setVersion(nextVersion);
        matrix.setIsActive(true);

        return scoringMatrixRepository.save(matrix);
    }

    /** Rolls back the active version to a historical version profile. */
    @Transactional
    public ScoringMatrix rollbackToVersion(Integer version) {
        ScoringMatrix target = scoringMatrixRepository.findByVersion(version)
                .orElseThrow(() -> new IllegalArgumentException("Scoring matrix version " + version + " does not exist."));

        // Deactivate all matrices
        List<ScoringMatrix> all = scoringMatrixRepository.findAll();
        for (ScoringMatrix m : all) {
            m.setIsActive(m.getVersion().equals(version));
        }
        scoringMatrixRepository.saveAll(all);

        return target;
    }

    /** Retrieves version log history. */
    public List<ScoringMatrix> getHistory() {
        return scoringMatrixRepository.findAllByOrderByVersionDesc();
    }

    public Optional<ScoringMatrix> getMatrixByVersion(Integer version) {
        return scoringMatrixRepository.findByVersion(version);
    }

    private void validateMatrixWeights(ScoringMatrix matrix) {
        if (matrix == null) {
            throw new IllegalArgumentException("Matrix payload cannot be null.");
        }
        double sum = matrix.getCibilWeight() 
                + matrix.getIncomeWeight() 
                + matrix.getEmploymentWeight() 
                + matrix.getDtiWeight() 
                + matrix.getCreditMonthsWeight();

        // Enforce total weight matches exactly 100% or 1.0 (with precision threshold check)
        if (Math.abs(sum - 1.0) > 1e-4 && Math.abs(sum - 100.0) > 1e-4) {
            throw new IllegalArgumentException("Invalid matrix configuration: Weights sum must equal exactly 100% (or 1.0). Got: " + (sum * 100) + "%");
        }
    }

    private void validateBands(List<ScoringMatrixBand> bands) {
        if (bands == null || bands.isEmpty()) {
            throw new IllegalArgumentException("Invalid matrix configuration: Bands configuration cannot be empty.");
        }
        for (ScoringMatrixBand band : bands) {
            if (band.getFeatureName() == null || band.getFeatureName().isBlank()) {
                throw new IllegalArgumentException("Invalid matrix configuration: Feature name is required on all bands.");
            }
            if (band.getMinValue() == null || band.getMaxValue() == null || band.getRiskPoints() == null) {
                throw new IllegalArgumentException("Invalid matrix configuration: Missing min, max, or point values.");
            }
            if (band.getMinValue() < 0.0 || band.getMaxValue() < 0.0) {
                throw new IllegalArgumentException("Invalid matrix configuration: Band ranges cannot be negative.");
            }
            if (band.getMinValue() > band.getMaxValue()) {
                throw new IllegalArgumentException("Invalid matrix configuration: Band min value cannot exceed max value.");
            }
            if (band.getRiskPoints() < 0.0 || band.getRiskPoints() > 100.0) {
                throw new IllegalArgumentException("Invalid matrix configuration: Risk points must reside between 0 and 100.");
            }
        }
    }
}
