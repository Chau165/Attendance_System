package com.example.attendancesystem.service;

import com.example.attendancesystem.entity.AttendanceDaily;
import com.example.attendancesystem.entity.Employees;
import com.example.attendancesystem.entity.SalaryMonthly;
import com.example.attendancesystem.entity.SalaryRules;
import com.example.attendancesystem.repository.AttendanceDailyRepository;
import com.example.attendancesystem.repository.SalaryMonthlyRepository;
import com.example.attendancesystem.repository.SalaryRulesRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MonthlySalaryService {

    private final AttendanceDailyRepository attendanceDailyRepository;
    private final SalaryMonthlyRepository salaryMonthlyRepository;
    private final SalaryRulesRepository salaryRulesRepository;

    public MonthlySalaryService(AttendanceDailyRepository attendanceDailyRepository,
            SalaryMonthlyRepository salaryMonthlyRepository,
            SalaryRulesRepository salaryRulesRepository) {
        this.attendanceDailyRepository = attendanceDailyRepository;
        this.salaryMonthlyRepository = salaryMonthlyRepository;
        this.salaryRulesRepository = salaryRulesRepository;
    }

    public SalaryMonthly recalculateForMonth(Employees employee, LocalDate workDate, Date calculatedAt) {
        LocalDate firstDay = workDate.withDayOfMonth(1);
        LocalDate lastDay = workDate.withDayOfMonth(workDate.lengthOfMonth());
        List<AttendanceDaily> records = attendanceDailyRepository.findByEmployeesEmployeeIdAndWorkDateBetween(
                employee.getEmployeeId(),
                java.sql.Date.valueOf(firstDay),
                java.sql.Date.valueOf(lastDay)
        );

        int totalWorkingDays = 0;
        int totalAbsentDays = 0;
        int totalLateMinutes = 0;
        int totalEarlyLeaveMinutes = 0;

        for (AttendanceDaily record : records) {
            if (Boolean.TRUE.equals(record.getIsAbsent())) {
                totalAbsentDays++;
            } else if (record.getCheckInTime() != null || record.getCheckOutTime() != null) {
                totalWorkingDays++;
            }
            totalLateMinutes += valueOrZero(record.getLateMinutes());
            totalEarlyLeaveMinutes += valueOrZero(record.getEarlyLeaveMinutes());
        }

        SalaryRules salaryRule = salaryRulesRepository.findFirstByIsActiveTrueOrderByRuleIdAsc().orElse(null);
        BigDecimal latePenaltyAmount = amount(totalLateMinutes, salaryRule == null
                ? BigDecimal.ZERO : salaryRule.getLatePenaltyPerMinute());
        BigDecimal earlyLeavePenaltyAmount = amount(totalEarlyLeaveMinutes, salaryRule == null
                ? BigDecimal.ZERO : salaryRule.getEarlyLeavePenaltyPerMinute());
        BigDecimal absentPenaltyAmount = amount(totalAbsentDays, salaryRule == null
                ? BigDecimal.ZERO : salaryRule.getAbsentPenaltyPerDay());
        BigDecimal totalPenalty = latePenaltyAmount.add(earlyLeavePenaltyAmount).add(absentPenaltyAmount);

        BigDecimal baseSalary = employee.getBaseSalary() == null ? BigDecimal.ZERO : employee.getBaseSalary();
        BigDecimal netSalary = baseSalary.subtract(totalPenalty);
        if (netSalary.signum() < 0) {
            netSalary = BigDecimal.ZERO;
        }

        int salaryMonth = workDate.getMonthValue();
        int salaryYear = workDate.getYear();
        SalaryMonthly salaryMonthly = salaryMonthlyRepository
                .findByEmployeesByEmployeeIdEmployeeIdAndSalaryMonthAndSalaryYear(
                        employee.getEmployeeId(),
                        salaryMonth,
                        salaryYear
                )
                .orElseGet(SalaryMonthly::new);

        salaryMonthly.setEmployeesByEmployeeId(employee);
        salaryMonthly.setDepartments(employee.getDepartments());
        salaryMonthly.setSalaryMonth(salaryMonth);
        salaryMonthly.setSalaryYear(salaryYear);
        salaryMonthly.setBaseSalary(baseSalary);
        salaryMonthly.setTotalWorkingDays(totalWorkingDays);
        salaryMonthly.setTotalAbsentDays(totalAbsentDays);
        salaryMonthly.setTotalLateMinutes(totalLateMinutes);
        salaryMonthly.setTotalEarlyLeaveMinutes(totalEarlyLeaveMinutes);
        salaryMonthly.setLatePenaltyAmount(latePenaltyAmount);
        salaryMonthly.setEarlyLeavePenaltyAmount(earlyLeavePenaltyAmount);
        salaryMonthly.setAbsentPenaltyAmount(absentPenaltyAmount);
        salaryMonthly.setTotalPenalty(totalPenalty);
        salaryMonthly.setNetSalary(netSalary);
        salaryMonthly.setCalculatedAt(calculatedAt);

        return salaryMonthlyRepository.save(salaryMonthly);
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal amount(int unit, BigDecimal rate) {
        BigDecimal safeRate = rate == null ? BigDecimal.ZERO : rate;
        return safeRate.multiply(BigDecimal.valueOf(unit));
    }
}
