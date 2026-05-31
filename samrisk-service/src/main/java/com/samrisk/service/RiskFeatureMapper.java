package com.samrisk.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.data.dao.BureauSnapshotRepository;
import com.samrisk.data.dao.CustomerRiskProfileRepository;
import com.samrisk.data.lookup.CustomerIncomeLookup;
import com.samrisk.data.model.BureauSnapshot;
import com.samrisk.data.model.CustomerRiskProfile;

@Service
public class RiskFeatureMapper {

    private final CustomerRiskProfileRepository profileRepository;
    private final BureauSnapshotRepository bureauSnapshotRepository;
    private final CustomerIncomeLookup customerIncomeLookup;

    public RiskFeatureMapper(
            CustomerRiskProfileRepository profileRepository,
            BureauSnapshotRepository bureauSnapshotRepository,
            CustomerIncomeLookup customerIncomeLookup) {
        this.profileRepository = profileRepository;
        this.bureauSnapshotRepository = bureauSnapshotRepository;
        this.customerIncomeLookup = customerIncomeLookup;
    }

    public RiskScoreRequest toScoreRequest(String customerId) {
        Optional<CustomerRiskProfile> profileOpt = profileRepository.findByCustomerId(customerId);
        Optional<BureauSnapshot> bureauOpt =
                bureauSnapshotRepository.findFirstByCustomerIdOrderByPulledAtDesc(customerId);

        List<String> missing = new ArrayList<>();

        Double annualIncome = resolveAnnualIncome(customerId, profileOpt);
        if (annualIncome == null) {
            missing.add("annualIncome");
        }

        Double employmentYears = profileOpt
                .map(CustomerRiskProfile::getEmploymentYears)
                .map(this::toDouble)
                .orElse(null);
        if (employmentYears == null) {
            missing.add("employmentYears");
        }

        Integer creditMonths = bureauOpt.map(BureauSnapshot::getCreditMonths).orElse(null);
        if (creditMonths == null) {
            missing.add("creditMonths");
        }

        Integer numDelinquencies24m =
                bureauOpt.map(BureauSnapshot::getNumDelinquencies24m).orElse(null);
        if (numDelinquencies24m == null) {
            missing.add("numDelinquencies24m");
        }

        Double debtToIncome = resolveDebtToIncome(profileOpt, bureauOpt, annualIncome);
        if (debtToIncome == null) {
            missing.add("debtToIncome");
        }

        if (!missing.isEmpty()) {
            throw new RiskFeatureIncompleteException(customerId, missing);
        }

        return new RiskScoreRequest(
                annualIncome, debtToIncome, creditMonths, numDelinquencies24m, employmentYears);
    }

    private Double resolveAnnualIncome(String customerId, Optional<CustomerRiskProfile> profileOpt) {
        Optional<Double> fromProfile =
                profileOpt.map(CustomerRiskProfile::getAnnualIncome).map(this::toDouble);
        if (fromProfile.isPresent()) {
            return fromProfile.get();
        }
        return customerIncomeLookup
                .findAnnualIncomeRaw(customerId)
                .map(this::parseIncomeString)
                .orElse(null);
    }

    private Double resolveDebtToIncome(
            Optional<CustomerRiskProfile> profileOpt,
            Optional<BureauSnapshot> bureauOpt,
            Double annualIncome) {
        Optional<Double> override =
                profileOpt.map(CustomerRiskProfile::getDebtToIncome).map(this::toDouble);
        if (override.isPresent()) {
            return roundRatio(override.get());
        }
        if (annualIncome == null || annualIncome <= 0) {
            return null;
        }
        BigDecimal monthlyObligations = bureauOpt
                .map(BureauSnapshot::getTotalMonthlyObligations)
                .orElse(null);
        if (monthlyObligations == null) {
            return null;
        }
        double monthlyIncome = annualIncome / 12.0;
        if (monthlyIncome <= 0) {
            return null;
        }
        double dti = monthlyObligations.doubleValue() / monthlyIncome;
        return roundRatio(dti);
    }

    private Double parseIncomeString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(raw.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double roundRatio(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    private Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }
}
