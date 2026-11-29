package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentInsightResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentInsightResponse.Insight;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.service.DepartmentDashboardService;
import com.smartcampus.campusIntellect.campus.service.DepartmentInsightService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of {@link DepartmentInsightService}.
 *
 * <p>The findings are worked out from the department's own records against rules written here.
 * No language model is involved, and the response says so by carrying the figure each finding
 * rests on: a reader can check every line rather than take it on trust.
 *
 * <p>The thresholds are configuration, not constants in the code. What counts as too many
 * students per teacher is a decision each institute makes, and changing it should not need a
 * release.
 */
@Service("campusDepartmentInsightService")
public class DepartmentInsightServiceImpl implements DepartmentInsightService {

    private static final Logger logger = LogManager.getLogger(DepartmentInsightServiceImpl.class);

    private static final String READ_FAILED = "The department's findings could not be worked out.";

    private static final String CRITICAL = "CRITICAL";
    private static final String WARNING = "WARNING";
    private static final String INFO = "INFO";

    private final DepartmentDashboardService dashboards;

    /** Above this many active students per teacher, the department is flagged as stretched. */
    @Value("${campus.insights.students-per-teacher-ceiling:25}")
    private double studentsPerTeacherCeiling;

    /** At or below this many active students per teacher, the department is flagged as thin. */
    @Value("${campus.insights.students-per-teacher-floor:5}")
    private double studentsPerTeacherFloor;

    public DepartmentInsightServiceImpl(DepartmentDashboardService dashboards) {
        this.dashboards = dashboards;
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentInsightResponse forDepartment(String departmentPublicId) {
        logger.info("Inside DepartmentInsightServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            DepartmentDashboardResponse figures = dashboards.forDepartment(departmentPublicId);

            List<Insight> insights = new ArrayList<>();
            addStaffingInsights(insights, figures);
            addTeachingInsights(insights, figures);
            addEnrolmentInsights(insights, figures);
            addContactInsights(insights, figures);

            logger.debug("Department {} produced {} finding(s)", departmentPublicId, insights.size());

            return toResponse(insights);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to work out the findings for department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /** Whether the department has people, and whether they are all still in post. */
    private void addStaffingInsights(List<Insight> insights, DepartmentDashboardResponse figures) {
        if (figures.getStaffTotal() == 0) {
            insights.add(insight("staff.none", "CI_INSIGHT_NO_STAFF", CRITICAL,
                    "Nobody is attached to this department yet.",
                    "0 staff"));
            return;
        }

        long inactive = figures.getStaffTotal() - figures.getStaffActive();
        if (inactive > 0) {
            insights.add(insight("staff.inactive", "CI_INSIGHT_INACTIVE_STAFF", INFO,
                    inactive + " of " + figures.getStaffTotal()
                            + " staff are not currently active - on leave, resigned or retired.",
                    inactive + " of " + figures.getStaffTotal()));
        }
    }

    /** Whether there are teachers at all, and whether they are stretched. */
    private void addTeachingInsights(List<Insight> insights, DepartmentDashboardResponse figures) {
        if (figures.getStaffActive() > 0 && figures.getStaffTeaching() == 0) {
            insights.add(insight("staff.noTeachers", "CI_INSIGHT_NO_TEACHERS", WARNING,
                    "The department has staff but none of them teach.",
                    figures.getStaffActive() + " active, 0 teaching"));
            return;
        }

        Double ratio = figures.getStudentsPerTeacher();
        if (ratio == null || figures.getStudentActive() == 0) {
            return;
        }

        if (ratio > studentsPerTeacherCeiling) {
            insights.add(insight("ratio.high", "CI_INSIGHT_RATIO_HIGH", WARNING,
                    "There are " + ratio + " active students for every teacher, above the "
                            + studentsPerTeacherCeiling + " this institute allows for.",
                    ratio + " students per teacher"));
        } else if (ratio <= studentsPerTeacherFloor) {
            insights.add(insight("ratio.low", "CI_INSIGHT_RATIO_LOW", INFO,
                    "There are " + ratio + " active students for every teacher, which is light.",
                    ratio + " students per teacher"));
        }
    }

    /** Whether the department teaches anything, and whether anyone is enrolled. */
    private void addEnrolmentInsights(List<Insight> insights, DepartmentDashboardResponse figures) {
        if (figures.getProgramTotal() == 0) {
            insights.add(insight("program.none", "CI_INSIGHT_NO_PROGRAMMES", CRITICAL,
                    "The department runs no programmes, so no students can be admitted to it.",
                    "0 programmes"));
            return;
        }

        if (figures.getProgramActive() == 0) {
            insights.add(insight("program.noneActive", "CI_INSIGHT_NO_ACTIVE_PROGRAMMES", WARNING,
                    "None of the department's " + figures.getProgramTotal()
                            + " programmes is taking students.",
                    "0 of " + figures.getProgramTotal() + " active"));
        }

        if (figures.getCourseTotal() == 0) {
            insights.add(insight("course.none", "CI_INSIGHT_NO_COURSES", WARNING,
                    "The department owns no courses, so its programmes have nothing to teach.",
                    "0 courses"));
        }

        if (figures.getProgramActive() > 0 && figures.getStudentActive() == 0) {
            insights.add(insight("student.none", "CI_INSIGHT_NO_STUDENTS", INFO,
                    "No students are enrolled on the department's programmes yet.",
                    "0 students"));
        }
    }

    /** Whether anyone outside could reach the department. */
    private void addContactInsights(List<Insight> insights, DepartmentDashboardResponse figures) {
        boolean hasEmail = figures.getDepartment().getEmail() != null;
        boolean hasPhone = figures.getDepartment().getPhone() != null;

        if (!hasEmail && !hasPhone) {
            insights.add(insight("contact.none", "CI_INSIGHT_NO_CONTACT", INFO,
                    "The department has no email address or phone number recorded.",
                    null));
        }

        if (figures.getDepartment().isHeadVacant()) {
            insights.add(insight("head.vacant", "CI_INSIGHT_NO_HEAD", WARNING,
                    "The department has no head assigned.",
                    null));
        }
    }

    /** One finding. */
    private Insight insight(String key, String titleKey, String severity, String message, String evidence) {
        Insight insight = new Insight();
        insight.setKey(key);
        insight.setTitleKey(titleKey);
        insight.setSeverity(severity);
        insight.setMessage(message);
        insight.setEvidence(evidence);
        return insight;
    }

    /**
     * The findings in the order they should be read.
     *
     * <p>Most serious first: somebody scanning the top of the list should see what stops the
     * department working before what is merely worth knowing.
     */
    private DepartmentInsightResponse toResponse(List<Insight> insights) {
        insights.sort((left, right) -> Integer.compare(weight(right.getSeverity()), weight(left.getSeverity())));

        DepartmentInsightResponse response = new DepartmentInsightResponse();
        response.setGeneratedAt(LocalDateTime.now().toString());
        response.setInsights(insights);
        return response;
    }

    private int weight(String severity) {
        if (CRITICAL.equals(severity)) {
            return 3;
        }
        return WARNING.equals(severity) ? 2 : 1;
    }
}
