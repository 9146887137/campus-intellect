package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.AccountInvitationResponse;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.CorePerson;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.QualificationRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffAssignmentResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffQualificationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRelieveRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRef;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponsibilityResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffTeachingResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreIdentityService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.StaffMapper;
import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;
import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.model.StaffQualification;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.repository.StaffDao;
import com.smartcampus.campusIntellect.campus.repository.StaffProfileDao;
import com.smartcampus.campusIntellect.campus.repository.StaffQualificationRepository;
import com.smartcampus.campusIntellect.campus.repository.StaffRepository;
import com.smartcampus.campusIntellect.campus.search.CampusSearch;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.PersonAddressService;
import com.smartcampus.campusIntellect.campus.service.StaffCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import com.smartcampus.campusIntellect.campus.service.WorkloadBands;
import com.smartcampus.campusIntellect.campus.specification.StaffSpecification;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implementation of {@link StaffService}.
 *
 * <p>Every public method has the same three parts: a line saying what was asked for, the work,
 * and two catches. The first lets this service's own decisions through untouched - a "not
 * found" is an answer and already carries its status. The second is for what nobody planned: it
 * logs the cause, which is the only record of it, and hands the caller a failure that says
 * nothing about the schema.
 *
 * <p>Appointing somebody spans two systems. The employment is this service's and is written
 * first; the person is campus-core's and is mirrored afterwards. That order is deliberate: the
 * local record is what the administrator just entered and it should not be lost because a
 * remote call failed, and the mirror is keyed on this service's own id, so repeating it links
 * the same person rather than making a second one.
 */
@Service("campusStaffService")
public class StaffServiceImpl extends AbstractService<Long, Staff> implements StaffService {

    private static final Logger logger = LogManager.getLogger(StaffServiceImpl.class);

    private static final String NOT_FOUND = "No member of staff with id %s at this institute.";
    private static final String CODE_IN_USE = "This institute already employs somebody with code %s.";
    private static final String NO_SUCH_DEPARTMENT = "This institute has no department with id %s.";
    private static final String DEFAULT_SORT = "employeeCode";

    private static final String CONFIRMED_BEFORE_JOINING =
            "The confirmation date cannot be before the joining date.";
    private static final String RELIEVED_BEFORE_JOINING =
            "The relieving date cannot be before the joining date.";
    private static final String NOT_A_LEAVING_STATUS =
            "Ending an employment needs RESIGNED, RETIRED or TERMINATED.";
    private static final String LEAVING_NEEDS_A_DATE =
            "Use the relieve operation to end an employment, so a relieving date is recorded with it.";

    /** How many codes to try before giving up and saying so. */
    private static final int MAX_CODE_ATTEMPTS = 9999;
    private static final String NO_FREE_CODE =
            "Every employee code this institute would generate is already taken.";

    private static final String SEARCH_FAILED = "The staff could not be read.";
    private static final String COUNT_FAILED = "The staff could not be counted.";
    private static final String READ_FAILED = "The member of staff could not be read.";
    private static final String CREATE_FAILED = "The appointment could not be created.";
    private static final String UPDATE_FAILED = "The appointment could not be updated.";
    private static final String RELIEVE_FAILED = "The employment could not be ended.";
    private static final String LINK_FAILED = "The account could not be linked.";
    private static final String INVITE_FAILED = "The invitation could not be sent.";
    private static final String NOT_LINKED_YET =
            "This appointment has no campus-core person behind it yet, so there is nobody to invite. "
                    + "Link the account first.";

    /** The three statuses that mean somebody has left. */
    private static final Set<StaffStatus> LEAVING =
            Set.of(StaffStatus.RESIGNED, StaffStatus.RETIRED, StaffStatus.TERMINATED);

