package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse.MonthlyAttendance;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.AttendanceDao;
import com.smartcampus.campusIntellect.campus.service.AttendancePerformanceService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementation of {@link AttendancePerformanceService}.
 *
 * <p>The window is counted back from the first of this month, so a month that has only just
 * started does not shorten the series by one.
 */
@Service("campusAttendancePerformanceService")
public class AttendancePerformanceServiceImpl implements AttendancePerformanceService {

    private static final Logger logger = LogManager.getLogger(AttendancePerformanceServiceImpl.class);

    private static final String READ_FAILED = "The department's attendance could not be read.";

    /** A year at most: beyond that the chart is unreadable and the query stops being cheap. */
    private static final int MAX_MONTHS = 12;
    private static final int MIN_MONTHS = 1;

    private final DepartmentService departments;
    private final AttendanceDao attendance;
    private final CoreUserIntegrationService coreUsers;

    public AttendancePerformanceServiceImpl(DepartmentService departments,
                                            AttendanceDao attendance,
                                            CoreUserIntegrationService coreUsers) {
        this.departments = departments;
        this.attendance = attendance;
        this.coreUsers = coreUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public AttendancePerformanceResponse forDepartment(String departmentPublicId, int months) {
        logger.info("Inside AttendancePerformanceServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            List<MonthlyAttendance> series = attendance.monthly(
                    caller.getInstituteId(), departmentId, startOfWindow(months));

            AttendancePerformanceResponse performance = new AttendancePerformanceResponse();
            performance.setMonths(series);
            performance.setOverallRate(overallRate(series));
            applyThreshold(performance, caller.getInstituteId(), departmentId);

            logger.debug("Department {} has attendance in {} month(s)", departmentPublicId, series.size());

            return performance;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the attendance of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /** The first day of the earliest month in the window. */
    private LocalDate startOfWindow(int months) {
        int window = Math.min(Math.max(months, MIN_MONTHS), MAX_MONTHS);
        return LocalDate.now().withDayOfMonth(1).minusMonths(window - 1L);
    }

    /**
     * Attendance across the whole window.
     *
     * <p>Marks over marks, not the mean of the monthly rates: a month with forty marks should
     * not weigh the same as one with four thousand.
     */
    private Double overallRate(List<MonthlyAttendance> series) {
        long marks = series.stream().mapToLong(MonthlyAttendance::getMarks).sum();
        if (marks == 0) {
            return null;
        }
        long present = series.stream().mapToLong(MonthlyAttendance::getPresent).sum();
        return Math.round(present * 1000.0 / marks) / 10.0;
    }

    /** How many students are short of the threshold, out of those tracked at all. */
    private void applyThreshold(AttendancePerformanceResponse performance, Long customerId, Long departmentId) {
        Object[] row = attendance.threshold(customerId, departmentId);
        performance.setStudentsBelowThreshold(toLong(row[0]));
        performance.setStudentsTracked(toLong(row[1]));
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}
