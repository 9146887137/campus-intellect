package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse;
import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse.AtRiskStudent;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.AtRiskStudentDao;
import com.smartcampus.campusIntellect.campus.service.AtRiskStudentService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementation of {@link AtRiskStudentService}.
 *
 * <p>The DAO brings back every active student with three figures; the rules are applied here.
 * That split is the point: the query stays a query, and what the institute considers risky is
 * one readable method with its thresholds in configuration.
 *
 * <p>Nothing here predicts anything. A student is on the list because of something already
 * recorded about them, and the reason says which figure put them there.
 */
@Service("campusAtRiskStudentService")
public class AtRiskStudentServiceImpl implements AtRiskStudentService {

    private static final Logger logger = LogManager.getLogger(AtRiskStudentServiceImpl.class);

    private static final String READ_FAILED = "The department's students could not be examined.";

    private static final int MAX_LIMIT = 200;
    private static final int MIN_LIMIT = 1;

    /** Attendance and backlogs weigh more than money: one stops a student sitting the exam. */
    private static final int WEIGHT_ATTENDANCE = 2;
    private static final int WEIGHT_BACKLOGS = 2;
    private static final int WEIGHT_FEES = 1;

    private static final int HIGH_FROM = 4;
    private static final int MEDIUM_FROM = 2;

    private final DepartmentService departments;
    private final AtRiskStudentDao students;
    private final CoreUserIntegrationService coreUsers;

    /** Below this attendance, a student is flagged. */
    @Value("${campus.risk.attendance-percentage:75}")
    private double attendanceFloor;

    /** At or above this many published failures, a student is flagged. */
    @Value("${campus.risk.backlog-count:1}")
    private long backlogCeiling;

    /** Whether money owed puts a student on the list at all. */
    @Value("${campus.risk.include-fees:true}")
    private boolean includeFees;

    public AtRiskStudentServiceImpl(DepartmentService departments,
                                    AtRiskStudentDao students,
                                    CoreUserIntegrationService coreUsers) {
        this.departments = departments;
        this.students = students;
        this.coreUsers = coreUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public AtRiskStudentsResponse forDepartment(String departmentPublicId, int limit) {
        logger.info("Inside AtRiskStudentServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            List<AtRiskStudent> considered = students.forDepartment(caller.getInstituteId(), departmentId);
            List<AtRiskStudent> flagged = flag(considered);

            logger.debug("Department {}: {} of {} student(s) flagged",
                    departmentPublicId, flagged.size(), considered.size());

            return toResponse(considered.size(), flagged, clamp(limit));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to examine the students of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /** The students who trip at least one rule, each carrying its reasons and a score. */
    private List<AtRiskStudent> flag(List<AtRiskStudent> considered) {
        List<AtRiskStudent> flagged = new ArrayList<>();

        for (AtRiskStudent student : considered) {
            List<String> reasons = reasonsFor(student);
            if (reasons.isEmpty()) {
                continue;
            }
            student.setReasons(reasons);
            student.setRiskScore(scoreFor(student));
            student.setRiskBand(bandFor(student.getRiskScore()));
            flagged.add(student);
        }
        return flagged;
    }

    /**
     * Why this student is on the list, in plain words with the figures.
     *
     * <p>Attendance that has never been recorded is not poor attendance, so a null is left
     * alone rather than treated as zero.
     */
    private List<String> reasonsFor(AtRiskStudent student) {
        List<String> reasons = new ArrayList<>();

        Double attendance = student.getAttendancePercentage();
        if (attendance != null && attendance < attendanceFloor) {
            reasons.add("Attendance is " + attendance + "%, below the " + attendanceFloor + "% required.");
        }

        if (student.getBacklogs() >= backlogCeiling) {
            reasons.add(student.getBacklogs() + " published failure(s) still outstanding.");
        }

        if (includeFees && student.getOverdueInvoices() > 0) {
            reasons.add(student.getOverdueInvoices() + " invoice(s) past due, "
                    + amount(student.getOverdueAmount()) + " owing.");
        }

        return reasons;
    }

    /** The weighted count of concerns. Small and whole, because that is what it is. */
    private int scoreFor(AtRiskStudent student) {
        int score = 0;

        Double attendance = student.getAttendancePercentage();
        if (attendance != null && attendance < attendanceFloor) {
            score += WEIGHT_ATTENDANCE;
        }
        if (student.getBacklogs() >= backlogCeiling) {
            score += WEIGHT_BACKLOGS;
        }
        if (includeFees && student.getOverdueInvoices() > 0) {
            score += WEIGHT_FEES;
        }
        return score;
    }

    private String bandFor(int score) {
        if (score >= HIGH_FROM) {
            return "HIGH";
        }
        return score >= MEDIUM_FROM ? "MEDIUM" : "LOW";
    }

    /**
     * The response: the worst first, cut to the limit, with totals over everybody.
     *
     * <p>The counts are over all the flagged students, not over the page returned - a list
     * showing twenty of forty should still say forty.
     */
    private AtRiskStudentsResponse toResponse(int considered, List<AtRiskStudent> flagged, int limit) {
        flagged.sort(Comparator
                .comparingInt(AtRiskStudent::getRiskScore).reversed()
                .thenComparing(AtRiskStudent::getAdmissionNumber));

        AtRiskStudentsResponse response = new AtRiskStudentsResponse();
        response.setStudentsConsidered(considered);
        response.setStudentsAtRisk(flagged.size());
        response.setFlaggedForAttendance(countReason(flagged, "Attendance"));
        response.setFlaggedForBacklogs(countReason(flagged, "published failure"));
        response.setFlaggedForFees(countReason(flagged, "past due"));
        response.setStudents(flagged.stream().limit(limit).toList());
        return response;
    }

    private long countReason(List<AtRiskStudent> flagged, String fragment) {
        return flagged.stream()
                .filter(student -> student.getReasons().stream().anyMatch(reason -> reason.contains(fragment)))
                .count();
    }

    private int clamp(int limit) {
        return Math.min(Math.max(limit, MIN_LIMIT), MAX_LIMIT);
    }

    private String amount(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}
