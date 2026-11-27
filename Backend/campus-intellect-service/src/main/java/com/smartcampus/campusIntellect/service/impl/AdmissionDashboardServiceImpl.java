package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.*;
import com.smartcampus.campusIntellect.enums.RegistrationStatus;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.AdmissionDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdmissionDashboardServiceImpl implements AdmissionDashboardService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdmissionDashboardServiceImpl.class);

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    @Transactional(readOnly = true)
    public AdmissionDashboardDto getAdmissionDashboard(Long institutionId) {
        log.info("Fetching admission dashboard data for institution: {}", institutionId);

        List<Student> allStudents = studentRepository.findAllByInstitutionId(institutionId);

        AdmissionDashboardDto dashboard = new AdmissionDashboardDto();

        // Calculate overall statistics
        long totalRegistrations = allStudents.size();
        long pendingAdmissions = allStudents.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.PENDING)
                .count();
        long inProgressAdmissions = allStudents.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS)
                .count();
        long completedAdmissions = allStudents.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.COMPLETED)
                .count();
        long expiredAdmissions = allStudents.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.EXPIRED)
                .count();

        dashboard.setTotalRegistrations(totalRegistrations);
        dashboard.setPendingAdmissions(pendingAdmissions);
        dashboard.setInProgressAdmissions(inProgressAdmissions);
        dashboard.setCompletedAdmissions(completedAdmissions);
        dashboard.setRejectedAdmissions(expiredAdmissions); // Using expired as rejected for now

        // Create status chart data
        AdmissionStatusChartDto statusChart = new AdmissionStatusChartDto();
        statusChart.setPending(pendingAdmissions);
        statusChart.setInProgress(inProgressAdmissions);
        statusChart.setCompleted(completedAdmissions);
        statusChart.setRejected(expiredAdmissions);

        if (totalRegistrations > 0) {
            statusChart.setPendingPercentage((double) pendingAdmissions * 100 / totalRegistrations);
            statusChart.setInProgressPercentage((double) inProgressAdmissions * 100 / totalRegistrations);
            statusChart.setCompletedPercentage((double) completedAdmissions * 100 / totalRegistrations);
            statusChart.setRejectedPercentage((double) expiredAdmissions * 100 / totalRegistrations);
        }
        dashboard.setStatusChart(statusChart);

        // Get in-progress students with progress details
        List<StudentProgressDto> inProgressStudents = allStudents.stream()
                .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS)
                .map(this::mapToStudentProgress)
                .sorted((a, b) -> {
                    Long aDays = a.getDaysSinceRegistration() != null ? a.getDaysSinceRegistration() : 0L;
                    Long bDays = b.getDaysSinceRegistration() != null ? b.getDaysSinceRegistration() : 0L;
                    return bDays.compareTo(aDays);
                })
                .limit(50) // Top 50 most pending
                .collect(Collectors.toList());
        dashboard.setInProgressStudents(inProgressStudents);

        // Get recent activities
        List<AdmissionActivityDto> recentActivities = getRecentActivities(allStudents);
        dashboard.setRecentActivities(recentActivities);

        // Department-wise breakdown
        List<DepartmentAdmissionStatsDto> departmentStats = calculateDepartmentAdmissionStats(institutionId, allStudents);
        dashboard.setDepartmentStats(departmentStats);

        // Time-based trends
        List<AdmissionTrendDto> weeklyTrends = calculateWeeklyTrends(allStudents);
        dashboard.setWeeklyTrends(weeklyTrends);

        List<AdmissionTrendDto> monthlyTrends = calculateMonthlyTrends(allStudents);
        dashboard.setMonthlyTrends(monthlyTrends);

        return dashboard;
    }

    private StudentProgressDto mapToStudentProgress(Student student) {
        StudentProgressDto dto = new StudentProgressDto();
        dto.setStudentId(student.getId());
        dto.setStudentCode(student.getStudentId() != null ? student.getStudentId() : "N/A");
        String firstName = student.getFirstName() != null ? student.getFirstName() : "";
        String lastName = student.getLastName() != null ? student.getLastName() : "";
        dto.setStudentName((firstName + " " + lastName).trim().isEmpty() ? "N/A" : (firstName + " " + lastName).trim());
        dto.setEmail(student.getEmail() != null ? student.getEmail() : "N/A");
        dto.setPhoneNumber(student.getPhoneNumber() != null ? student.getPhoneNumber() : "N/A");
        dto.setRegistrationDate(student.getRegistrationDate());

        dto.setPersonalDetailsComplete(student.getPersonalDetailsComplete());
        dto.setEducationDetailsComplete(student.getEducationDetailsComplete());
        dto.setDocumentDetailsComplete(student.getDocumentDetailsComplete());
        dto.setFeesDetailsComplete(student.getFeesDetailsComplete());

        int completedSteps = 0;
        if (Boolean.TRUE.equals(student.getPersonalDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getEducationDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getDocumentDetailsComplete())) completedSteps++;
        if (Boolean.TRUE.equals(student.getFeesDetailsComplete())) completedSteps++;

        dto.setCompletedSteps(completedSteps);
        dto.setTotalSteps(4);
        dto.setProgressPercentage((double) completedSteps * 100 / 4);

        // Determine current stage
        if (!Boolean.TRUE.equals(student.getPersonalDetailsComplete())) {
            dto.setCurrentStage("PERSONAL_DETAILS");
        } else if (!Boolean.TRUE.equals(student.getEducationDetailsComplete())) {
            dto.setCurrentStage("ACADEMIC_DETAILS");
        } else if (!Boolean.TRUE.equals(student.getDocumentDetailsComplete())) {
            dto.setCurrentStage("DOCUMENT_DETAILS");
        } else if (!Boolean.TRUE.equals(student.getFeesDetailsComplete())) {
            dto.setCurrentStage("FEES_DETAILS");
        } else {
            dto.setCurrentStage("COMPLETED");
        }

        if (student.getDepartment() != null) {
            dto.setDepartmentName(student.getDepartment().getName());
        } else {
            dto.setDepartmentName("Unassigned");
        }
        // Calculate days since registration
        if (student.getRegistrationDate() != null) {
            long daysSince = ChronoUnit.DAYS.between(student.getRegistrationDate(), LocalDate.now());
            dto.setDaysSinceRegistration(daysSince);
        } else {
            dto.setDaysSinceRegistration(0L);
        }

        if (student.getClassInfo() != null) {
            dto.setClassName(student.getClassInfo().getClassName());
        } else {
            dto.setClassName("Unassigned");
        }

        if (student.getRegistrationDate() != null) {
            long days = ChronoUnit.DAYS.between(student.getRegistrationDate(), LocalDate.now());
            dto.setDaysSinceRegistration(days);
        }

        return dto;
    }

    private List<AdmissionActivityDto> getRecentActivities(List<Student> students) {
        return students.stream()
                .filter(s -> s.getRegistrationDate() != null)
                .sorted((a, b) -> b.getRegistrationDate().compareTo(a.getRegistrationDate()))
                .limit(20)
                .map(s -> {
                    AdmissionActivityDto activity = new AdmissionActivityDto();
                    activity.setStudentId(s.getId());
                    activity.setStudentCode(s.getStudentId() != null ? s.getStudentId() : "N/A");
                    String firstName = s.getFirstName() != null ? s.getFirstName() : "";
                    String lastName = s.getLastName() != null ? s.getLastName() : "";
                    activity.setStudentName((firstName + " " + lastName).trim().isEmpty() ? "N/A" : (firstName + " " + lastName).trim());
                    activity.setActivityType("REGISTERED");
                    activity.setActivityDate(s.getRegistrationDate());
                    activity.setDescription("Student registered for admission");
                    if (s.getDepartment() != null) {
                        activity.setDepartmentName(s.getDepartment().getName());
                    } else {
                        activity.setDepartmentName("Unassigned");
                    }
                    return activity;
                })
                .collect(Collectors.toList());
    }

    private List<DepartmentAdmissionStatsDto> calculateDepartmentAdmissionStats(Long institutionId, List<Student> students) {
        List<Department> allDepartments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        if (allDepartments == null || allDepartments.isEmpty()) {
            log.warn("No departments found for institution: {}", institutionId);
            return new ArrayList<>();
        }
        
        return allDepartments.stream()
                .map(dept -> {
                    List<Student> deptStudents = students.stream()
                            .filter(s -> s.getDepartment() != null && s.getDepartment().getId().equals(dept.getId()))
                            .collect(Collectors.toList());

                    DepartmentAdmissionStatsDto stats = new DepartmentAdmissionStatsDto();
                    stats.setDepartmentId(dept.getId());
                    stats.setDepartmentName(dept.getName() != null ? dept.getName() : "Unknown Department");
                    stats.setTotalRegistrations((long) deptStudents.size());
                    stats.setPendingAdmissions(deptStudents.stream()
                            .filter(s -> s.getRegistrationStatus() == RegistrationStatus.PENDING).count());
                    stats.setInProgressAdmissions(deptStudents.stream()
                            .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS).count());
                    stats.setCompletedAdmissions(deptStudents.stream()
                            .filter(s -> s.getRegistrationStatus() == RegistrationStatus.COMPLETED).count());

                    if (stats.getTotalRegistrations() > 0) {
                        stats.setCompletionPercentage(
                                (double) stats.getCompletedAdmissions() * 100 / stats.getTotalRegistrations());
                    } else {
                        stats.setCompletionPercentage(0.0);
                    }

                    return stats;
                })
                .filter(stats -> stats.getDepartmentName() != null) // Filter out any null department names
                .collect(Collectors.toList());
    }

    private List<AdmissionTrendDto> calculateWeeklyTrends(List<Student> students) {
        // Last 8 weeks
        List<AdmissionTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 7; i >= 0; i--) {
            LocalDate weekStart = today.minusWeeks(i).with(java.time.DayOfWeek.MONDAY);
            LocalDate weekEnd = weekStart.plusDays(6);
            
            long registrations = students.stream()
                    .filter(s -> s.getRegistrationDate() != null 
                            && !s.getRegistrationDate().isBefore(weekStart)
                            && !s.getRegistrationDate().isAfter(weekEnd))
                    .count();
            
            long completions = students.stream()
                    .filter(s -> s.getRegistrationCompletionDate() != null
                            && !s.getRegistrationCompletionDate().isBefore(weekStart)
                            && !s.getRegistrationCompletionDate().isAfter(weekEnd))
                    .count();
            
            long pending = students.stream()
                    .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS
                            && s.getRegistrationDate() != null
                            && !s.getRegistrationDate().isBefore(weekStart)
                            && !s.getRegistrationDate().isAfter(weekEnd))
                    .count();

            AdmissionTrendDto trend = new AdmissionTrendDto();
            trend.setDate(weekStart);
            trend.setPeriod("Week " + (8 - i));
            trend.setRegistrations(registrations);
            trend.setCompletions(completions);
            trend.setPending(pending);
            trends.add(trend);
        }
        
        return trends;
    }

    private List<AdmissionTrendDto> calculateMonthlyTrends(List<Student> students) {
        // Last 12 months
        List<AdmissionTrendDto> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        for (int i = 11; i >= 0; i--) {
            LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
            
            long registrations = students.stream()
                    .filter(s -> s.getRegistrationDate() != null 
                            && !s.getRegistrationDate().isBefore(monthStart)
                            && !s.getRegistrationDate().isAfter(monthEnd))
                    .count();
            
            long completions = students.stream()
                    .filter(s -> s.getRegistrationCompletionDate() != null
                            && !s.getRegistrationCompletionDate().isBefore(monthStart)
                            && !s.getRegistrationCompletionDate().isAfter(monthEnd))
                    .count();
            
            long pending = students.stream()
                    .filter(s -> s.getRegistrationStatus() == RegistrationStatus.IN_PROGRESS
                            && s.getRegistrationDate() != null
                            && !s.getRegistrationDate().isBefore(monthStart)
                            && !s.getRegistrationDate().isAfter(monthEnd))
                    .count();

            AdmissionTrendDto trend = new AdmissionTrendDto();
            trend.setDate(monthStart);
            trend.setPeriod(monthStart.getMonth().name() + " " + monthStart.getYear());
            trend.setRegistrations(registrations);
            trend.setCompletions(completions);
            trend.setPending(pending);
            trends.add(trend);
        }
        
        return trends;
    }
}
