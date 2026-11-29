package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadCandidateResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRef;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.DepartmentRole;
import com.smartcampus.campusIntellect.campus.model.EmploymentType;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffDepartmentRole;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.repository.StaffDepartmentRoleRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentHeadService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of {@link DepartmentHeadService}.
 *
 * <p>Owns {@code STAFF_DEPARTMENT_ROLE}. The department row and the staff rows belong to their
 * own services and are reached through them: this service decides who may hold the post and
 * records that they do, and neither of those is a reason to read somebody else's table.
 *
 * <p>Eligibility is checked twice over, and deliberately so. The candidate list applies the
 * rule so a screen can only offer somebody who will be accepted; the appointment applies it
 * again, because a list is a snapshot and the API is callable without one.
 */
@Service("campusDepartmentHeadService")
public class DepartmentHeadServiceImpl implements DepartmentHeadService {

    private static final Logger logger = LogManager.getLogger(DepartmentHeadServiceImpl.class);

    private static final String READ_FAILED = "The head of department could not be read.";
    private static final String SAVE_FAILED = "The appointment could not be recorded.";

    /** Why somebody may not hold the post. Each names the rule, so it can be acted on. */
    private static final String NOT_TEACHING =
            "%s is %s staff. The head of a department is an academic post, so only teaching staff may hold it.";
    private static final String NOT_PERMANENT =
            "%s is on a %s appointment. Only permanent staff may head a department, because the post has no end date.";
    private static final String NOT_ACTIVE =
            "%s is %s. Only active staff may head a department.";
    private static final String HAS_LEFT =
            "%s was relieved on %s and cannot head a department.";
    private static final String OTHER_DEPARTMENT =
            "%s belongs to another department. The head of a department comes from within it.";
    private static final String NO_DEPARTMENT =
            "%s does not belong to any department yet. Move them into this one before appointing them to head it.";
    private static final String ALREADY_HEAD =
            "%s already heads this department.";

    /**
     * The filter behind the candidate list.
     *
     * <p>In FIQL rather than in Java so the one list this service offers is the same list the
     * staff search would return for the same filter - there is no second definition of
     * "eligible" to drift.
     */
    private static final String ELIGIBLE =
            "staffCategory==TEACHING;employmentType==PERMANENT;status==ACTIVE";

    /** Enough for any department. A department with more than this has other problems. */
    private static final int CANDIDATE_LIMIT = 200;

    private final StaffDepartmentRoleRepository roles;
    private final DepartmentService departments;
    private final StaffService staff;
    private final CoreUserIntegrationService coreUsers;

