package com.example.paxapi.kpi.repo;

import com.example.paxapi.kpi.domain.KpiPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KpiPolicyRepo extends JpaRepository<KpiPolicy, Long> {
  KpiPolicy findTopByOrderByIdDesc();

  Page<KpiPolicy> findByNameContainingIgnoreCase(String name, Pageable pageable);

  Page<KpiPolicy> findByStatus(String status, Pageable pageable);

  Page<KpiPolicy> findByNameContainingIgnoreCaseAndStatus(String name, String status, Pageable pageable);
}
