package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.ProgramRequest;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.model.AcademicPattern;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramSearchRequest;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.ProgramMapper;
import com.smartcampus.campusIntellect.campus.model.Program;
import com.smartcampus.campusIntellect.campus.model.ProgramStatus;
import com.smartcampus.campusIntellect.campus.repository.ProgramDao;
import com.smartcampus.campusIntellect.campus.repository.ProgramRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.specification.ProgramSpecification;
import com.smartcampus.campusIntellect.campus.util.PageRequests;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of {@link ProgramService}.
 *
 * <p>Follows the shape described on {@code DepartmentServiceImpl}: a line saying what was asked
 * for, the work in small private methods, and two catches - one that lets this service's own
 * decisions through, one that logs and wraps what nobody planned.
 */
@Service("campusProgramService")
public class ProgramServiceImpl extends AbstractService<Long, Program> implements ProgramService {

    private static final Logger logger = LogManager.getLogger(ProgramServiceImpl.class);

    private static final String NOT_FOUND = "No programme with id %s at this institute.";
    private static final String DEFAULT_SORT = "name";

    private static final String SEARCH_FAILED = "The programmes could not be read.";
    private static final String COUNT_FAILED = "The programmes could not be counted.";
    private static final String READ_FAILED = "The programme could not be read.";
    private static final String SAVE_FAILED = "The programme could not be saved.";
    private static final String CODE_IN_USE =
            "This institute already has a programme with code %s.";

    private final ProgramRepository repository;
    private final ProgramDao dao;
    private final ProgramMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final DepartmentService departments;
    private final InstitutionService institutions;

    public ProgramServiceImpl(ProgramRepository repository,
                              ProgramDao dao,
                              ProgramMapper mapper,
                              CoreUserIntegrationService coreUsers,
                              DepartmentService departments,
                              InstitutionService institutions) {
        this.repository = repository;
        this.dao = dao;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.departments = departments;
        this.institutions = institutions;
    }

