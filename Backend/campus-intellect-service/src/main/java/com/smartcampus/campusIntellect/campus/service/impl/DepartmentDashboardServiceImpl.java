package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.model.CourseStatus;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import com.smartcampus.campusIntellect.campus.service.CourseService;
import com.smartcampus.campusIntellect.campus.service.DepartmentDashboardService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Implementation of {@link DepartmentDashboardService}.
 *
 * <p>Every figure comes from the service that owns those rows, so each one is counted with the
 * same rules the corresponding list uses - a department's "42 students" is the same 42 the
 * student list shows, because it is the same query.
 */
@Service("campusDepartmentDashboardService")
public class DepartmentDashboardServiceImpl implements DepartmentDashboardService {

    private static final Logger logger = LogManager.getLogger(DepartmentDashboardServiceImpl.class);

    private static final String READ_FAILED = "The department's figures could not be read.";

    private final DepartmentService departments;
    private final StaffService staff;
    private final ProgramService programs;
    private final CourseService courses;
    private final StudentService students;

    public DepartmentDashboardServiceImpl(DepartmentService departments,
                                          StaffService staff,
                                          ProgramService programs,
                                          CourseService courses,
                                          StudentService students) {
        this.departments = departments;
        this.staff = staff;
        this.programs = programs;
        this.courses = courses;
        this.students = students;
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDashboardResponse forDepartment(String departmentPublicId) {
        logger.info("Inside DepartmentDashboardServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            DepartmentResponse department = departments.findByPublicId(departmentPublicId);
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            DepartmentDashboardResponse dashboard = new DepartmentDashboardResponse();
            dashboard.setDepartment(department);
            applyStaffFigures(dashboard, departmentId);
            applyAcademicFigures(dashboard, departmentId);
            applyStudentFigures(dashboard, departmentId);
            dashboard.setStudentsPerTeacher(
                    ratio(dashboard.getStudentActive(), dashboard.getStaffTeaching()));

            logger.debug("Department {} has {} staff, {} programmes, {} courses and {} students",
                    departmentPublicId, dashboard.getStaffTotal(), dashboard.getProgramTotal(),
                    dashboard.getCourseTotal(), dashboard.getStudentTotal());

            return dashboard;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the figures for department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /** How many people the department has, in total, working, and teaching. */
    private void applyStaffFigures(DepartmentDashboardResponse dashboard, Long departmentId) {
        dashboard.setStaffTotal(staff.countForDepartment(departmentId, null, null));
        dashboard.setStaffActive(staff.countForDepartment(departmentId, StaffStatus.ACTIVE, null));
        dashboard.setStaffTeaching(
                staff.countForDepartment(departmentId, StaffStatus.ACTIVE, StaffCategory.TEACHING));
    }

    /** What the department teaches: its programmes and the courses it owns. */
    private void applyAcademicFigures(DepartmentDashboardResponse dashboard, Long departmentId) {
        dashboard.setProgramTotal(programs.countForDepartment(departmentId, null));
        dashboard.setProgramActive(programs.countForDepartment(departmentId, ProgramStatus.ACTIVE));
        dashboard.setCourseTotal(courses.countForDepartment(departmentId, CourseStatus.ACTIVE));
    }

    /** How many students are on the department's programmes. */
    private void applyStudentFigures(DepartmentDashboardResponse dashboard, Long departmentId) {
        dashboard.setStudentTotal(students.countForDepartment(departmentId, null));
        dashboard.setStudentActive(students.countForDepartment(departmentId, StudentStatus.ACTIVE));
    }

    /**
     * Students per teacher, to one decimal place.
     *
     * <p>Null rather than zero or infinity when there are no teachers: "0.0 students per teacher"
     * would read as a staffed department with no students, which is the opposite of the truth.
     *
     * @param studentCount active students
     * @param teacherCount active teaching staff
     * @return the ratio, or null when it cannot be worked out
     */
    private Double ratio(long studentCount, long teacherCount) {
        if (teacherCount <= 0) {
            return null;
        }
        return BigDecimal.valueOf(studentCount)
                .divide(BigDecimal.valueOf(teacherCount), 1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