    private final StaffRepository repository;
    private final StaffDao dao;
    private final StaffProfileDao profiles;
    private final StaffQualificationRepository qualifications;
    private final PersonAddressService addresses;
    private final StaffMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;
    private final CoreIdentityService identities;
    private final DepartmentService departments;
    private final InstitutionService institutions;
    private final StaffCodeGenerator codes;
    private final WorkloadBands bands;

    public StaffServiceImpl(StaffRepository repository,
                            StaffDao dao,
                            StaffProfileDao profiles,
                            StaffQualificationRepository qualifications,
                            PersonAddressService addresses,
                            StaffMapper mapper,
                            CoreUserIntegrationService coreUsers,
                            CoreUserDirectoryService userNames,
                            CoreIdentityService identities,
                            DepartmentService departments,
                            InstitutionService institutions,
                            StaffCodeGenerator codes,
                            WorkloadBands bands) {
        this.repository = repository;
        this.dao = dao;
        this.profiles = profiles;
        this.qualifications = qualifications;
        this.addresses = addresses;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
        this.identities = identities;
        this.departments = departments;
        this.institutions = institutions;
        this.codes = codes;
        this.bands = bands;
    }

    @Override
    protected IGenericDao<Long, Staff> getDao() {
        return dao;
    }

    // ---------------------------------------------------------------------
    // Reading
    // ---------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StaffResponse> search(FiqlSearchRequest request, String departmentPublicId) {
        logger.info("Inside StaffServiceImpl method search with filter {}",
                request == null ? null : request.getFilter());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            CampusSearch<Staff> search = searchFor(caller, departmentPublicId);

            Page<Staff> page = repository.findAll(
                    search.specificationFor(request),
                    search.pageableFor(request, DEFAULT_SORT));

            logger.debug("Read {} of {} staff at institute {}",
                    page.getNumberOfElements(), page.getTotalElements(), caller.getInstituteId());

