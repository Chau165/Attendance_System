package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.SalaryRules;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryRulesRepository extends JpaRepository<SalaryRules, Integer> {

    Optional<SalaryRules> findFirstByIsActiveTrueOrderByRuleIdAsc();
}
