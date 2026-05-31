package com.samrisk.data.dao;

import com.samrisk.data.model.CustomerRiskProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRiskProfileRepository extends JpaRepository<CustomerRiskProfile, Long> {

    Optional<CustomerRiskProfile> findByCustomerId(String customerId);
}