    @Override
    protected IGenericDao<Long, Program> getDao() {
        return dao;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProgramResponse> search(ProgramSearchRequest request) {
        logger.info("Inside ProgramServiceImpl method search");
        try {
            ProgramSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            Page<Program> page = repository.findAll(
                    specificationFor(filters, caller),
                    PageRequests.of(filters, ProgramSpecification.SORTABLE, DEFAULT_SORT));

            logger.debug("Read {} of {} programmes at institute {}",
                    page.getNumberOfElements(), page.getTotalElements(), caller.getInstituteId());

            return toPagedResponse(page);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search programmes", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(ProgramSearchRequest request) {
        logger.info("Inside ProgramServiceImpl method count");
        try {
            ProgramSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            return repository.count(specificationFor(filters, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count programmes", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramResponse findByPublicId(String publicId) {
        logger.info("Inside ProgramServiceImpl method findByPublicId for programme {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Program program = requireProgram(publicId, caller);

            return mapper.toResponse(program, departmentOf(program));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read programme {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> idsForDepartment(Long departmentId) {
        logger.debug("Inside ProgramServiceImpl method idsForDepartment for department {}", departmentId);
        if (departmentId == null) {
            return List.of();
        }
        try {
            CallerContext caller = coreUsers.resolveCaller();

            return repository
                    .findByDepartmentIdAndCustomerIdAndDeletedAtIsNull(departmentId, caller.getInstituteId())
                    .stream()
                    .map(Program::getId)
                    .toList();

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the programmes of department {}", departmentId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public ProgramResponse create(ProgramRequest request) {
        logger.info("Inside ProgramServiceImpl method create for programme {}", request.getCode());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(request.getDepartmentPublicId());

            if (repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(
                    request.getCode(), caller.getInstituteId())) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, request.getCode()));
            }

            Program program = new Program();
            program.setPublicId(newPublicId());
            program.setInstitutionId(institutions.resolveForCaller());
            applyEditable(program, request, departmentId);

            Program saved = repository.save(CampusAudit.stampNew(program, caller));
            logger.info("Created programme {} ({}) in department {}",
                    saved.getPublicId(), saved.getCode(), request.getDepartmentPublicId());

            return mapper.toResponse(saved, departmentOf(saved));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to create programme {}", request.getCode(), unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public ProgramResponse update(String publicId, ProgramRequest request) {
        logger.info("Inside ProgramServiceImpl method update for programme {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Program program = requireProgram(publicId, caller);
            Long departmentId = departments.requireIdByPublicId(request.getDepartmentPublicId());

            if (!program.getCode().equals(request.getCode())
                    && repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(
                            request.getCode(), caller.getInstituteId())) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, request.getCode()));
            }

            applyEditable(program, request, departmentId);
            Program saved = repository.save(CampusAudit.stampChange(program, caller));

            return mapper.toResponse(saved, departmentOf(saved));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update programme {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public void retire(String publicId) {
        logger.info("Inside ProgramServiceImpl method retire for programme {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Program program = requireProgram(publicId, caller);

            /* Soft, like a department. The students who took it and the results against it
               still point here, and a row that disappeared would take their meaning with it. */
            program.setDeletedAt(LocalDateTime.now());
            program.setStatus(ProgramStatus.INACTIVE);
            repository.save(CampusAudit.stampChange(program, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to retire programme {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    /**
     * The fields a caller may set.
     *
     * <p>The terms in a year are worked out from the pattern when nobody said: two for a
     * semester, three for a trimester, one for an annual year. Those are the answers in
     * practice, and asking an institution to state both invites them to disagree.
     */
    private void applyEditable(Program program, ProgramRequest request, Long departmentId) {
        program.setDepartmentId(departmentId);
        program.setCode(request.getCode().trim());
        program.setName(request.getName().trim());
        program.setLevel(request.getLevel());
        program.setAcademicPattern(request.getAcademicPattern() == null
                ? AcademicPattern.SEMESTER : request.getAcademicPattern());
        program.setDurationYears(request.getDurationYears());
        program.setTermsPerYear(request.getTermsPerYear() == null
                ? termsFor(program.getAcademicPattern()) : request.getTermsPerYear());
        program.setTotalCredits(request.getTotalCredits());
        program.setIntakeCapacity(request.getIntakeCapacity());

        if (request.getStatus() != null) {
            program.setStatus(request.getStatus());
        }
    }

    private int termsFor(AcademicPattern pattern) {
        return switch (pattern) {
            case ANNUAL -> 1;
            case TRIMESTER -> 3;
            default -> 2;
        };
    }

    private String newPublicId() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        logger.debug("Inside ProgramServiceImpl method requireIdByPublicId for programme {}", publicId);
        try {
            return requireProgram(publicId, coreUsers.resolveCaller()).getId();

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to resolve programme {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, ProgramRef> refsByIdForCaller(Collection<Long> ids) {
        logger.debug("Inside ProgramServiceImpl method refsByIdForCaller for {} id(s)",
                ids == null ? 0 : ids.size());

        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Specification<Program> specification = ProgramSpecification.belongsTo(caller.getInstituteId())
                    .and(ProgramSpecification.notDeleted())
                    .and((root, query, builder) -> root.get("id").in(ids));

            return toRefsById(repository.findAll(specification));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read programmes by id", unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countForDepartment(Long departmentId, ProgramStatus status) {
        logger.debug("Inside ProgramServiceImpl method countForDepartment for department {}", departmentId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            Specification<Program> specification = ProgramSpecification.belongsTo(caller.getInstituteId())
                    .and(ProgramSpecification.notDeleted())
                    .and(ProgramSpecification.inDepartment(departmentId));

            if (status != null) {
                specification = specification.and(ProgramSpecification.hasStatus(status));
            }
            return repository.count(specification);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count the programmes of department {}", departmentId, unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    private ProgramSearchRequest orDefaults(ProgramSearchRequest request) {
        return request != null ? request : new ProgramSearchRequest();
    }

    /** The query for a search or a count: the same one, so the two cannot disagree. */
    private Specification<Program> specificationFor(ProgramSearchRequest filters, CallerContext caller) {
        Long departmentId = departments.requireIdByPublicId(filters.getDepartmentPublicId());
        return ProgramSpecification.from(filters, caller.getInstituteId(), departmentId);
    }

    private PagedResponse<ProgramResponse> toPagedResponse(Page<Program> page) {
        return new PagedResponse<>(
                mapper.toResponses(page.getContent(), departmentsOf(page.getContent())),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }

    private Program requireProgram(String publicId, CallerContext caller) {
        return repository
                .findByPublicIdAndCustomerIdAndDeletedAtIsNull(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    /** The department of one programme, for a single read. */
    private DepartmentRef departmentOf(Program program) {
        return departments.refsByIdForCaller(Set.of(program.getDepartmentId()))
                .get(program.getDepartmentId());
    }

    /** The departments named on a page of programmes, in one lookup for the page. */
    private Map<Long, DepartmentRef> departmentsOf(List<Program> programs) {
        Set<Long> ids = programs.stream().map(Program::getDepartmentId).collect(Collectors.toSet());
        return departments.refsByIdForCaller(ids);
    }

    private Map<Long, ProgramRef> toRefsById(List<Program> programs) {
        /* One lookup for the whole set: a page of programmes usually comes from two or three
           departments, and a query per row to print a department name is a query too many. */
        Map<Long, DepartmentRef> departmentRefs = departmentsOf(programs);

        Map<Long, ProgramRef> refs = new HashMap<>();
        for (Program program : programs) {
            DepartmentRef department = departmentRefs.get(program.getDepartmentId());
            refs.put(program.getId(), new ProgramRef(
                    program.getPublicId(), program.getName(),
                    department == null ? null : department.publicId(),
                    department == null ? null : department.name()));
        }
        return refs;
    }
}
