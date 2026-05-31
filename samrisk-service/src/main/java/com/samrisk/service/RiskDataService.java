package com.samrisk.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samrisk.api.BureauSnapshotUpsertRequest;
import com.samrisk.api.CustomerRiskProfileUpsertRequest;
import com.samrisk.data.dao.BureauSnapshotRepository;
import com.samrisk.data.dao.CustomerRiskProfileRepository;
import com.samrisk.data.model.BureauSnapshot;
import com.samrisk.data.model.CustomerRiskProfile;

@Service
public class RiskDataService {

    private final CustomerRiskProfileRepository profileRepository;
    private final BureauSnapshotRepository bureauSnapshotRepository;

    public RiskDataService(
            CustomerRiskProfileRepository profileRepository,
            BureauSnapshotRepository bureauSnapshotRepository) {
        this.profileRepository = profileRepository;
        this.bureauSnapshotRepository = bureauSnapshotRepository;
    }

    @Transactional
    public CustomerRiskProfile upsertProfile(CustomerRiskProfileUpsertRequest request) {
        CustomerRiskProfile profile = profileRepository
                .findByCustomerId(request.customerId())
                .orElseGet(CustomerRiskProfile::new);
        profile.setCustomerId(request.customerId());
        if (request.annualIncome() != null) {
            profile.setAnnualIncome(BigDecimal.valueOf(request.annualIncome()));
        }
        if (request.employmentYears() != null) {
            profile.setEmploymentYears(BigDecimal.valueOf(request.employmentYears()));
        }
        if (request.debtToIncome() != null) {
            profile.setDebtToIncome(BigDecimal.valueOf(request.debtToIncome()));
        }
        if (request.incomeSource() != null) {
            profile.setIncomeSource(request.incomeSource());
        }
        return profileRepository.save(profile);
    }

    @Transactional
    public BureauSnapshot saveBureauSnapshot(BureauSnapshotUpsertRequest request) {
        BureauSnapshot snapshot = new BureauSnapshot();
        snapshot.setCustomerId(request.customerId());
        snapshot.setBureauSource(
                Optional.ofNullable(request.bureauSource()).orElse("CIBIL"));
        snapshot.setCreditMonths(request.creditMonths());
        snapshot.setNumDelinquencies24m(
                Optional.ofNullable(request.numDelinquencies24m()).orElse(0));
        snapshot.setTotalMonthlyObligations(
                request.totalMonthlyObligations() == null
                        ? null
                        : BigDecimal.valueOf(request.totalMonthlyObligations()));
        snapshot.setRawReference(request.rawReference());
        snapshot.setPulledAt(
                request.pulledAt() == null ? LocalDateTime.now() : request.pulledAt());
        return bureauSnapshotRepository.save(snapshot);
    }
}
