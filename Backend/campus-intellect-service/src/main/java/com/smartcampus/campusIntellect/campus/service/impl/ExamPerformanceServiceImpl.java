package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.ExamResultDao;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.ExamPerformanceService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Implementation of {@link ExamPerformanceService}.
 *
 * <p>Same shape as the other services here: what was asked for, the work in small methods, and
 * the two catches - one for this service's own decisions, one for what nobody planned.
 */
@Service("campusExamPerformanceService")
public class ExamPerformanceServiceImpl implements ExamPerformanceService {

    private static final Logger logger = LogManager.getLogger(ExamPerformanceServiceImpl.class);

    private static final String READ_FAILED = "The department's results could not be read.";

    private final DepartmentService departments;
    private final ExamResultDao results;
    private final CoreUserIntegrationService coreUsers;

    /** How many courses to list. Enough to act on, not a second copy of the course list. */
    @Value("${campus.performance.weakest-courses:8}")
    private int weakestCourses;

    public ExamPerformanceServiceImpl(DepartmentService departments,
                                      ExamResultDao results,
                                      CoreUserIntegrationService coreUsers) {
        this.departments = departments;
        this.results = results;
        this.coreUsers = coreUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public ExamPerformanceResponse forDepartment(String departmentPublicId) {
        logger.info("Inside ExamPerformanceServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            ExamPerformanceResponse performance =
                    toSummary(results.summary(caller.getInstituteId(), departmentId));

            performance.setGrades(results.gradeDistribution(caller.getInstituteId(), departmentId));
            performance.setCourses(results.byCourse(caller.getInstituteId(), departmentId, weakestCourses));

            logger.debug("Department {} has {} published result(s)",
                    departmentPublicId, performance.getResultsPublished());

            return performance;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the results of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * The totals row as the API returns it.
     *
     * <p>The pass rate is over passed and failed only. Results that are withheld, absent or
     * incomplete are neither a pass nor a failure, and counting them as failures would make a
     * department look worse the more exams it is still processing.
     */
    private ExamPerformanceResponse toSummary(Object[] row) {
        ExamPerformanceResponse performance = new ExamPerformanceResponse();
        performance.setResultsPublished(toLong(row[0]));
        performance.setPassed(toLong(row[1]));
        performance.setFailed(toLong(row[2]));
        performance.setAveragePercentage(toDouble(row[3]));

        long decided = performance.getPassed() + performance.getFailed();
        performance.setPassRate(decided == 0
                ? null
                : round(performance.getPassed() * 100.0 / decided));

        return performance;
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private Double toDouble(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal decimal
                ? round(decimal.doubleValue())
                : round(((Number) value).doubleValue());
    }

    private Double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
