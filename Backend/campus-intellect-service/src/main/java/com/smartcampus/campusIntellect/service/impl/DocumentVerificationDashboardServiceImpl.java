package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.*;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentDocument;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.StudentDocumentRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.DocumentVerificationDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DocumentVerificationDashboardServiceImpl implements DocumentVerificationDashboardService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DocumentVerificationDashboardServiceImpl.class);

    @Autowired
    private StudentDocumentRepository studentDocumentRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    @Transactional(readOnly = true)
    public DocumentVerificationDashboardDto getDocumentVerificationDashboard(Long institutionId) {
        log.info("Fetching document verification dashboard data for institution: {}", institutionId);

        List<Student> students = studentRepository.findAllByInstitutionId(institutionId);
        List<Long> studentIds = students.stream().map(Student::getId).collect(Collectors.toList());

        // Get all documents for all students in the institution
        List<StudentDocument> allDocuments = new ArrayList<>();
        for (Long studentId : studentIds) {
            allDocuments.addAll(studentDocumentRepository.findAllByStudentId(studentId));
        }

        DocumentVerificationDashboardDto dashboard = new DocumentVerificationDashboardDto();

        // Calculate overall statistics
        long totalDocuments = allDocuments.size();
        long verifiedDocuments = allDocuments.stream()
                .filter(StudentDocument::getIsVerified)
                .count();
        long pendingVerification = allDocuments.stream()
                .filter(doc -> !doc.getIsVerified())
                .count();
        long expiredDocuments = allDocuments.stream()
                .filter(doc -> doc.getExpiryDate() != null && doc.getExpiryDate().isBefore(LocalDate.now()))
                .count();

        dashboard.setTotalDocuments(totalDocuments);
        dashboard.setVerifiedDocuments(verifiedDocuments);
        dashboard.setPendingVerification(pendingVerification);
        dashboard.setRejectedDocuments(0L); // Assuming rejection is tracked via isVerified = false
        dashboard.setExpiredDocuments(expiredDocuments);

        // Create status chart data
        DocumentStatusChartDto statusChart = new DocumentStatusChartDto();
        statusChart.setVerified(verifiedDocuments);
        statusChart.setPending(pendingVerification);
        statusChart.setRejected(0L);
        statusChart.setExpired(expiredDocuments);

        if (totalDocuments > 0) {
            statusChart.setVerifiedPercentage((double) verifiedDocuments * 100 / totalDocuments);
            statusChart.setPendingPercentage((double) pendingVerification * 100 / totalDocuments);
            statusChart.setRejectedPercentage(0.0);
            statusChart.setExpiredPercentage((double) expiredDocuments * 100 / totalDocuments);
        }
        dashboard.setStatusChart(statusChart);

        // Document Type Breakdown
        List<DocumentTypeStatsDto> documentTypeStats = calculateDocumentTypeStats(allDocuments);
        dashboard.setDocumentTypeStats(documentTypeStats);

        // Pending Verification List
        List<PendingDocumentDto> pendingDocuments = getPendingDocuments(allDocuments, students);
        dashboard.setPendingDocuments(pendingDocuments);

        // Department-wise breakdown
        List<DepartmentDocumentStatsDto> departmentStats = calculateDepartmentDocumentStats(institutionId, students, allDocuments);
        dashboard.setDepartmentStats(departmentStats);

        // Recent Verifications
        List<DocumentVerificationActivityDto> recentVerifications = getRecentVerifications(allDocuments, students);
        dashboard.setRecentVerifications(recentVerifications);

        // Time-based trends
        List<VerificationTrendDto> weeklyTrends = calculateWeeklyVerificationTrends(allDocuments);
        dashboard.setWeeklyTrends(weeklyTrends);

        List<VerificationTrendDto> monthlyTrends = calculateMonthlyVerificationTrends(allDocuments);
        dashboard.setMonthlyTrends(monthlyTrends);

        // Expiring Soon (next 30 days)
        List<ExpiringDocumentDto> expiringSoon = getExpiringSoon(allDocuments, students);
        dashboard.setExpiringSoon(expiringSoon);
        dashboard.setExpiringSoonCount((long) expiringSoon.size());

        return dashboard;
    }

    private List<DocumentTypeStatsDto> calculateDocumentTypeStats(List<StudentDocument> documents) {
        Map<String, List<StudentDocument>> byType = documents.stream()
                .collect(Collectors.groupingBy(d -> d.getDocumentType().name()));

        return byType.entrySet().stream()
                .map(entry -> {
                    List<StudentDocument> typeDocs = entry.getValue();
                    DocumentTypeStatsDto stats = new DocumentTypeStatsDto();
                    stats.setDocumentType(entry.getKey());
                    stats.setTotalCount((long) typeDocs.size());
                    stats.setVerifiedCount(typeDocs.stream().filter(StudentDocument::getIsVerified).count());
                    stats.setPendingCount(typeDocs.stream().filter(doc -> !doc.getIsVerified()).count());
                    stats.setRejectedCount(0L);
                    
                    if (stats.getTotalCount() > 0) {
                        stats.setVerificationPercentage(
                                (double) stats.getVerifiedCount() * 100 / stats.getTotalCount());
                    }
                    
                    return stats;
                })
                .collect(Collectors.toList());
    }

    private List<PendingDocumentDto> getPendingDocuments(List<StudentDocument> documents, List<Student> students) {
        Map<Long, Student> studentMap = students.stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        LocalDate today = LocalDate.now();

        return documents.stream()
                .filter(doc -> !doc.getIsVerified())
                .map(doc -> {
                    Student student = studentMap.get(doc.getStudent().getId());
                    PendingDocumentDto dto = new PendingDocumentDto();
                    dto.setDocumentId(doc.getId());
                    dto.setStudentId(doc.getStudent().getId());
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
                    dto.setDocumentType(doc.getDocumentType().name());
                    dto.setDocumentName(doc.getDocumentName());
                    if (doc.getCreatedTime() != null) {
                        dto.setUploadedDate(doc.getCreatedTime().toInstant()
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalDate());
                        dto.setDaysPending(ChronoUnit.DAYS.between(dto.getUploadedDate(), today));
                    }
                    return dto;
                })
                .sorted((a, b) -> b.getDaysPending().compareTo(a.getDaysPending()))
                .limit(100)
                .collect(Collectors.toList());
    }

    private List<DepartmentDocumentStatsDto> calculateDepartmentDocumentStats(Long institutionId,
                                                                               List<Student> students,
                                                                               List<StudentDocument> allDocuments) {
        Map<Long, List<Student>> studentsByDept = students.stream()
                .filter(s -> s.getDepartment() != null)
                .collect(Collectors.groupingBy(s -> s.getDepartment().getId()));

        return departmentRepository.findDepartMentsByInstituteId(institutionId).stream()
                .map(dept -> {
                    List<Student> deptStudents = studentsByDept.getOrDefault(dept.getId(), new ArrayList<>());
                    List<Long> deptStudentIds = deptStudents.stream().map(Student::getId).collect(Collectors.toList());
                    
                    List<StudentDocument> deptDocs = allDocuments.stream()
                            .filter(doc -> deptStudentIds.contains(doc.getStudent().getId()))
                            .collect(Collectors.toList());
                    
                    DepartmentDocumentStatsDto stats = new DepartmentDocumentStatsDto();
                    stats.setDepartmentId(dept.getId());
                    stats.setDepartmentName(dept.getName() != null ? dept.getName() : "Unknown Department");
                    stats.setTotalDocuments((long) deptDocs.size());
                    stats.setVerifiedDocuments(deptDocs.stream().filter(StudentDocument::getIsVerified).count());
                    stats.setPendingDocuments(deptDocs.stream().filter(doc -> !doc.getIsVerified()).count());
                    
                    if (stats.getTotalDocuments() > 0) {
                        stats.setVerificationPercentage(
                                (double) stats.getVerifiedDocuments() * 100 / stats.getTotalDocuments());
                    } else {
                        stats.setVerificationPercentage(0.0);
                    }
                    
                    return stats;
                })
                .filter(stats -> stats.getDepartmentName() != null) // Filter out any null department names
                .collect(Collectors.toList());
    }

    private List<DocumentVerificationActivityDto> getRecentVerifications(List<StudentDocument> documents, List<Student> students) {
        Map<Long, Student> studentMap = students.stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        return documents.stream()
                .filter(StudentDocument::getIsVerified)
                .filter(doc -> doc.getVerifiedDate() != null)
                .sorted((a, b) -> b.getVerifiedDate().compareTo(a.getVerifiedDate()))
                .limit(50)
                .map(doc -> {
                    Student student = studentMap.get(doc.getStudent().getId());
                    DocumentVerificationActivityDto dto = new DocumentVerificationActivityDto();
                    dto.setDocumentId(doc.getId());
                    dto.setStudentId(doc.getStudent().getId());
                    if (student != null) {
                        dto.setStudentName(student.getFirstName() + " " + student.getLastName());
                    }
                    dto.setDocumentType(doc.getDocumentType().name());
                    dto.setDocumentName(doc.getDocumentName());
                    dto.setVerificationStatus("VERIFIED");
                    dto.setVerificationDate(doc.getVerifiedDate());
                    dto.setVerifiedBy(doc.getVerifiedBy());
                    dto.setRemarks(doc.getRemarks());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private List<VerificationTrendDto> calculateWeeklyVerificationTrends(List<StudentDocument> documents) {
        List<VerificationTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 7; i >= 0; i--) {
            LocalDate weekStart = today.minusWeeks(i).with(java.time.DayOfWeek.MONDAY);
            LocalDate weekEnd = weekStart.plusDays(6);
            
            long verified = documents.stream()
                    .filter(doc -> doc.getVerifiedDate() != null
                            && !doc.getVerifiedDate().isBefore(weekStart)
                            && !doc.getVerifiedDate().isAfter(weekEnd))
                    .count();
            
            long pending = documents.stream()
                    .filter(doc -> !doc.getIsVerified()
                            && doc.getCreatedTime() != null)
                    .filter(doc -> {
                        LocalDate created = doc.getCreatedTime().toInstant()
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                        return !created.isBefore(weekStart) && !created.isAfter(weekEnd);
                    })
                    .count();

            VerificationTrendDto trend = new VerificationTrendDto();
            trend.setDate(weekStart);
            trend.setPeriod("Week " + (8 - i));
            trend.setVerifiedCount(verified);
            trend.setPendingCount(pending);
            trend.setRejectedCount(0L);
            trends.add(trend);
        }
        
        return trends;
    }

    private List<VerificationTrendDto> calculateMonthlyVerificationTrends(List<StudentDocument> documents) {
        List<VerificationTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 11; i >= 0; i--) {
            LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
            
            long verified = documents.stream()
                    .filter(doc -> doc.getVerifiedDate() != null
                            && !doc.getVerifiedDate().isBefore(monthStart)
                            && !doc.getVerifiedDate().isAfter(monthEnd))
                    .count();
            
            long pending = documents.stream()
                    .filter(doc -> !doc.getIsVerified()
                            && doc.getCreatedTime() != null)
                    .filter(doc -> {
                        LocalDate created = doc.getCreatedTime().toInstant()
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                        return !created.isBefore(monthStart) && !created.isAfter(monthEnd);
                    })
                    .count();

            VerificationTrendDto trend = new VerificationTrendDto();
            trend.setDate(monthStart);
            trend.setPeriod(monthStart.getMonth().name() + " " + monthStart.getYear());
            trend.setVerifiedCount(verified);
            trend.setPendingCount(pending);
            trend.setRejectedCount(0L);
            trends.add(trend);
        }
        
        return trends;
    }

    private List<ExpiringDocumentDto> getExpiringSoon(List<StudentDocument> documents, List<Student> students) {
        Map<Long, Student> studentMap = students.stream()
                .collect(Collectors.toMap(Student::getId, s -> s));

        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysFromNow = today.plusDays(30);

        return documents.stream()
                .filter(doc -> doc.getExpiryDate() != null
                        && !doc.getExpiryDate().isBefore(today)
                        && !doc.getExpiryDate().isAfter(thirtyDaysFromNow))
                .map(doc -> {
                    Student student = studentMap.get(doc.getStudent().getId());
                    ExpiringDocumentDto dto = new ExpiringDocumentDto();
                    dto.setDocumentId(doc.getId());
                    dto.setStudentId(doc.getStudent().getId());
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
                    dto.setDocumentType(doc.getDocumentType().name());
                    dto.setDocumentName(doc.getDocumentName());
                    dto.setExpiryDate(doc.getExpiryDate());
                    dto.setDaysUntilExpiry(ChronoUnit.DAYS.between(today, doc.getExpiryDate()));
                    return dto;
                })
                .sorted((a, b) -> a.getDaysUntilExpiry().compareTo(b.getDaysUntilExpiry()))
                .collect(Collectors.toList());
    }
}
