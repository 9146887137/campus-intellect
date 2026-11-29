package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CourseResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.CourseMapper;
import com.smartcampus.campusIntellect.campus.model.Course;
import com.smartcampus.campusIntellect.campus.model.CourseStatus;
import com.smartcampus.campusIntellect.campus.repository.CourseDao;
import com.smartcampus.campusIntellect.campus.repository.CourseRepository;
import com.smartcampus.campusIntellect.campus.service.CourseService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.specification.CourseSpecification;
import com.smartcampus.campusIntellect.campus.util.PageRequests;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of {@link CourseService}.
 *
 * <p>Same shape as the other services here: what was asked for, the work in small methods, and
 * the two catches.
 */
@Service("campusCourseService")
public class CourseServiceImpl extends AbstractService<Long, Course> implements CourseService {

    private static final Logger logger = LogManager.getLogger(CourseServiceImpl.class);

    private static final String NOT_FOUND = "No course with id %s at this institute.";
    private static final String DEFAULT_SORT = "code";

    private static final String SEARCH_FAILED = "The courses could not be read.";
    private static final String COUNT_FAILED = "The courses could not be counted.";
    private static final String READ_FAILED = "The course could not be read.";

    private final CourseRepository repository;
    private final CourseDao dao;
    private final CourseMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final DepartmentService departments;

    public CourseServiceImpl(CourseRepository repository,
                             CourseDao dao,
                             CourseMapper mapper,
                             CoreUserIntegrationService coreUsers,
                             DepartmentService departments) {
        this.repository = repository;
        this.dao = dao;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.departments = departments;
    }

    @Override
    protected IGenericDao<Long, Course> getDao() {
        return dao;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CourseResponse> search(CourseSearchRequest request) {
        logger.info("Inside CourseServiceImpl method search");
        try {
            CourseSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            Page<Course> page = repository.findAll(
                    specificationFor(filters, caller),
                    PageRequests.of(filters, CourseSpecification.SORTABLE, DEFAULT_SORT));

            logger.debug("Read {} of {} courses at institute {}",
                    page.getNumberOfElements(), page.getTotalElements(), caller.getInstituteId());

            return toPagedResponse(page);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search courses", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(CourseSearchRequest request) {
        logger.info("Inside CourseServiceImpl method count");
        try {
            CourseSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            return repository.count(specificationFor(filters, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count courses", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse findByPublicId(String publicId) {
        logger.info("Inside CourseServiceImpl method findByPublicId for course {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Course course = requireCourse(publicId, caller);

            return mapper.toResponse(course, departmentOf(course));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read course {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countForDepartment(Long departmentId, CourseStatus status) {
        logger.debug("Inside CourseServiceImpl method countForDepartment for department {}", departmentId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            Specification<Course> specification = CourseSpecification.belongsTo(caller.getInstituteId())
                    .and(CourseSpecification.notDeleted())
                    .and(CourseSpecification.inDepartment(departmentId));

            if (status != null) {
                specification = specification.and(CourseSpecification.hasStatus(status));
            }
            return repository.count(specification);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count the courses of department {}", departmentId, unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    private CourseSearchRequest orDefaults(CourseSearchRequest request) {
        return request != null ? request : new CourseSearchRequest();
    }

    private Specification<Course> specificationFor(CourseSearchRequest filters, CallerContext caller) {
        Long departmentId = departments.requireIdByPublicId(filters.getDepartmentPublicId());
        return CourseSpecification.from(filters, caller.getInstituteId(), departmentId);
    }

    private PagedResponse<CourseResponse> toPagedResponse(Page<Course> page) {
        return new PagedResponse<>(
                mapper.toResponses(page.getContent(), departmentsOf(page.getContent())),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }

    private Course requireCourse(String publicId, CallerContext caller) {
        return repository
                .findByPublicIdAndCustomerIdAndDeletedAtIsNull(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    private DepartmentRef departmentOf(Course course) {
        return departments.refsByIdForCaller(Set.of(course.getDepartmentId()))
                .get(course.getDepartmentId());
    }

    /** The departments named on a page of courses, in one lookup for the page. */
    private Map<Long, DepartmentRef> departmentsOf(List<Course> courses) {
        Set<Long> ids = courses.stream().map(Course::getDepartmentId).collect(Collectors.toSet());
        return departments.refsByIdForCaller(ids);
    }
}
