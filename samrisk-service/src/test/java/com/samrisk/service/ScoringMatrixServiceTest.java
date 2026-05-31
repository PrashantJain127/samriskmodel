package com.samrisk.service;

import com.samrisk.data.dao.ScoringMatrixRepository;
import com.samrisk.data.model.ScoringMatrix;
import com.samrisk.data.model.ScoringMatrixBand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ScoringMatrixService: Matrix Management Tests")
class ScoringMatrixServiceTest {

    @Mock
    private ScoringMatrixRepository scoringMatrixRepository;

    private ScoringMatrixService service;

    @BeforeEach
    void setUp() {
        service = new ScoringMatrixService(scoringMatrixRepository);
    }

    // ======================================================================
    // Active Matrix Retrieval Tests
    // ======================================================================

    @Test
    @DisplayName("Should return active matrix when it exists")
    void shouldReturnActiveMatrix() {
        ScoringMatrix m = buildSampleMatrix(1, true);
        when(scoringMatrixRepository.findByIsActiveTrue()).thenReturn(Optional.of(m));

        ScoringMatrix result = service.getActiveMatrix();

        assertNotNull(result);
        assertEquals(1, result.getVersion());
        assertTrue(result.getIsActive());
    }

    @Test
    @DisplayName("Should throw when no active matrix exists")
    void shouldThrowWhenNoActiveMatrix() {
        when(scoringMatrixRepository.findByIsActiveTrue()).thenReturn(Optional.empty());

        IllegalStateException ex = assertThrows(IllegalStateException.class, service::getActiveMatrix);
        assertTrue(ex.getMessage().contains("No active scoring matrix"));
    }

    // ======================================================================
    // Save New Matrix Tests
    // ======================================================================

    @Test
    @DisplayName("Should save new matrix, deactivate old one, and increment version")
    void shouldSaveNewMatrixAndDeactivateOld() {
        ScoringMatrix oldMatrix = buildSampleMatrix(1, true);
        ScoringMatrix newMatrix = buildSampleMatrix(null, false);

        when(scoringMatrixRepository.findByIsActiveTrue()).thenReturn(Optional.of(oldMatrix));
        when(scoringMatrixRepository.findFirstByOrderByVersionDesc()).thenReturn(Optional.of(oldMatrix));
        when(scoringMatrixRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ScoringMatrix saved = service.saveNewMatrix(newMatrix);

        assertEquals(2, saved.getVersion());
        assertTrue(saved.getIsActive());
        verify(scoringMatrixRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("Should assign version 1 when no prior matrix exists")
    void shouldAssignVersionOneForFirstMatrix() {
        ScoringMatrix newMatrix = buildSampleMatrix(null, false);

        when(scoringMatrixRepository.findByIsActiveTrue()).thenReturn(Optional.empty());
        when(scoringMatrixRepository.findFirstByOrderByVersionDesc()).thenReturn(Optional.empty());
        when(scoringMatrixRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ScoringMatrix saved = service.saveNewMatrix(newMatrix);

        assertEquals(1, saved.getVersion());
        assertTrue(saved.getIsActive());
    }

    // ======================================================================
    // Weight Validation Tests
    // ======================================================================

    @Test
    @DisplayName("Should throw when matrix weights do not sum to 1.0")
    void shouldThrowForInvalidWeightSum() {
        ScoringMatrix m = buildSampleMatrix(null, false);
        m.setIncomeWeight(0.9); // forces sum > 1.0

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.saveNewMatrix(m));
        assertTrue(ex.getMessage().contains("weight") || ex.getMessage().contains("Weight"));
    }

    @Test
    @DisplayName("Should throw when bands list is empty")
    void shouldThrowForEmptyBands() {
        ScoringMatrix m = buildSampleMatrix(null, false);
        m.setBands(new ArrayList<>());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.saveNewMatrix(m));
        assertTrue(ex.getMessage().contains("Bands") || ex.getMessage().contains("bands"));
    }

    // ======================================================================
    // Rollback Tests
    // ======================================================================

    @Test
    @DisplayName("Should roll back to a previously saved version")
    void shouldRollbackToVersion() {
        ScoringMatrix v1 = buildSampleMatrix(1, false);
        ScoringMatrix v2 = buildSampleMatrix(2, true);

        when(scoringMatrixRepository.findByVersion(1)).thenReturn(Optional.of(v1));
        when(scoringMatrixRepository.findAll()).thenReturn(List.of(v1, v2));
        when(scoringMatrixRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        ScoringMatrix result = service.rollbackToVersion(1);

        assertNotNull(result);
        assertEquals(1, result.getVersion());
    }

    @Test
    @DisplayName("Should throw when rolling back to non-existent version")
    void shouldThrowForNonExistentRollbackVersion() {
        when(scoringMatrixRepository.findByVersion(99)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.rollbackToVersion(99));
        assertTrue(ex.getMessage().contains("99"));
    }

    // ======================================================================
    // History Tests
    // ======================================================================

    @Test
    @DisplayName("Should return all versions ordered by version desc")
    void shouldReturnHistory() {
        ScoringMatrix v1 = buildSampleMatrix(1, false);
        ScoringMatrix v2 = buildSampleMatrix(2, true);
        when(scoringMatrixRepository.findAllByOrderByVersionDesc()).thenReturn(List.of(v2, v1));

        List<ScoringMatrix> history = service.getHistory();

        assertEquals(2, history.size());
        assertEquals(2, history.get(0).getVersion());
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    private ScoringMatrix buildSampleMatrix(Integer version, boolean active) {
        ScoringMatrix m = new ScoringMatrix();
        if (version != null) m.setVersion(version);
        m.setIncomeWeight(0.20);
        m.setDtiWeight(0.25);
        m.setCreditMonthsWeight(0.15);
        m.setCibilWeight(0.25);
        m.setEmploymentWeight(0.15);
        m.setLowRiskThreshold(30.0);
        m.setMediumRiskThreshold(70.0);
        m.setIsActive(active);

        List<ScoringMatrixBand> bands = new ArrayList<>();
        ScoringMatrixBand b = new ScoringMatrixBand();
        b.setFeatureName("annualIncome");
        b.setMinValue(0.0);
        b.setMaxValue(999_999_999.0);
        b.setRiskPoints(50.0);
        bands.add(b);
        m.setBands(bands);
        return m;
    }
}
