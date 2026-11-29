package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.DepartmentMapper;
import com.smartcampus.campusIntellect.campus.model.Department;
import com.smartcampus.campusIntellect.campus.repository.DepartmentDao;
import com.smartcampus.campusIntellect.campus.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.DepartmentCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.search.CampusSearch;
import com.smartcampus.campusIntellect.campus.specification.DepartmentSpecification;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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
 * Implementation of {@link DepartmentService}.
 *
 * <p>Inherits the plain entity CRUD from campus-core's {@link AbstractService} and adds the
 * institute-scoped operations the API exposes.
 *
 * <p>Every public method has the same three parts: a line saying what was asked for, the work,
 * and two catches. The first lets this service's own decisions through untouched - a "not found"
 * is an answer and already carries its status, and re-wrapping it would turn a 404 into a 500.
 * The second is for what nobody planned: it logs the cause, which is the only record of it, and
 * hands the caller a failure that says nothing about the schema.
 *
 * <p>The work itself is kept in small private methods, so the shape above stays legible rather
 * than being buried in forty lines of query building.
 */
@Service("campusDepartmentService")
public class DepartmentServiceImpl extends AbstractService<Long, Department>
        implements DepartmentService {

    private static final Logger logger = LogManager.getLogger(DepartmentServiceImpl.class);

    private static final String NOT_FOUND = "No department with id %s at this institute.";
    private static final String CODE_IN_USE = "This institute already has a department with code %s.";
    private static final String NO_SUCH_PARENT = "This institute has no department with id %s.";
    private static final String PARENT_IS_SELF = "A department cannot be its own parent.";
    private static final String DEFAULT_SORT = "name";

    /** How many codes to try before giving up and saying so. */
    private static final int MAX_CODE_ATTEMPTS = 99;
    private static final String NO_FREE_CODE =
            "Every code this institute would generate for that name is already taken.";

    private static final String SEARCH_FAILED = "The departments could not be read.";
    private static final String COUNT_FAILED = "The departments could not be counted.";
    private static final String READ_FAILED = "The department could not be read.";
    private static final String CREATE_FAILED = "The department could not be created.";
    private static final String UPDATE_FAILED = "The department could not be updated.";
    private static final String RETIRE_FAILED = "The department could not be retired.";
    private static final String HEAD_FAILED = "The head of department could not be recorded.";

    private final DepartmentRepository repository;
    private final DepartmentDao dao;
    private final DepartmentMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;
    private final InstitutionService institutions;
    private final DepartmentCodeGenerator codes;

    public DepartmentServiceImpl(DepartmentRepository repository,
                                 DepartmentDao dao,
                                 DepartmentMapper mapper,
                                 CoreUserIntegrationService coreUsers,
                                 CoreUserDirectoryService userNames,
                                 InstitutionService institutions,
                                 DepartmentCodeGenerator codes) {
        this.repository = repository;
        this.dao = dao;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
        this.institutions = institutions;
        this.codes = codes;
    }

    @Override
    protected IGenericDao<Long, Department> getDao() {
        return dao;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<DepartmentResponse> search(FiqlSearchRequest request) {
        logger.info("Inside DepartmentServiceImpl method search with filter {}",
                request == null ? null : request.getFilter());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            CampusSearch<Department> search = searchFor(caller);

            Page<Department> page = repository.findAll(
                    search.specificationFor(request),
                    search.pageableFor(request, DEFAULT_SORT));

            logger.debug("Read {} of {} departments at institute {}",
                    page.getNumberOfElements(), page.getTotalElements(), caller.getInstituteId());

            return search.toPagedResponse(page, request,
                    rows -> mapper.toResponses(rows, parentsOf(rows, caller), namesBehind(rows)));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search departments by filter", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(FiqlSearchRequest request) {
        logger.info("Inside DepartmentServiceImpl method count with filter {}",
                request == null ? null : request.getFilter());
        try {
            CallerContext caller = coreUsers.resolveCaller();

            return repository.count(searchFor(caller).specificationFor(request));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count departments by filter", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentResponse findByPublicId(String publicId) {
        logger.info("Inside DepartmentServiceImpl method findByPublicId for department {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Department department = requireDepartment(publicId, caller);

            return mapper.toResponse(department, parentOf(department, caller),
                    namesBehind(List.of(department)));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read department {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CodeSuggestionResponse suggestCode(String name) {
        logger.info("Inside DepartmentServiceImpl method suggestCode for {}", name);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            String institutionCode = institutions.requireCurrent().getCode();

            return firstFreeCode(institutionCode, name, caller.getInstituteId());

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to suggest a code for {}", name, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        logger.info("Inside DepartmentServiceImpl method create for code {}", request.getCode());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            rejectDuplicateCode(request.getCode(), caller.getInstituteId(), null);

            Department department = newDepartment(request, caller);
            Department saved = repository.save(department);

            logger.info("Created department {} ({}) at institute {}",
                    saved.getPublicId(), saved.getCode(), caller.getInstituteId());

            return mapper.toResponse(saved, parentOf(saved, caller), namesBehind(List.of(saved)));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to create department with code {}", request.getCode(), unexpected);
            throw new CampusDataAccessException(CREATE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public DepartmentResponse update(String publicId, DepartmentRequest request) {
        logger.info("Inside DepartmentServiceImpl method update for department {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Department department = requireDepartment(publicId, caller);

            applyUpdate(department, request, caller);
            Department saved = repository.save(department);

            logger.info("Updated department {} at institute {}", publicId, caller.getInstituteId());

            return mapper.toResponse(saved, parentOf(saved, caller), namesBehind(List.of(saved)));

        } catch (CampusException | ObjectOptimisticLockingFailureException expected) {
            // The stale-update failure is an answer too: the caller is told to re-read and
            // reapply, which is not something to log as a fault of this service.
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update department {}", publicId, unexpected);
            throw new CampusDataAccessException(UPDATE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public void deleteByPublicId(String publicId) {
        logger.info("Inside DepartmentServiceImpl method deleteByPublicId for department {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Department department = requireDepartment(publicId, caller);

            department.setDeletedAt(LocalDateTime.now());
            CampusAudit.stampChange(department, caller);
            repository.save(department);

            logger.info("Retired department {} at institute {}", publicId, caller.getInstituteId());

        } catch (CampusException | ObjectOptimisticLockingFailureException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to retire department {}", publicId, unexpected);
            throw new CampusDataAccessException(RETIRE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        logger.debug("Inside DepartmentServiceImpl method requireIdByPublicId for department {}", publicId);
        if (publicId == null || publicId.isBlank()) {
            return null;
        }
        try {
            return requireDepartment(publicId, coreUsers.resolveCaller()).getId();

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to resolve department {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public void recordHead(String departmentPublicId, Long staffId) {
        logger.info("Inside DepartmentServiceImpl method recordHead for department {}",
                departmentPublicId);
        try {
            Department department = requireDepartment(departmentPublicId, coreUsers.resolveCaller());
            department.setHodStaffId(staffId);
            CampusAudit.stampChange(department, coreUsers.resolveCaller());
            repository.save(department);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to record the head of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(HEAD_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, DepartmentRef> refsByIdForCaller(Collection<Long> ids) {
        logger.debug("Inside DepartmentServiceImpl method refsByIdForCaller for {} id(s)",
                ids == null ? 0 : ids.size());

        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        try {
            CallerContext caller = coreUsers.resolveCaller();
            List<Department> departments =
                    repository.findByIdInAndCustomerIdAndDeletedAtIsNull(ids, caller.getInstituteId());

            return toRefsById(departments);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read departments by id", unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    /**
     * The generic search over departments.
     *
     * <p>What is always true is built here and passed in, so the institute and the soft-delete
     * marker are part of every query this service runs and part of no filter a caller writes.
     */
    private CampusSearch<Department> searchFor(CallerContext caller) {
        return CampusSearch.of(
                DepartmentSpecification.SEARCHABLE,
                DepartmentSpecification.belongsTo(caller.getInstituteId())
                        .and(DepartmentSpecification.notDeleted()));
    }

    /** A new row, with everything the caller is not allowed to choose settled here. */
    private Department newDepartment(DepartmentRequest request, CallerContext caller) {
        Long parentId = requireParent(request.getParentDepartmentPublicId(), caller, null);
        Department department = mapper.toNewEntity(request, parentId);
        department.setPublicId(newPublicId());
        department.setInstitutionId(institutions.resolveForCaller());
        return CampusAudit.stampNew(department, caller);
    }

    /** Applies an edit to a row already loaded, after checking what the edit would break. */
    private void applyUpdate(Department department, DepartmentRequest request, CallerContext caller) {
        rejectDuplicateCode(request.getCode(), caller.getInstituteId(), department.getId());
        Long parentId = requireParent(request.getParentDepartmentPublicId(), caller, department.getId());

        mapper.applyUpdate(department, request, parentId);
        CampusAudit.stampChange(department, caller);
    }

    /**
     * The first candidate this institute does not already use.
     *
     * <p>Counts up from one. The usual case is the first candidate being free, which is one
     * query; a department whose name shares its initials with another costs one more each time.
     * The duplicate check is the same one {@code create} uses, so a code this proposes is a code
     * that would be accepted.
     */
    private CodeSuggestionResponse firstFreeCode(String institutionCode, String name, Long instituteId) {
        for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
            String candidate = codes.candidate(institutionCode, name, attempt);

            if (!repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(candidate, instituteId)) {
                logger.debug("Suggesting code {} for {} after {} attempt(s)", candidate, name, attempt);

                CodeSuggestionResponse suggestion = new CodeSuggestionResponse();
                suggestion.setCode(candidate);
                suggestion.setAttemptsTried(attempt - 1);
                return suggestion;
            }
        }
        throw new DuplicateResourceException(NO_FREE_CODE);
    }

    /**
     * Loads a department of the caller's institute, or fails.
     *
     * @param publicId the identifier the API exposes
     * @param caller   who is asking
     * @return the department
     * @throws ResourceNotFoundException if this institute has no live department with that id
     */
    private Department requireDepartment(String publicId, CallerContext caller) {
        return repository
                .findByPublicIdAndCustomerIdAndDeletedAtIsNull(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    /**
     * The numeric id of a parent named by its public id, for a write.
     *
     * <p>Strict, unlike {@link #resolveParent}: a write naming a parent that does not exist is a
     * mistake worth reporting, not a row quietly saved at the top level.
     *
     * @param publicId the identifier from the request, null or blank for none
     * @param caller   who is asking
     * @param selfId   the row being updated, so it cannot be made its own parent; null on create
     * @return the database id, or null when the department sits at the top level
     * @throws InvalidReferenceException if the parent is unknown, or is the department itself
     */
    private Long requireParent(String publicId, CallerContext caller, Long selfId) {
        if (publicId == null || publicId.isBlank()) {
            return null;
        }

        Long parentId = repository
                .findByPublicIdAndCustomerIdAndDeletedAtIsNull(publicId, caller.getInstituteId())
                .map(Department::getId)
                .orElseThrow(() -> new InvalidReferenceException("parentDepartmentPublicId",
                        String.format(NO_SUCH_PARENT, publicId)));

        if (parentId.equals(selfId)) {
            throw new InvalidReferenceException("parentDepartmentPublicId", PARENT_IS_SELF);
        }
        return parentId;
    }

    /**
     * The parents of a page of departments, keyed by database id.
     *
     * <p>One query for the whole page. Resolving a parent per row would turn a list of
     * twenty-five into twenty-six queries, for a column.
     */
    private Map<Long, Department> parentsOf(List<Department> departments, CallerContext caller) {
        Set<Long> parentIds = departments.stream()
                .map(Department::getParentDepartmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (parentIds.isEmpty()) {
            return new HashMap<>();
        }

        return repository
                .findByIdInAndCustomerIdAndDeletedAtIsNull(parentIds, caller.getInstituteId())
                .stream()
                .collect(Collectors.toMap(Department::getId, parent -> parent));
    }

    /**
     * Names for the people behind a page of rows.
     *
     * <p>The rows carry campus-core user ids in CREATOR and LAST_MODIFIER. Both are collected for
     * the whole page and resolved in one pass, because a page is usually the work of one or two
     * people and asking per row would mean fifty lookups for twenty-five departments.
     *
     * <p>A name that cannot be resolved is simply absent, and the response carries the id alone.
     */
    private Map<Long, String> namesBehind(List<Department> departments) {
        Set<Long> userIds = departments.stream()
                .flatMap(department -> Stream.of(department.getCreator(), department.getLastModifier()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return userIds.isEmpty() ? Map.of() : userNames.namesByIdFor(userIds);
    }

    /** The parent of one department, or null when it has none. */
    private Department parentOf(Department department, CallerContext caller) {
        Long parentId = department.getParentDepartmentId();
        if (parentId == null) {
            return null;
        }
        return repository
                .findByIdAndCustomerIdAndDeletedAtIsNull(parentId, caller.getInstituteId())
                .orElse(null);
    }

    /** Public id and name of each department, keyed by database id, for another service's list. */
    private Map<Long, DepartmentRef> toRefsById(List<Department> departments) {
        Map<Long, DepartmentRef> refs = new HashMap<>();
        for (Department department : departments) {
            refs.put(department.getId(), new DepartmentRef(department.getPublicId(), department.getName()));
        }
        return refs;
    }

    /**
     * Stops two departments of one institute sharing a code.
     *
     * @param code        the code being claimed
     * @param instituteId the institute
     * @param selfId      the row being updated, or null when creating
     * @throws DuplicateResourceException if the code is taken
     */
    private void rejectDuplicateCode(String code, Long instituteId, Long selfId) {
        boolean taken = selfId == null
                ? repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(code, instituteId)
                : repository.existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull(code, instituteId, selfId);

        if (taken) {
            throw new DuplicateResourceException(String.format(CODE_IN_USE, code));
        }
    }

    /**
     * A new public identifier.
     *
     * <p>A random 26-character string rather than the database id, so nothing outside can tell
     * how many departments exist or guess the next one.
     */
    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
