package com.smartcampus.campusIntellect.service.impl;

import com.smartcampus.campusIntellect.dto.*;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.*;
import com.smartcampus.campusIntellect.repository.*;
import com.smartcampus.campusIntellect.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DashboardServiceImpl.class);

    // Premium color palette for department visualization
    private static final String[] DEPARTMENT_COLORS = {
        "#9564eb", // Purple
        "#667eea", // Blue
        "#10b981", // Green
        "#f59e0b", // Orange
        "#ef4444", // Red
        "#14b8a6", // Teal
        "#ec4899", // Pink
        "#8b5cf6", // Violet
        "#06b6d4", // Cyan
        "#f97316"  // Deep Orange
    };

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ClassInfoRepository classInfoRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardResponseDto getDashboardData(Long institutionId) {
        log.info("Fetching dashboard data for institution: {}", institutionId);

        Institution institution = institutionRepository.findById(institutionId.intValue())
            .orElseThrow(() -> new BusinessException("Institution not found with id: " + institutionId));

        DashboardResponseDto response = new DashboardResponseDto();

        InstitutionResponseDto instituteDto = mapInstitutionToDto(institution);
        response.setInstitute(instituteDto);

        DashboardStatsDto stats = calculateStats(institutionId);
        response.setStats(stats);

        List<DepartmentStatsDto> departmentStats = calculateDepartmentStats(institutionId);
        response.setDepartmentStats(departmentStats);

        List<StudentDistributionDto> studentDistribution = getStudentDistributionByDepartment(institutionId);
        response.setStudentDistribution(studentDistribution);

        List<TeacherDistributionDto> teacherDistribution = getTeacherDistributionByDepartment(institutionId);
        response.setTeacherDistribution(teacherDistribution);

        List<PerformanceDataDto> performanceData = calculatePerformanceData(institutionId);
        response.setPerformanceData(performanceData);

        List<TopperDto> toppers = getToppers(institutionId);
        response.setToppers(toppers);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentDistributionDto> getStudentDistributionByDepartment(Long institutionId) {
        log.info("Fetching student distribution by department for institution: {}", institutionId);

        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        List<StudentDistributionDto> distribution = new ArrayList<>();
        
        // Get total students for percentage calculation
        List<Student> allStudents = studentRepository.findAllByInstitutionId(institutionId);
        long totalStudents = allStudents.size();

        int colorIndex = 0;
        for (Department dept : departments) {
            StudentDistributionDto dto = new StudentDistributionDto();
            dto.setDepartmentId(dept.getId());
            dto.setDepartmentName(dept.getName());
            dto.setColor(DEPARTMENT_COLORS[colorIndex % DEPARTMENT_COLORS.length]);

            List<Student> deptStudents = studentRepository.findAllByInstitutionIdAndDepartmentId(
                institutionId, dept.getId());
            long count = deptStudents.size();
            dto.setStudentCount(count);

            // Calculate percentage
            double percentage = totalStudents > 0 ? (count * 100.0 / totalStudents) : 0.0;
            dto.setPercentage(Math.round(percentage * 10.0) / 10.0); // Round to 1 decimal

            if (count > 0) {
                distribution.add(dto);
            }

            colorIndex++;
        }

        return distribution;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherDistributionDto> getTeacherDistributionByDepartment(Long institutionId) {
        log.info("Fetching teacher distribution by department for institution: {}", institutionId);

        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        List<Teacher> allTeachers = teacherRepository.findAllByInstitutionId(institutionId);
        List<TeacherDistributionDto> distribution = new ArrayList<>();
        
        long totalTeachers = allTeachers.size();

        int colorIndex = 0;
        for (Department dept : departments) {
            TeacherDistributionDto dto = new TeacherDistributionDto();
            dto.setDepartmentId(dept.getId());
            dto.setDepartmentName(dept.getName());
            dto.setColor(DEPARTMENT_COLORS[colorIndex % DEPARTMENT_COLORS.length]);

            long count = allTeachers.stream()
                .filter(t -> t.getDepartment() != null && t.getDepartment().getId().equals(dept.getId()))
                .count();
            dto.setTeacherCount(count);

            // Calculate percentage
            double percentage = totalTeachers > 0 ? (count * 100.0 / totalTeachers) : 0.0;
            dto.setPercentage(Math.round(percentage * 10.0) / 10.0); // Round to 1 decimal

            if (count > 0) {
                distribution.add(dto);
            }

            colorIndex++;
        }

        return distribution;
    }

    private InstitutionResponseDto mapInstitutionToDto(Institution institution) {
        InstitutionResponseDto dto = new InstitutionResponseDto();
        dto.setId(institution.getId());
        dto.setUniqueId(institution.getUniqueId());
        dto.setName(institution.getName());
        dto.setInstitutionCode(institution.getInstitutionCode());
        dto.setType(institution.getType() != null ? institution.getType().name() : null);
        dto.setAddress(institution.getAddress());
        dto.setCity(institution.getCity());
        dto.setState(institution.getState());
        dto.setCountry(institution.getCountry());
        dto.setPincode(institution.getPincode());
        dto.setEmail(institution.getEmail());
        dto.setPhoneNumber(institution.getPhoneNumber());
        dto.setWebsite(institution.getWebsite());
        dto.setPrincipalName(institution.getPrincipalName());
        dto.setPrincipalEmail(institution.getPrincipalEmail());
        dto.setPrincipalPhone(institution.getPrincipalPhone());
        dto.setStatus(institution.getStatus() != null ? institution.getStatus().name() : null);
        dto.setDescription(institution.getDescription());
        return dto;
    }

    private DashboardStatsDto calculateStats(Long institutionId) {
        DashboardStatsDto stats = new DashboardStatsDto();

        List<Student> students = studentRepository.findAllByInstitutionId(institutionId);
        List<Teacher> teachers = teacherRepository.findAllByInstitutionId(institutionId);
        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        List<ClassInfo> classes = classInfoRepository.findAllByInstitutionId(institutionId);

        stats.setTotalStudents((long) students.size());
        stats.setTotalTeachers((long) teachers.size());
        stats.setTotalDepartments((long) departments.size());
        stats.setTotalClasses((long) classes.size());

        long activeStudents = students.stream()
            .filter(s -> s.getStatus() != null && s.getStatus().name().equals("ACTIVE"))
            .count();
        stats.setActiveStudents(activeStudents);

        long activeTeachers = teachers.stream()
            .filter(t -> t.getStatus() != null && t.getStatus().name().equals("ACTIVE"))
            .count();
        stats.setActiveTeachers(activeTeachers);

        stats.setAveragePerformance(0.0);
        stats.setPassPercentage(0.0);

        return stats;
    }

    private List<DepartmentStatsDto> calculateDepartmentStats(Long institutionId) {
        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        List<DepartmentStatsDto> stats = new ArrayList<>();

        for (Department dept : departments) {
            DepartmentStatsDto dto = new DepartmentStatsDto();
            dto.setDepartmentId(dept.getId());
            dto.setDepartmentName(dept.getName());

            List<Student> students = studentRepository.findAllByInstitutionIdAndDepartmentId(institutionId, dept.getId());
            List<Teacher> teachers = teacherRepository.findAllByInstitutionId(institutionId);
            long deptTeachers = teachers.stream()
                .filter(t -> t.getDepartment() != null && t.getDepartment().getId().equals(dept.getId()))
                .count();

            dto.setStudentCount((long) students.size());
            dto.setTeacherCount(deptTeachers);
            dto.setAveragePerformance(0.0);

            stats.add(dto);
        }

        return stats;
    }

    private List<PerformanceDataDto> calculatePerformanceData(Long institutionId) {
        return new ArrayList<>();
    }

    private List<TopperDto> getToppers(Long institutionId) {
        return new ArrayList<>();
    }
}
