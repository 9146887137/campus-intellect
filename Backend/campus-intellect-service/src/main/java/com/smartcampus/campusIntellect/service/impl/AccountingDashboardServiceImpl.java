package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.*;
import com.smartcampus.campusIntellect.enums.PaymentStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentFees;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.StudentFeesRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.AccountingDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AccountingDashboardServiceImpl implements AccountingDashboardService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AccountingDashboardServiceImpl.class);

    @Autowired
    private StudentFeesRepository studentFeesRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    @Transactional(readOnly = true)
    public AccountingDashboardDto getAccountingDashboard(Long institutionId) {
        log.info("Fetching accounting dashboard data for institution: {}", institutionId);

        List<Student> students = studentRepository.findAllByInstitutionId(institutionId);
        List<Long> studentIds = students.stream().map(Student::getId).collect(Collectors.toList());

        // Get all fees for all students in the institution
        List<StudentFees> allFees = new ArrayList<>();
        for (Long studentId : studentIds) {
            allFees.addAll(studentFeesRepository.findAllByStudentId(studentId));
        }

        AccountingDashboardDto dashboard = new AccountingDashboardDto();

        // Calculate financial overview
        BigDecimal totalFeesAmount = allFees.stream()
                .map(StudentFees::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal collectedFeesAmount = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PAID)
                .map(StudentFees::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingFeesAmount = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PENDING)
                .map(StudentFees::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal partialFeesAmount = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PARTIAL)
                .map(StudentFees::getDueAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refundedFeesAmount = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.REFUNDED)
                .map(StudentFees::getRefundAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        dashboard.setTotalFeesAmount(totalFeesAmount);
        dashboard.setCollectedFeesAmount(collectedFeesAmount);
        dashboard.setPendingFeesAmount(pendingFeesAmount);
        dashboard.setPartialFeesAmount(partialFeesAmount);
        dashboard.setRefundedFeesAmount(refundedFeesAmount);

        // Collection statistics
        long totalFeeRecords = allFees.size();
        long paidFeeRecords = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PAID).count();
        long pendingFeeRecords = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PENDING).count();
        long partialFeeRecords = allFees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PARTIAL).count();

        dashboard.setTotalFeeRecords(totalFeeRecords);
        dashboard.setPaidFeeRecords(paidFeeRecords);
        dashboard.setPendingFeeRecords(pendingFeeRecords);
        dashboard.setPartialFeeRecords(partialFeeRecords);

        // Calculate percentages
        if (totalFeesAmount.compareTo(BigDecimal.ZERO) > 0) {
            dashboard.setCollectionPercentage(
                    collectedFeesAmount.divide(totalFeesAmount, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100)).doubleValue());
            dashboard.setPendingPercentage(
                    pendingFeesAmount.divide(totalFeesAmount, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100)).doubleValue());
        }

        // Payment Mode Breakdown
        List<PaymentModeStatsDto> paymentModeStats = calculatePaymentModeStats(allFees);
        dashboard.setPaymentModeStats(paymentModeStats);

        // Fee Type Breakdown
        List<FeeTypeStatsDto> feeTypeStats = calculateFeeTypeStats(allFees);
        dashboard.setFeeTypeStats(feeTypeStats);

        // Department-wise fees
        List<DepartmentFeesStatsDto> departmentFeesStats = calculateDepartmentFeesStats(institutionId, students, allFees);
        dashboard.setDepartmentFeesStats(departmentFeesStats);

        // Recent Transactions
        List<FeeTransactionDto> recentTransactions = getRecentTransactions(allFees, students);
        dashboard.setRecentTransactions(recentTransactions);

        // Time-based trends
        List<FeesTrendDto> monthlyTrends = calculateMonthlyCollectionTrends(allFees);
        dashboard.setMonthlyCollectionTrends(monthlyTrends);

        List<FeesTrendDto> weeklyTrends = calculateWeeklyCollectionTrends(allFees);
        dashboard.setWeeklyCollectionTrends(weeklyTrends);

        // Overdue fees
        List<OverdueFeeDto> overdueFees = getOverdueFees(allFees, students);
        dashboard.setOverdueFees(overdueFees);
        dashboard.setTotalOverdueAmount(overdueFees.stream()
                .map(OverdueFeeDto::getDueAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        dashboard.setOverdueCount((long) overdueFees.size());

        return dashboard;
    }

    private List<PaymentModeStatsDto> calculatePaymentModeStats(List<StudentFees> fees) {
        Map<String, List<StudentFees>> byMode = fees.stream()
                .filter(f -> f.getPaymentMode() != null && f.getPaymentStatus() == PaymentStatus.PAID)
                .collect(Collectors.groupingBy(StudentFees::getPaymentMode));

        BigDecimal totalCollected = fees.stream()
                .filter(f -> f.getPaymentStatus() == PaymentStatus.PAID)
                .map(StudentFees::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return byMode.entrySet().stream()
                .map(entry -> {
                    PaymentModeStatsDto stats = new PaymentModeStatsDto();
                    stats.setPaymentMode(entry.getKey());
                    stats.setCount((long) entry.getValue().size());
                    BigDecimal modeTotal = entry.getValue().stream()
                            .map(StudentFees::getPaidAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setTotalAmount(modeTotal);
                    if (totalCollected.compareTo(BigDecimal.ZERO) > 0) {
                        stats.setPercentage(modeTotal.divide(totalCollected, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100)).doubleValue());
                    }
                    return stats;
                })
                .collect(Collectors.toList());
    }

    private List<FeeTypeStatsDto> calculateFeeTypeStats(List<StudentFees> fees) {
        Map<String, List<StudentFees>> byType = fees.stream()
                .collect(Collectors.groupingBy(f -> f.getFeeType().name()));

        return byType.entrySet().stream()
                .map(entry -> {
                    List<StudentFees> typeFees = entry.getValue();
                    FeeTypeStatsDto stats = new FeeTypeStatsDto();
                    stats.setFeeType(entry.getKey());
                    stats.setCount((long) typeFees.size());
                    
                    BigDecimal total = typeFees.stream()
                            .map(StudentFees::getFinalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setTotalAmount(total);
                    
                    BigDecimal collected = typeFees.stream()
                            .filter(f -> f.getPaymentStatus() == PaymentStatus.PAID)
                            .map(StudentFees::getPaidAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setCollectedAmount(collected);
                    
                    BigDecimal pending = typeFees.stream()
                            .filter(f -> f.getPaymentStatus() == PaymentStatus.PENDING)
                            .map(StudentFees::getFinalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setPendingAmount(pending);
                    
                    if (total.compareTo(BigDecimal.ZERO) > 0) {
                        stats.setCollectionPercentage(collected.divide(total, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100)).doubleValue());
                    }
                    
                    return stats;
                })
                .collect(Collectors.toList());
    }

    private List<DepartmentFeesStatsDto> calculateDepartmentFeesStats(Long institutionId, 
                                                                      List<Student> students, 
                                                                      List<StudentFees> allFees) {
        Map<Long, List<Student>> studentsByDept = students.stream()
                .filter(s -> s.getDepartment() != null)
                .collect(Collectors.groupingBy(s -> s.getDepartment().getId()));

        return departmentRepository.findDepartMentsByInstituteId(institutionId).stream()
                .map(dept -> {
                    List<Student> deptStudents = studentsByDept.getOrDefault(dept.getId(), new ArrayList<>());
                    List<Long> deptStudentIds = deptStudents.stream().map(Student::getId).collect(Collectors.toList());
                    
                    List<StudentFees> deptFees = allFees.stream()
                            .filter(f -> deptStudentIds.contains(f.getStudent().getId()))
                            .collect(Collectors.toList());
                    
                    DepartmentFeesStatsDto stats = new DepartmentFeesStatsDto();
                    stats.setDepartmentId(dept.getId());
                    stats.setDepartmentName(dept.getName() != null ? dept.getName() : "Unknown Department");
                    stats.setStudentCount((long) deptStudents.size());
                    
                    BigDecimal total = deptFees.stream()
                            .map(StudentFees::getFinalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setTotalFees(total);
                    
                    BigDecimal collected = deptFees.stream()
                            .filter(f -> f.getPaymentStatus() == PaymentStatus.PAID)
                            .map(StudentFees::getPaidAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setCollectedFees(collected);
                    
                    BigDecimal pending = deptFees.stream()
                            .filter(f -> f.getPaymentStatus() == PaymentStatus.PENDING || f.getPaymentStatus() == PaymentStatus.PARTIAL)
                            .map(f -> f.getDueAmount() != null ? f.getDueAmount() : f.getFinalAmount())
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    stats.setPendingFees(pending);
                    
                    if (total.compareTo(BigDecimal.ZERO) > 0) {
                        stats.setCollectionPercentage(collected.divide(total, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100)).doubleValue());
                    } else {
                        stats.setCollectionPercentage(0.0);
                    }
                    
                    return stats;
                })
                .filter(stats -> stats.getDepartmentName() != null) // Filter out any null department names
                .collect(Collectors.toList());
    }

    private List<FeeTransactionDto> getRecentTransactions(List<StudentFees> fees, List<Student> students) {
        Map<Long, Student> studentMap = students.stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        return fees.stream()
                .filter(f -> f.getPaymentDate() != null)
                .sorted((a, b) -> b.getPaymentDate().compareTo(a.getPaymentDate()))
                .limit(50)
                .map(f -> {
                    Student student = studentMap.get(f.getStudent().getId());
                    FeeTransactionDto dto = new FeeTransactionDto();
                    dto.setFeeId(f.getId());
                    dto.setStudentId(f.getStudent().getId());
                    if (student != null) {
                        dto.setStudentCode(student.getStudentId() != null ? student.getStudentId() : "N/A");
                        String firstName = student.getFirstName() != null ? student.getFirstName() : "";
                        String lastName = student.getLastName() != null ? student.getLastName() : "";
                        dto.setStudentName((firstName + " " + lastName).trim().isEmpty() ? "N/A" : (firstName + " " + lastName).trim());
                        if (student.getDepartment() != null) {
                            dto.setDepartmentName(student.getDepartment().getName());
                        } else {
                            dto.setDepartmentName("Unassigned");
                        }
                    } else {
                        dto.setStudentCode("N/A");
                        dto.setStudentName("N/A");
                        dto.setDepartmentName("Unassigned");
                    }
                    dto.setFeeType(f.getFeeType().name());
                    dto.setFeeName(f.getFeeName());
                    dto.setAmount(f.getAmount());
                    dto.setPaidAmount(f.getPaidAmount());
                    dto.setPaymentMode(f.getPaymentMode());
                    dto.setPaymentStatus(f.getPaymentStatus().name());
                    dto.setPaymentDate(f.getPaymentDate());
                    dto.setTransactionId(f.getTransactionId());
                    dto.setReceiptNumber(f.getReceiptNumber());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private List<FeesTrendDto> calculateMonthlyCollectionTrends(List<StudentFees> fees) {
        List<FeesTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 11; i >= 0; i--) {
            LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
            
            BigDecimal collected = fees.stream()
                    .filter(f -> f.getPaymentDate() != null
                            && !f.getPaymentDate().isBefore(monthStart)
                            && !f.getPaymentDate().isAfter(monthEnd)
                            && f.getPaymentStatus() == PaymentStatus.PAID)
                    .map(StudentFees::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            BigDecimal pending = fees.stream()
                    .filter(f -> f.getDueDate() != null
                            && !f.getDueDate().isBefore(monthStart)
                            && !f.getDueDate().isAfter(monthEnd)
                            && (f.getPaymentStatus() == PaymentStatus.PENDING || f.getPaymentStatus() == PaymentStatus.PARTIAL))
                    .map(f -> f.getDueAmount() != null ? f.getDueAmount() : f.getFinalAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            long count = fees.stream()
                    .filter(f -> f.getPaymentDate() != null
                            && !f.getPaymentDate().isBefore(monthStart)
                            && !f.getPaymentDate().isAfter(monthEnd))
                    .count();

            FeesTrendDto trend = new FeesTrendDto();
            trend.setDate(monthStart);
            trend.setPeriod(monthStart.getMonth().name() + " " + monthStart.getYear());
            trend.setCollectedAmount(collected);
            trend.setPendingAmount(pending);
            trend.setTransactionCount(count);
            trends.add(trend);
        }
        
        return trends;
    }

    private List<FeesTrendDto> calculateWeeklyCollectionTrends(List<StudentFees> fees) {
        List<FeesTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 7; i >= 0; i--) {
            LocalDate weekStart = today.minusWeeks(i).with(java.time.DayOfWeek.MONDAY);
            LocalDate weekEnd = weekStart.plusDays(6);
            
            BigDecimal collected = fees.stream()
                    .filter(f -> f.getPaymentDate() != null
                            && !f.getPaymentDate().isBefore(weekStart)
                            && !f.getPaymentDate().isAfter(weekEnd)
                            && f.getPaymentStatus() == PaymentStatus.PAID)
                    .map(StudentFees::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            BigDecimal pending = fees.stream()
                    .filter(f -> f.getDueDate() != null
                            && !f.getDueDate().isBefore(weekStart)
                            && !f.getDueDate().isAfter(weekEnd)
                            && (f.getPaymentStatus() == PaymentStatus.PENDING || f.getPaymentStatus() == PaymentStatus.PARTIAL))
                    .map(f -> f.getDueAmount() != null ? f.getDueAmount() : f.getFinalAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            long count = fees.stream()
                    .filter(f -> f.getPaymentDate() != null
                            && !f.getPaymentDate().isBefore(weekStart)
                            && !f.getPaymentDate().isAfter(weekEnd))
                    .count();

            FeesTrendDto trend = new FeesTrendDto();
            trend.setDate(weekStart);
            trend.setPeriod("Week " + (8 - i));
            trend.setCollectedAmount(collected);
            trend.setPendingAmount(pending);
            trend.setTransactionCount(count);
            trends.add(trend);
        }
        
        return trends;
    }

    private List<OverdueFeeDto> getOverdueFees(List<StudentFees> fees, List<Student> students) {
        Map<Long, Student> studentMap = students.stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        LocalDate today = LocalDate.now();
        
        return fees.stream()
                .filter(f -> f.getDueDate() != null
                        && f.getDueDate().isBefore(today)
                        && (f.getPaymentStatus() == PaymentStatus.PENDING || f.getPaymentStatus() == PaymentStatus.PARTIAL))
                .map(f -> {
                    Student student = studentMap.get(f.getStudent().getId());
                    OverdueFeeDto dto = new OverdueFeeDto();
                    dto.setFeeId(f.getId());
                    dto.setStudentId(f.getStudent().getId());
                    if (student != null) {
                        dto.setStudentCode(student.getStudentId() != null ? student.getStudentId() : "N/A");
                        String firstName = student.getFirstName() != null ? student.getFirstName() : "";
                        String lastName = student.getLastName() != null ? student.getLastName() : "";
                        dto.setStudentName((firstName + " " + lastName).trim().isEmpty() ? "N/A" : (firstName + " " + lastName).trim());
                        if (student.getDepartment() != null) {
                            dto.setDepartmentName(student.getDepartment().getName());
                        } else {
                            dto.setDepartmentName("Unassigned");
                        }
                        if (student.getClassInfo() != null) {
                            dto.setClassName(student.getClassInfo().getClassName());
                        } else {
                            dto.setClassName("Unassigned");
                        }
                    } else {
                        dto.setStudentCode("N/A");
                        dto.setStudentName("N/A");
                        dto.setDepartmentName("Unassigned");
                        dto.setClassName("Unassigned");
                    }
                    dto.setFeeType(f.getFeeType().name());
                    dto.setFeeName(f.getFeeName());
                    dto.setDueAmount(f.getDueAmount() != null ? f.getDueAmount() : f.getFinalAmount());
                    dto.setDueDate(f.getDueDate());
                    dto.setDaysOverdue(ChronoUnit.DAYS.between(f.getDueDate(), today));
                    return dto;
                })
                .sorted((a, b) -> b.getDaysOverdue().compareTo(a.getDaysOverdue()))
                .limit(100)
                .collect(Collectors.toList());
    }
}