    public DepartmentHeadServiceImpl(StaffDepartmentRoleRepository roles,
                                     DepartmentService departments,
                                     StaffService staff,
                                     CoreUserIntegrationService coreUsers) {
        this.roles = roles;
        this.departments = departments;
        this.staff = staff;
        this.coreUsers = coreUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentHeadResponse current(String departmentPublicId) {
        logger.debug("Inside DepartmentHeadServiceImpl method current for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            return headOf(departmentPublicId, liveHead(caller, departmentId));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the head of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentHeadCandidateResponse> candidates(String departmentPublicId) {
        logger.debug("Inside DepartmentHeadServiceImpl method candidates for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);
            StaffDepartmentRole head = liveHead(caller, departmentId);

            FiqlSearchRequest request = new FiqlSearchRequest();
            request.setFilter(ELIGIBLE);
            request.setLimit(CANDIDATE_LIMIT);
            request.setOrderBy("designation");

            List<DepartmentHeadCandidateResponse> candidates = new ArrayList<>();
            for (StaffResponse member : staff.search(request, departmentPublicId).getContent()) {
                if (member.getRelievingDate() != null) {
                    // Active but on their way out: the search cannot express this, so it is
                    // applied here rather than offering somebody who leaves on Friday.
                    continue;
                }
                candidates.add(candidateOf(member, head));
            }
            return candidates;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the candidates for department {}",
                    departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public DepartmentHeadResponse appoint(String departmentPublicId, DepartmentHeadRequest request) {
        logger.info("Inside DepartmentHeadServiceImpl method appoint for department {} and staff {}",
                departmentPublicId, request.getStaffPublicId());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            StaffResponse member = staff.findByPublicId(request.getStaffPublicId());
            refuseIfIneligible(member, departmentPublicId);

            StaffDepartmentRole outgoing = liveHead(caller, departmentId);
            String previous = outgoing == null ? null : nameOf(outgoing);

            LocalDate from = request.getEffectiveFrom() == null
                    ? LocalDate.now() : request.getEffectiveFrom();

            if (outgoing != null && outgoing.getStaffId().equals(staffIdOf(member))) {
                throw new InvalidReferenceException("staffPublicId",
                        String.format(ALREADY_HEAD, nameFor(member)));
            }

            closeLiveAppointments(caller, departmentId, from.minusDays(1));

            StaffDepartmentRole appointment = new StaffDepartmentRole();
            appointment.setStaffId(staffIdOf(member));
            appointment.setDepartmentId(departmentId);
            appointment.setRoleInDepartment(DepartmentRole.HOD);
            appointment.setValidFrom(from);
            roles.save(CampusAudit.stampNew(appointment, caller));

            departments.recordHead(departmentPublicId, staffIdOf(member));

            logger.info("{} now heads department {} from {}",
                    member.getEmployeeCode(), departmentPublicId, from);

            DepartmentHeadResponse head = headOf(departmentPublicId, appointment, member);
            head.setPreviousHeadName(previous);
            return head;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to appoint the head of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public DepartmentHeadResponse vacate(String departmentPublicId) {
        logger.info("Inside DepartmentHeadServiceImpl method vacate for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            StaffDepartmentRole outgoing = liveHead(caller, departmentId);
            String previous = outgoing == null ? null : nameOf(outgoing);

            /* Their last day is today, not yesterday: somebody who steps down this morning
               held the post this morning. */
            closeLiveAppointments(caller, departmentId, LocalDate.now());
            departments.recordHead(departmentPublicId, null);

            DepartmentHeadResponse head = headOf(departmentPublicId, null);
            head.setPreviousHeadName(previous);
            return head;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to vacate the head of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    // ---- The rule -----------------------------------------------------------

    /**
     * Refuses somebody who may not hold the post, saying which rule they fail.
     *
     * <p>One message per rule, naming the person and the fact that disqualifies them. "Not
     * eligible" is true and useless; "on a contract appointment" tells an administrator what to
     * change.
     */
    private void refuseIfIneligible(StaffResponse member, String departmentPublicId) {
        String name = nameFor(member);

        if (member.getStaffCategory() != StaffCategory.TEACHING) {
            throw new InvalidReferenceException("staffPublicId",
                    String.format(NOT_TEACHING, name, categoryWords(member.getStaffCategory())));
        }
        if (member.getEmploymentType() != EmploymentType.PERMANENT) {
            throw new InvalidReferenceException("staffPublicId",
                    String.format(NOT_PERMANENT, name, employmentWords(member.getEmploymentType())));
        }
        if (member.getStatus() != StaffStatus.ACTIVE) {
            throw new InvalidReferenceException("staffPublicId",
                    String.format(NOT_ACTIVE, name, statusWords(member.getStatus())));
        }
        if (member.getRelievingDate() != null) {
            throw new InvalidReferenceException("staffPublicId",
                    String.format(HAS_LEFT, name, member.getRelievingDate()));
        }
        if (member.getDepartmentPublicId() == null) {
            throw new InvalidReferenceException("staffPublicId", String.format(NO_DEPARTMENT, name));
        }
        if (!member.getDepartmentPublicId().equals(departmentPublicId)) {
            throw new InvalidReferenceException("staffPublicId", String.format(OTHER_DEPARTMENT, name));
        }
    }

    // ---- The appointments ---------------------------------------------------

    /** The live HOD appointment, or null where the post is vacant. */
    private StaffDepartmentRole liveHead(CallerContext caller, Long departmentId) {
        List<StaffDepartmentRole> live = roles
                .findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                        caller.getInstituteId(), departmentId, DepartmentRole.HOD);

        return live.isEmpty() ? null : live.get(0);
    }

    /**
     * Ends every live appointment to the post on a given day.
     *
     * <p>The caller says which day, because the two cases differ: a handover ends the outgoing
     * term the day before the new one starts, so the two cannot overlap and a reader asking who
     * headed the department on a given day gets one answer; stepping down ends it today,
     * because somebody who resigns this morning held the post this morning.
     *
     * <p>Every live row rather than the newest: the database allows one per person, and leaving
     * a second behind would make "who heads this?" a matter of which row was read first.
     */
    private void closeLiveAppointments(CallerContext caller, Long departmentId, LocalDate lastDay) {
        for (StaffDepartmentRole appointment : roles
                .findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                        caller.getInstituteId(), departmentId, DepartmentRole.HOD)) {

            /* An appointment cannot end before it began. Where the new one starts on the same
               day the old one did - a correction, usually - the old row ends on its own start
               date rather than the day before it. */
            appointment.setValidTill(lastDay.isBefore(appointment.getValidFrom())
                    ? appointment.getValidFrom() : lastDay);

            roles.save(CampusAudit.stampChange(appointment, caller));
        }
    }

    // ---- Answers ------------------------------------------------------------

    /** The post as it stands, from the live appointment or from nothing. */
    private DepartmentHeadResponse headOf(String departmentPublicId, StaffDepartmentRole appointment) {
        DepartmentHeadResponse head = new DepartmentHeadResponse();
        head.setDepartmentPublicId(departmentPublicId);

        if (appointment == null) {
            head.setVacant(true);
            return head;
        }

        StaffRef ref = staffBehind(appointment);
        head.setVacant(ref == null);
        head.setSince(appointment.getValidFrom());

        if (ref != null) {
            head.setStaffPublicId(ref.publicId());
            head.setEmployeeCode(ref.employeeCode());
            head.setFullName(ref.fullName());
            head.setDesignation(ref.designation());
        }
        return head;
    }

    /** The same, for the appointment just written, whose person is already in hand. */
    private DepartmentHeadResponse headOf(String departmentPublicId,
                                          StaffDepartmentRole appointment,
                                          StaffResponse member) {
        DepartmentHeadResponse head = new DepartmentHeadResponse();
        head.setDepartmentPublicId(departmentPublicId);
        head.setVacant(false);
        head.setSince(appointment.getValidFrom());
        head.setStaffPublicId(member.getPublicId());
        head.setEmployeeCode(member.getEmployeeCode());
        head.setFullName(member.getFullName());
        head.setDesignation(member.getDesignation());
        return head;
    }

    private DepartmentHeadCandidateResponse candidateOf(StaffResponse member,
                                                        StaffDepartmentRole head) {
        DepartmentHeadCandidateResponse candidate = new DepartmentHeadCandidateResponse();
        candidate.setStaffPublicId(member.getPublicId());
        candidate.setEmployeeCode(member.getEmployeeCode());
        candidate.setFullName(member.getFullName());
        candidate.setDesignation(member.getDesignation());
        candidate.setHighestQualification(member.getHighestQualification());
        candidate.setSpecialization(member.getSpecialization());
        candidate.setJoiningDate(member.getJoiningDate());
        candidate.setCurrent(head != null && currentHeadIs(head, member));
        return candidate;
    }

    /**
     * The member of staff an appointment names.
     *
     * <p>Through the staff service, which owns them: this service holds an id because the
     * appointment row does, not because it may read the staff table. A missing answer means
     * the row is there and the person is not, and the post reads as vacant rather than
     * failing.
     */
    private StaffRef staffBehind(StaffDepartmentRole appointment) {
        return staff.refsByIdForCaller(List.of(appointment.getStaffId()))
                .get(appointment.getStaffId());
    }

    private String nameOf(StaffDepartmentRole appointment) {
        StaffRef ref = staffBehind(appointment);
        if (ref == null) {
            return null;
        }
        return ref.fullName() == null || ref.fullName().isBlank()
                ? ref.employeeCode() : ref.fullName();
    }

    /** Their name where core gave one, and their employee code where it did not. */
    private String nameFor(StaffResponse member) {
        return member.getFullName() == null || member.getFullName().isBlank()
                ? member.getEmployeeCode() : member.getFullName();
    }

    private Long staffIdOf(StaffResponse member) {
        return staff.requireIdByPublicId(member.getPublicId());
    }

    /**
     * Whether a candidate is the person who holds the post.
     *
     * <p>Compared by public id rather than by resolving every candidate's database id: the
     * list is as long as the department and one lookup per row to answer "is this them?"
     * would be a page of queries to draw one tick.
     */
    private boolean currentHeadIs(StaffDepartmentRole head, StaffResponse member) {
        StaffRef ref = staffBehind(head);
        return ref != null && ref.publicId().equals(member.getPublicId());
    }

    private String categoryWords(StaffCategory category) {
        return category == null ? "unclassified" : category.name().toLowerCase().replace('_', ' ');
    }

    private String employmentWords(EmploymentType type) {
        return type == null ? "temporary" : type.name().toLowerCase();
    }

    private String statusWords(StaffStatus status) {
        return status == null ? "not active" : status.name().toLowerCase().replace('_', ' ');
    }
}
