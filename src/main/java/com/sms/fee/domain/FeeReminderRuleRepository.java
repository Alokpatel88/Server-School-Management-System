package com.sms.fee.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeeReminderRuleRepository extends JpaRepository<FeeReminderRule, Long> {
    List<FeeReminderRule> findByActiveTrueOrderByOffsetDaysAsc();
    boolean existsByRuleCodeIgnoreCase(String ruleCode);
}
