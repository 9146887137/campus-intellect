package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.StaffFeedbackRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.OfferingFeedback;
import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.repository.OfferingFeedbackRepository;
import com.smartcampus.campusIntellect.campus.repository.StaffPerformanceDao;
import com.smartcampus.campusIntellect.campus.repository.StaffRepository;
import com.smartcampus.campusIntellect.campus.service.StaffPerformanceService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Implementation of {@link StaffPerformanceService}.
 *
 * <p>Reads five separate questions and puts them in one answer, because the screen asks them
 * together and five round trips to draw one page is five chances for the figures to disagree
 * about when they were taken.
 *
 * <p>Nothing here is stored as a total. A teacher's rating is the average of the feedback rows
 * at the moment it is read, their week is the published timetable as it stands, and their
 * results are the marks recorded against their offerings - so no figure can quietly go stale.
 */
@Service("campusStaffPerformanceService")
public class StaffPerformanceServiceImpl implements StaffPerformanceService {

    private static final Logger logger = LogManager.getLogger(StaffPerformanceServiceImpl.class);

    private static final String NOT_FOUND = "No member of staff with id %s at this institute.";
    private static final String READ_FAILED = "The performance figures could not be read.";
    private static final String SAVE_FAILED = "The feedback could not be recorded.";

    private static final String NOT_THEIR_OFFERING =
            "This person does not teach that offering, so there is nothing to give feedback on.";
    private static final String NOT_REGISTERED =
            "Feedback can only be given by a student registered on that offering.";
    private static final String ALREADY_GIVEN =
            "You have already given feedback on this teaching.";

    /** How many criteria make up the overall score. */
    private static final int CRITERIA = 5;

    private final StaffRepository staff;
    private final StaffPerformanceDao performance;
    private final OfferingFeedbackRepository feedback;
    private final CoreUserIntegrationService coreUsers;

    /** What a period lasts where the institution has not said. */
    private final int defaultPeriodMinutes;

    public StaffPerformanceServiceImpl(
            StaffRepository staff,
            StaffPerformanceDao performance,
            OfferingFeedbackRepository feedback,
            CoreUserIntegrationService coreUsers,
            @Value("${campus.timetable.default-period-minutes:60}") int defaultPeriodMinutes) {
        this.staff = staff;
        this.performance = performance;
        this.feedback = feedback;
        this.coreUsers = coreUsers;
        this.defaultPeriodMinutes = defaultPeriodMinutes;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffPerformanceResponse forStaff(String staffPublicId) {
        logger.info("Inside StaffPerformanceServiceImpl method forStaff for {}", staffPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff member = requireStaff(staffPublicId, caller);

            return figuresFor(member, caller);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the performance of staff {}", staffPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StaffPerformanceResponse recordFeedback(String staffPublicId, StaffFeedbackRequest request) {
        logger.info("Inside StaffPerformanceServiceImpl method recordFeedback for staff {}",
                staffPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff member = requireStaff(staffPublicId, caller);

            Long offeringId = requireTheirOffering(request.getOfferingPublicId(), member, caller);
            Long studentId = requireRegisteredStudent(offeringId, caller);

            rejectSecondOpinion(offeringId, member, studentId, caller);

            feedback.save(newFeedback(request, member, offeringId, studentId, caller));

            logger.info("Recorded feedback on staff {} for offering {}",
                    staffPublicId, request.getOfferingPublicId());

            return figuresFor(member, caller);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to record feedback on staff {}", staffPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    /** The five questions, asked together so every figure is of the same moment. */
    private StaffPerformanceResponse figuresFor(Staff member, CallerContext caller) {
        Long institute = caller.getInstituteId();
        Long staffId = member.getId();

        StaffPerformanceResponse response = new StaffPerformanceResponse();
        response.setStaffPublicId(member.getPublicId());
        response.setRating(performance.ratingFor(institute, staffId));
        response.setWeeklyLoad(performance.weeklyLoadFor(institute, staffId, defaultPeriodMinutes));
        response.setSubjects(performance.subjectsFor(institute, staffId));
        response.setOutcomes(performance.outcomesFor(institute, staffId));
        response.setSessions(performance.sessionsFor(institute, staffId));
        return response;
    }

    /** A new feedback row, with everything the student is not allowed to choose settled here. */
    private OfferingFeedback newFeedback(StaffFeedbackRequest request, Staff member,
                                         Long offeringId, Long studentId, CallerContext caller) {
        OfferingFeedback row = new OfferingFeedback();
        row.setPublicId(newPublicId());
        row.setInstitutionId(member.getInstitutionId());
        row.setOfferingId(offeringId);
        row.setStaffId(member.getId());
        row.setStudentId(studentId);

        row.setTeachingScore(request.getTeachingScore());
        row.setClarityScore(request.getClarityScore());
        row.setEngagementScore(request.getEngagementScore());
        row.setFairnessScore(request.getFairnessScore());
        row.setAvailabilityScore(request.getAvailabilityScore());
        row.setOverallScore(averageOf(request));

        row.setComments(blankToNull(request.getComments()));
        row.setSubmittedAt(LocalDateTime.now());

        return CampusAudit.stampNew(row, caller);
    }

    /**
     * The average of the five criteria.
     *
     * <p>Worked out here rather than taken from the caller: it is the column a list of teachers
     * is ordered by, and a figure a client could send is a figure a client could choose.
     */
    private BigDecimal averageOf(StaffFeedbackRequest request) {
        int total = request.getTeachingScore()
                + request.getClarityScore()
                + request.getEngagementScore()
                + request.getFairnessScore()
                + request.getAvailabilityScore();

        return BigDecimal.valueOf(total)
                .divide(BigDecimal.valueOf(CRITERIA), 2, RoundingMode.HALF_UP);
    }

    private Staff requireStaff(String publicId, CallerContext caller) {
        return staff.findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    private Long requireTheirOffering(String offeringPublicId, Staff member, CallerContext caller) {
        Long offeringId = performance.offeringTaughtBy(
                caller.getInstituteId(), offeringPublicId, member.getId());

        if (offeringId == null) {
            throw new InvalidReferenceException("offeringPublicId", NOT_THEIR_OFFERING);
        }
        return offeringId;
    }

    /**
     * The student behind the caller.
     *
     * <p>Taken from the signed-in user rather than the payload: feedback filed as somebody else
     * would be worse than no feedback at all, and a field for the student id would be exactly
     * that.
     */
    private Long requireRegisteredStudent(Long offeringId, CallerContext caller) {
        Long studentId = performance.registeredStudent(
                caller.getInstituteId(), offeringId, caller.getUserId());

        if (studentId == null) {
            throw new InvalidReferenceException("offeringPublicId", NOT_REGISTERED);
        }
        return studentId;
    }

    private void rejectSecondOpinion(Long offeringId, Staff member, Long studentId,
                                     CallerContext caller) {
        boolean already = feedback.existsByCustomerIdAndOfferingIdAndStaffIdAndStudentId(
                caller.getInstituteId(), offeringId, member.getId(), studentId);

        if (already) {
            throw new DuplicateResourceException(ALREADY_GIVEN);
        }
    }

    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
