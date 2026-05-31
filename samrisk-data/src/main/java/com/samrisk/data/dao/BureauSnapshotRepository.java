package com.samrisk.data.dao;

import com.samrisk.data.model.BureauSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BureauSnapshotRepository extends JpaRepository<BureauSnapshot, Long> {

    Optional<BureauSnapshot> findFirstByCustomerIdOrderByPulledAtDesc(String customerId);
}
