package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse;
import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse.TeacherWorkload;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.TeachingWorkloadDao;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.TeachingWorkloadService;
import com.smartcampus.campusIntellect.campus.service.WorkloadBands;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Implementation of {@link TeachingWorkloadService}.
 *
 * <p>The DAO returns what each teacher is carrying; everything judged about it is decided here,
 * so the rule is in one place and the query stays a query.
 */
@Service("campusTeachingWorkloadService")
public class TeachingWorkloadServiceImpl implements TeachingWorkloadService {

    private static final Logger logger = LogManager.getLogger(TeachingWorkloadServiceImpl.class);

    private static final String READ_FAILED = "The department's teaching load could not be read.";

    private final DepartmentService departments;
    private final TeachingWorkloadDao workload;
    private final CoreUserIntegrationService coreUsers;
    private final WorkloadBands bands;

    public TeachingWorkloadServiceImpl(DepartmentService departments,
                                       TeachingWorkloadDao workload,
                                       CoreUserIntegrationService coreUsers,
                                       WorkloadBands bands) {
        this.departments = departments;
        this.workload = workload;
        this.coreUsers = coreUsers;
        this.bands = bands;
    }

    @Override
    @Transactional(readOnly = true)
    public TeachingWorkloadResponse forDepartment(String departmentPublicId) {
        logger.info("Inside TeachingWorkloadServiceImpl method forDepartment for department {}",
                departmentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long departmentId = departments.requireIdByPublicId(departmentPublicId);

            List<TeacherWorkload> teachers = workload.forDepartment(caller.getInstituteId(), departmentId);
            teachers.forEach(this::judge);

            logger.debug("Department {} has {} active teacher(s)", departmentPublicId, teachers.size());

            return toResponse(teachers);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the teaching load of department {}", departmentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * Where one teacher sits.
     *
     * <p>A teacher with nothing assigned is called out before anything else: that is a fact, not
     * a ratio, and it is true whether or not their contracted load has been recorded. Without a
     * contracted load nothing else can be judged, and saying so is better than inventing a
     * denominator.
     */
    private void judge(TeacherWorkload teacher) {
        Integer contracted = teacher.getContractedHoursPerWeek();
        Double utilisation = bands.utilisation(teacher.getAssignedHoursPerWeek(), contracted);

        teacher.setUtilisation(teacher.getOfferings() == 0 ? null : utilisation);
        teacher.setBand(bands.bandFor(teacher.getOfferings(), contracted, utilisation));
    }

    /** The totals across the department. */
    private TeachingWorkloadResponse toResponse(List<TeacherWorkload> teachers) {
        TeachingWorkloadResponse response = new TeachingWorkloadResponse();
        response.setTeachers(teachers);
        response.setTeacherCount(teachers.size());
        response.setAssignedHoursTotal(round(
                teachers.stream().mapToDouble(TeacherWorkload::getAssignedHoursPerWeek).sum()));
        response.setAverageUtilisation(averageUtilisation(teachers));
        response.setOverloadedCount(countBand(teachers, WorkloadBands.OVERLOADED));
        response.setUnderloadedCount(countBand(teachers, WorkloadBands.LIGHT));
        response.setUnassignedCount(countBand(teachers, WorkloadBands.UNASSIGNED));
        return response;
    }

    /**
     * The mean over the teachers who have a contracted load.
     *
     * <p>Those without one are left out rather than counted as zero: they would drag the figure
     * down and make a fully loaded department look idle.
     */
    private Double averageUtilisation(List<TeacherWorkload> teachers) {
        OptionalDouble average = teachers.stream()
                .map(TeacherWorkload::getUtilisation)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();

        return average.isPresent() ? round(average.getAsDouble()) : null;
    }

    private long countBand(List<TeacherWorkload> teachers, String band) {
        return teachers.stream().filter(teacher -> band.equals(teacher.getBand())).count();
    }

    private Double round(double value) {
        return bands.round(value);
    }
}