            return search.toPagedResponse(page, request,
                    rows -> mapper.toResponses(rows, departmentsOf(rows), namesBehind(rows)));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search staff by filter", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(FiqlSearchRequest request, String departmentPublicId) {
        logger.info("Inside StaffServiceImpl method count with filter {}",
                request == null ? null : request.getFilter());
        try {
            CallerContext caller = coreUsers.resolveCaller();

            return repository.count(searchFor(caller, departmentPublicId).specificationFor(request));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count staff by filter", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StaffResponse findByPublicId(String publicId) {
        logger.info("Inside StaffServiceImpl method findByPublicId for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            return fullResponse(staff);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read staff {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CodeSuggestionResponse suggestEmployeeCode(StaffCategory category) {
        logger.info("Inside StaffServiceImpl method suggestEmployeeCode for {}", category);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            String institutionCode = institutions.requireCurrent().getCode();

            return firstFreeCode(institutionCode, category, caller.getInstituteId());

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to suggest an employee code for {}", category, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countForDepartment(Long departmentId, StaffStatus status, StaffCategory category) {
        logger.debug("Inside StaffServiceImpl method countForDepartment for department {}", departmentId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            Specification<Staff> specification = StaffSpecification.belongsTo(caller.getInstituteId())
                    .and(StaffSpecification.inDepartment(departmentId));

            if (status != null) {
                specification = specification.and(StaffSpecification.hasStatus(status));
            }
            if (category != null) {
                specification = specification.and(StaffSpecification.hasCategory(category));
            }
            return repository.count(specification);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count the staff of department {}", departmentId, unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        logger.debug("Inside StaffServiceImpl method requireIdByPublicId for staff {}", publicId);
        try {
            return requireStaff(publicId, coreUsers.resolveCaller()).getId();

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to resolve staff {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, StaffRef> refsByIdForCaller(Collection<Long> ids) {
        logger.debug("Inside StaffServiceImpl method refsByIdForCaller for {} id(s)",
                ids == null ? 0 : ids.size());

        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        try {
            CallerContext caller = coreUsers.resolveCaller();
            List<Staff> rows = repository.findAllById(ids).stream()
                    .filter(row -> caller.getInstituteId().equals(row.getCustomerId()))
                    .toList();

            /* Names come from core in one call for the whole set, the same way a list of rows
               resolves its creators: a page showing eight departments' heads should cost one
               lookup, not eight. */
            Map<Long, String> names = userNames.namesByIdFor(rows.stream()
                    .map(Staff::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet()));

            Map<Long, StaffRef> refs = new HashMap<>();
            for (Staff row : rows) {
                refs.put(row.getId(), new StaffRef(
                        row.getPublicId(),
                        row.getEmployeeCode(),
                        row.getUserId() == null ? null : names.get(row.getUserId()),
                        row.getDesignation()));
            }
            return refs;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to resolve {} member(s) of staff", ids.size(), unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // Writing
    // ---------------------------------------------------------------------

    @Override
    @Transactional
    public StaffResponse create(StaffRequest request) {
        logger.info("Inside StaffServiceImpl method create for code {}", request.getEmployeeCode());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            rejectDuplicateCode(request.getEmployeeCode(), caller.getInstituteId(), null);
            rejectLeavingStatus(request.getStatus());
            rejectContradictoryDates(request.getJoiningDate(), request.getConfirmationDate());

            Staff staff = newStaff(request, caller);
            Staff saved = repository.save(staff);

            addresses.replaceAddresses(AddressOwnerType.STAFF, saved.getId(),
                    saved.getInstitutionId(), request.getAddresses(), caller);
            storeQualifications(saved, request.getQualifications(), caller);

            linkToCore(saved, request);

            logger.info("Appointed {} ({}) at institute {}, identity {}",
                    saved.getPublicId(), saved.getEmployeeCode(), caller.getInstituteId(),
                    saved.getUserId() == null ? "pending" : saved.getUserId());

            return responseFor(saved, request);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to appoint staff with code {}", request.getEmployeeCode(), unexpected);
            throw new CampusDataAccessException(CREATE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StaffResponse update(String publicId, StaffRequest request) {
        logger.info("Inside StaffServiceImpl method update for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            applyUpdate(staff, request, caller);
            Staff saved = repository.save(staff);

            addresses.replaceAddresses(AddressOwnerType.STAFF, saved.getId(),
                    saved.getInstitutionId(), request.getAddresses(), caller);
            storeQualifications(saved, request.getQualifications(), caller);

            linkToCore(saved, request);

            logger.info("Updated staff {} at institute {}", publicId, caller.getInstituteId());

            return responseFor(saved, request);

        } catch (CampusException | ObjectOptimisticLockingFailureException expected) {
            // The stale-update failure is an answer too: the caller is told to re-read and
            // reapply, which is not something to log as a fault of this service.
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update staff {}", publicId, unexpected);
            throw new CampusDataAccessException(UPDATE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StaffResponse relieve(String publicId, StaffRelieveRequest request) {
        logger.info("Inside StaffServiceImpl method relieve for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            requireLeavingStatus(request.getStatus());
            rejectRelievingBeforeJoining(staff.getJoiningDate(), request.getRelievingDate());

            staff.setStatus(request.getStatus());
            staff.setRelievingDate(request.getRelievingDate());
            CampusAudit.stampChange(staff, caller);

            Staff saved = repository.save(staff);

            logger.info("Relieved staff {} as {} on {}", publicId, request.getStatus(),
                    request.getRelievingDate());

            return fullResponse(saved);

        } catch (CampusException | ObjectOptimisticLockingFailureException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to relieve staff {}", publicId, unexpected);
            throw new CampusDataAccessException(RELIEVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StaffResponse linkIdentity(String publicId) {
        logger.info("Inside StaffServiceImpl method linkIdentity for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            CorePerson person = staff.getUserId() == null ? null : userNames.personFor(staff.getUserId());
            Long userId = identities.mirrorStaff(identityOf(staff, person));

            staff.setUserId(userId);
            CampusAudit.stampChange(staff, caller);
            Staff saved = repository.save(staff);

            logger.info("Staff {} is now campus-core user {}", publicId, userId);

            return fullResponse(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to link staff {} to campus-core", publicId, unexpected);
            throw new CampusDataAccessException(LINK_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AccountInvitationResponse inviteToSignIn(String publicId) {
        logger.info("Inside StaffServiceImpl method inviteToSignIn for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            if (staff.getUserId() == null) {
                throw new InvalidReferenceException("userId", NOT_LINKED_YET);
            }

            CoreIdentityService.Invitation invitation = identities.inviteToSignIn(staff.getUserId());

            logger.info("Invitation for staff {}: account {}, sent {}",
                    publicId, invitation.hasAccount(), invitation.sent());

            return toInvitationResponse(staff, invitation);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to invite staff {} to sign in", publicId, unexpected);
            throw new CampusDataAccessException(INVITE_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The profile
    // ---------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public StaffTeachingResponse teachingFor(String publicId) {
        logger.info("Inside StaffServiceImpl method teachingFor staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            List<StaffAssignmentResponse> assignments =
                    profiles.assignmentsFor(caller.getInstituteId(), staff.getId());
            double assigned = profiles.assignedHoursFor(caller.getInstituteId(), staff.getId());

            return toTeaching(staff, assignments, assigned);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the teaching of staff {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffQualificationResponse> qualificationsFor(String publicId) {
        logger.info("Inside StaffServiceImpl method qualificationsFor staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            return toQualificationResponses(qualifications
                    .findByCustomerIdAndStaffIdOrderByCompletionYearDescIdDesc(
                            caller.getInstituteId(), staff.getId()));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the qualifications of staff {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public List<StaffQualificationResponse> replaceQualifications(
            String publicId, List<QualificationRequest> requests) {
        logger.info("Inside StaffServiceImpl method replaceQualifications for staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            qualifications.deleteByCustomerIdAndStaffId(caller.getInstituteId(), staff.getId());
            qualifications.flush();

            List<StaffQualification> saved = qualifications.saveAll(
                    newQualifications(requests, staff, caller));

            logger.info("Stored {} qualification(s) for staff {}", saved.size(), publicId);

            return toQualificationResponses(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to save the qualifications of staff {}", publicId, unexpected);
            throw new CampusDataAccessException(UPDATE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffResponsibilityResponse> responsibilitiesFor(String publicId) {
        logger.info("Inside StaffServiceImpl method responsibilitiesFor staff {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Staff staff = requireStaff(publicId, caller);

            return profiles.responsibilitiesFor(caller.getInstituteId(), staff.getId());

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the responsibilities of staff {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    /**
     * The generic search over staff.
     *
     * <p>What is always true is built here and passed in, so the institute - and the department
     * where the caller named one - is part of every query this service runs and part of no
     * filter a caller writes.
     */
    private CampusSearch<Staff> searchFor(CallerContext caller, String departmentPublicId) {
        Specification<Staff> always = StaffSpecification.belongsTo(caller.getInstituteId());

        Specification<Staff> department =
                StaffSpecification.inDepartment(departments.requireIdByPublicId(departmentPublicId));
        if (department != null) {
            always = always.and(department);
        }
        return CampusSearch.of(StaffSpecification.SEARCHABLE, always);
    }

    /** A new row, with everything the caller is not allowed to choose settled here. */
    private Staff newStaff(StaffRequest request, CallerContext caller) {
        Long departmentId = requireDepartment(request.getDepartmentPublicId());

        Staff staff = mapper.toNewEntity(request, departmentId);
        staff.setPublicId(newPublicId());
        staff.setInstitutionId(institutions.resolveForCaller());
        return CampusAudit.stampNew(staff, caller);
    }

    /** Applies an edit to a record already loaded, after checking what the edit would break. */
    private void applyUpdate(Staff staff, StaffRequest request, CallerContext caller) {
        rejectDuplicateCode(request.getEmployeeCode(), caller.getInstituteId(), staff.getId());
        rejectLeavingStatus(request.getStatus());
        rejectContradictoryDates(request.getJoiningDate(), request.getConfirmationDate());

        Long departmentId = requireDepartment(request.getDepartmentPublicId());

        mapper.applyUpdate(staff, request, departmentId);
        clearLeavingWhenBack(staff);
        CampusAudit.stampChange(staff, caller);
    }

    /**
     * Mirrors the person into campus-core and keeps the id that comes back.
     *
     * <p>Core being unreachable does not undo the appointment. The employment is this
     * service's record and the administrator has just entered it; what is missing is the link,
     * which {@link #linkIdentity} makes afterwards and which the response reports as missing in
     * the meantime. Any other failure is a fault worth failing the request over.
     */
    private void linkToCore(Staff staff, StaffRequest request) {
        try {
            Long userId = identities.mirrorStaff(identityOf(staff, request));
            staff.setUserId(userId);
            repository.save(staff);

        } catch (CoreUnavailableException unreachable) {
            logger.warn("Staff {} was saved but campus-core could not record the person: {}",
                    staff.getPublicId(), unreachable.getMessage());
        }
    }

    /** What core is told, from the request the caller sent. */
    private CoreIdentityService.StaffIdentity identityOf(Staff staff, StaffRequest request) {
        InstitutionResponse institution = institutions.requireCurrent();

        return new CoreIdentityService.StaffIdentity(
                staff.getPublicId(),
                request.getFirstName(),
                request.getMiddleName(),
                request.getLastName(),
                request.getDateOfBirth(),
                request.getGender(),
                request.getPersonalEmail(),
                request.getPersonalPhone(),
                staff.getStaffCategory(),
                staff.getEmployeeCode(),
                staff.getDesignation(),
                departmentNameOf(staff),
                staff.getHighestQualification(),
                staff.getSpecialization(),
                staff.getJoiningDate(),
                institution.getCode(),
                institution.getName(),
                request.getPhotoUrl());
    }

    /**
     * What core is told, when there is no request to take it from.
     *
     * <p>Used by a retry: the person's own details come back from core itself where it already
     * knows them, and where it does not, the appointment is linked on the employment alone and
     * the name is whatever core was last told.
     */
    private CoreIdentityService.StaffIdentity identityOf(Staff staff, CorePerson person) {
        InstitutionResponse institution = institutions.requireCurrent();

        return new CoreIdentityService.StaffIdentity(
                staff.getPublicId(),
                person == null ? staff.getEmployeeCode() : person.firstName(),
                null,
                person == null ? staff.getDesignation() : person.lastName(),
                person == null ? null : person.dateOfBirth(),
                person == null ? null : person.gender(),
                person == null ? null : person.email(),
                person == null ? null : person.phone(),
                staff.getStaffCategory(),
                staff.getEmployeeCode(),
                staff.getDesignation(),
                departmentNameOf(staff),
                staff.getHighestQualification(),
                staff.getSpecialization(),
                staff.getJoiningDate(),
                institution.getCode(),
                institution.getName(),
                null);
    }

    /**
     * The first employee code this institute does not already use.
     *
     * <p>Counts up from one. The duplicate check is the same one {@code create} uses, so a code
     * this proposes is a code that would be accepted - though nothing is reserved, and one
     * taken in the meantime is caught on save.
     */
    private CodeSuggestionResponse firstFreeCode(String institutionCode, StaffCategory category,
                                                 Long instituteId) {
        for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
            String candidate = codes.candidate(institutionCode, category, attempt);
            if (!repository.existsByEmployeeCodeAndCustomerId(candidate, instituteId)) {
                CodeSuggestionResponse suggestion = new CodeSuggestionResponse();
                suggestion.setCode(candidate);
                suggestion.setAttemptsTried(attempt - 1);
                return suggestion;
            }
        }
        throw new DuplicateResourceException(NO_FREE_CODE);
    }

    /**
     * Writes an education history sent with the appointment.
     *
     * <p>Null means the caller was editing something else and said nothing about
     * qualifications, which must not clear them; an empty list means they removed the last
     * one, which must.
     */
    private void storeQualifications(Staff staff, List<QualificationRequest> requests,
                                     CallerContext caller) {
        if (requests == null) {
            return;
        }

        List<StaffQualification> before = qualifications
                .findByCustomerIdAndStaffIdOrderByCompletionYearDescIdDesc(
                        caller.getInstituteId(), staff.getId());

        qualifications.deleteByCustomerIdAndStaffId(caller.getInstituteId(), staff.getId());
        qualifications.flush();

        List<StaffQualification> rows = newQualifications(requests, staff, caller);
        keepVerification(rows, before);
        qualifications.saveAll(rows);
    }

    /**
     * Carries a verification across an edit of the same qualification.
     *
     * <p>Somebody checked a certificate and recorded that they had. Correcting a spelling in
     * the degree's name is not grounds for throwing that away, and a form that silently did
     * would make the verified flag worth nothing.
     *
     * <p>Matched on level, degree and year together: change any of those and it is a different
     * qualification, which nobody has seen the certificate for.
     */
    private void keepVerification(List<StaffQualification> rows, List<StaffQualification> before) {
        for (StaffQualification row : rows) {
            before.stream()
                    .filter(previous -> sameQualification(previous, row))
                    .findFirst()
                    .ifPresent(previous -> {
                        row.setVerified(previous.getVerified());
                        row.setVerifiedBy(previous.getVerifiedBy());
                        row.setVerifiedAt(previous.getVerifiedAt());
                    });
        }
    }

    private boolean sameQualification(StaffQualification previous, StaffQualification row) {
        return Objects.equals(previous.getQualificationLevel(), row.getQualificationLevel())
                && Objects.equals(previous.getDegree(), row.getDegree())
                && Objects.equals(previous.getCompletionYear(), row.getCompletionYear());
    }

    /**
     * The rows to write for an education history.
     *
     * <p>Whether a certificate has been seen is deliberately not taken from the request: that
     * is the institution's judgement of evidence somebody checked, and a form that could
     * assert it would make the flag worthless.
     */
    private List<StaffQualification> newQualifications(List<QualificationRequest> requests,
                                                        Staff staff, CallerContext caller) {
        List<StaffQualification> rows = new ArrayList<>();
        if (requests == null) {
            return rows;
        }

        for (QualificationRequest request : requests) {
            StaffQualification row = new StaffQualification();
            row.setStaffId(staff.getId());
            row.setQualificationLevel(request.getLevel());
            row.setDegree(request.getDegree());
            row.setDiscipline(request.getDiscipline());
            row.setInstitutionName(request.getInstitutionName());
            row.setUniversityName(request.getUniversityName());
            row.setCompletionYear(request.getCompletionYear());
            row.setPercentage(request.getPercentage());
            row.setVerified(false);
            rows.add(CampusAudit.stampNew(row, caller));
        }
        return rows;
    }

    /** Qualification rows as the API returns them. */
    private List<StaffQualificationResponse> toQualificationResponses(
            List<StaffQualification> rows) {
        List<StaffQualificationResponse> responses = new ArrayList<>(rows.size());

        for (StaffQualification row : rows) {
            StaffQualificationResponse response = new StaffQualificationResponse();
            response.setLevel(row.getQualificationLevel());
            response.setDegree(row.getDegree());
            response.setDiscipline(row.getDiscipline());
            response.setInstitutionName(row.getInstitutionName());
            response.setUniversityName(row.getUniversityName());
            response.setCompletionYear(row.getCompletionYear());
            response.setPercentage(row.getPercentage());
            response.setVerified(Boolean.TRUE.equals(row.getVerified()));
            responses.add(response);
        }
        return responses;
    }

    /** What campus-core said, in this API's shape. */
    private AccountInvitationResponse toInvitationResponse(Staff staff,
                                                           CoreIdentityService.Invitation invitation) {
        AccountInvitationResponse response = new AccountInvitationResponse();
        response.setStaffPublicId(staff.getPublicId());
        response.setHasAccount(invitation.hasAccount());
        response.setInvitationSent(invitation.sent());
        response.setMessage(invitation.message());
        return response;
    }

    /** One member of staff with the person read from core, for a profile rather than a list. */
    private StaffResponse fullResponse(Staff staff) {
        CorePerson person = staff.getUserId() == null ? null : userNames.personFor(staff.getUserId());
        CallerContext caller = coreUsers.resolveCaller();

        StaffResponse response =
                mapper.toResponse(staff, departmentOf(staff), person, namesBehind(List.of(staff)));
        response.setAddresses(
                addresses.addressesFor(AddressOwnerType.STAFF, staff.getId(), caller));
        return response;
    }

    /**
     * One member of staff, with the person taken from the request that just wrote them.
     *
     * <p>Avoids reading back from core what the caller has only just sent it, which would be a
     * second network call for an answer already in hand.
     *
     * <p>Whether they can sign in is left unanswered rather than guessed: core decides that
     * when it mirrors the person, and the profile asks core when it is opened.
     */
    private StaffResponse responseFor(Staff staff, StaffRequest request) {
        CorePerson person = new CorePerson(
                staff.getUserId(),
                request.getFirstName(),
                request.getLastName(),
                fullNameOf(request),
                request.getPersonalEmail(),
                request.getPersonalPhone(),
                request.getDateOfBirth(),
                request.getGender(),
                false,
                request.getPhotoUrl());

        StaffResponse response =
                mapper.toResponse(staff, departmentOf(staff), person, namesBehind(List.of(staff)));
        response.setCanSignIn(null);
        return response;
    }

    private String fullNameOf(StaffRequest request) {
        return (nullToBlank(request.getFirstName()) + " " + nullToBlank(request.getLastName())).trim();
    }

    /** The figures a reader compares, and the offerings behind them. */
    private StaffTeachingResponse toTeaching(Staff staff, List<StaffAssignmentResponse> assignments,
                                             double assignedHours) {
        Integer contracted = staff.getTeachingLoadHoursPerWeek();
        Double utilisation = bands.utilisation(assignedHours, contracted);

        StaffTeachingResponse teaching = new StaffTeachingResponse();
        teaching.setStaffPublicId(staff.getPublicId());
        teaching.setContractedHoursPerWeek(contracted);
        teaching.setAssignedHoursPerWeek(bands.round(assignedHours));
        teaching.setUtilisationPercentage(assignments.isEmpty() ? null : utilisation);
        teaching.setBand(bands.bandFor(assignments.size(), contracted, utilisation));
        teaching.setAssignments(assignments);
        return teaching;
    }

    /** One member of staff of this institute, or a not-found that says nothing more. */
    private Staff requireStaff(String publicId, CallerContext caller) {
        return repository
                .findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    /**
     * The department a request named, as a database id.
     *
     * <p>Resolved through {@code DepartmentService}, which scopes it to the caller's institute,
     * so naming another institute's department is a refusal rather than a cross-tenant write.
     */
    private Long requireDepartment(String departmentPublicId) {
        if (departmentPublicId == null || departmentPublicId.isBlank()) {
            return null;
        }
        Long departmentId = departments.requireIdByPublicId(departmentPublicId);
        if (departmentId == null) {
            throw new InvalidReferenceException("departmentPublicId",
                    String.format(NO_SUCH_DEPARTMENT, departmentPublicId));
        }
        return departmentId;
    }

    private void rejectDuplicateCode(String employeeCode, Long instituteId, Long selfId) {
        boolean taken = selfId == null
                ? repository.existsByEmployeeCodeAndCustomerId(employeeCode, instituteId)
                : repository.existsByEmployeeCodeAndCustomerIdAndIdNot(employeeCode, instituteId, selfId);

        if (taken) {
            throw new DuplicateResourceException(String.format(CODE_IN_USE, employeeCode));
        }
    }

    /**
     * Refuses an edit that would end an employment.
     *
     * <p>Leaving needs a date with it, and an edit form has no field for one. Sending RESIGNED
     * here would record somebody as gone with no record of when, so the caller is pointed at
     * the operation that asks for both.
     */
    private void rejectLeavingStatus(StaffStatus status) {
        if (status != null && LEAVING.contains(status)) {
            throw new InvalidReferenceException("status", LEAVING_NEEDS_A_DATE);
        }
    }

    /**
     * Clears the relieving date when somebody is working here again.
     *
     * <p>An edit can only set a status that means they are still employed, so a record that
     * comes out of one holding a leaving date is a record that says both at once. Re-engaging
     * somebody is the ordinary way this happens.
     */
    private void clearLeavingWhenBack(Staff staff) {
        if (staff.getRelievingDate() != null && !LEAVING.contains(staff.getStatus())) {
            logger.info("Staff {} is employed again; clearing the relieving date", staff.getPublicId());
            staff.setRelievingDate(null);
        }
    }

    private void requireLeavingStatus(StaffStatus status) {
        if (!LEAVING.contains(status)) {
            throw new InvalidReferenceException("status", NOT_A_LEAVING_STATUS);
        }
    }

    private void rejectContradictoryDates(LocalDate joiningDate, LocalDate confirmationDate) {
        if (joiningDate != null && confirmationDate != null && confirmationDate.isBefore(joiningDate)) {
            throw new InvalidReferenceException("confirmationDate", CONFIRMED_BEFORE_JOINING);
        }
    }

    private void rejectRelievingBeforeJoining(LocalDate joiningDate, LocalDate relievingDate) {
        if (joiningDate != null && relievingDate != null && relievingDate.isBefore(joiningDate)) {
            throw new InvalidReferenceException("relievingDate", RELIEVED_BEFORE_JOINING);
        }
    }

    /**
     * The departments named on a page of staff.
     *
     * <p>One lookup for the page. Resolving per row would turn a list of twenty-five into
     * twenty-six queries, for a column.
     */
    private Map<Long, DepartmentRef> departmentsOf(List<Staff> staff) {
        Set<Long> ids = staff.stream()
                .map(Staff::getDepartmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return departments.refsByIdForCaller(ids);
    }

    /** The department of one row, or null when they belong to none. */
    private DepartmentRef departmentOf(Staff staff) {
        return departmentsOf(List.of(staff)).get(staff.getDepartmentId());
    }

    private String departmentNameOf(Staff staff) {
        DepartmentRef department = departmentOf(staff);
        return department == null ? null : department.name();
    }

    /**
     * Names for every campus-core user a page of rows mentions.
     *
     * <p>Three ids per row at most - the person, whoever created the record and whoever last
     * changed it - resolved together in one pass, because a page is usually the work of one or
     * two administrators and asking per row would mean seventy-five lookups for twenty-five
     * rows.
     */
    private Map<Long, String> namesBehind(Collection<Staff> staff) {
        Set<Long> userIds = staff.stream()
                .flatMap(row -> Stream.of(row.getUserId(), row.getCreator(), row.getLastModifier()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return userIds.isEmpty() ? Map.of() : userNames.namesByIdFor(userIds);
    }

    /**
     * A new public identifier.
     *
     * <p>A UUID without its dashes: twenty-six characters of the column, no sequence to guess,
     * and nothing in it that says how many people this institute employs.
     */
    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value.trim();
    }
}
