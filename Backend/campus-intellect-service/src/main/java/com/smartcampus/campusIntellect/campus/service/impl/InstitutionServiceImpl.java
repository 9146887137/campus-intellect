package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.InstitutionMapper;
import com.smartcampus.campusIntellect.campus.model.Institution;
import com.smartcampus.campusIntellect.campus.model.InstitutionStatus;
import com.smartcampus.campusIntellect.campus.repository.InstitutionDao;
import com.smartcampus.campusIntellect.campus.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of {@link InstitutionService}.
 *
 * <p>Inherits the plain entity CRUD from campus-core's {@link AbstractService} and adds the two
 * tenant-scoped lookups the rest of this package needs.
 */
@Service("campusInstitutionService")
public class InstitutionServiceImpl extends AbstractService<Long, Institution>
        implements InstitutionService {

    private static final Logger logger = LogManager.getLogger(InstitutionServiceImpl.class);

    /** Named on the failure so a form can point at something, even though no control sends it. */
    private static final String FIELD_INSTITUTION = "institution";

    private static final String NO_ACTIVE_INSTITUTION =
            "This institute has no active institution to file records under.";
    private static final String SEVERAL_INSTITUTIONS =
            "This institute runs more than one institution, so the one to file under is not settled.";

    private final InstitutionRepository repository;
    private final InstitutionDao dao;
    private final InstitutionMapper mapper;
    private final CoreUserIntegrationService coreUsers;

    public InstitutionServiceImpl(InstitutionRepository repository,
                                  InstitutionDao dao,
                                  InstitutionMapper mapper,
                                  CoreUserIntegrationService coreUsers) {
        this.repository = repository;
        this.dao = dao;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
    }

    @Override
    protected IGenericDao<Long, Institution> getDao() {
        return dao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InstitutionResponse> findAllActive() {
        CallerContext caller = coreUsers.resolveCaller();

        List<Institution> institutions = repository.findByCustomerIdAndStatusOrderByNameAsc(
                caller.getInstituteId(), InstitutionStatus.ACTIVE);

        logger.info("Found {} active institution(s) for tenant {}",
                institutions.size(), caller.getInstituteId());

        return mapper.toResponses(institutions);
    }

    @Override
    @Transactional(readOnly = true)
    public Long resolveForCaller() {
        return requireCurrent().getId();
    }

    @Override
    @Transactional(readOnly = true)
    public InstitutionResponse requireCurrent() {
        CallerContext caller = coreUsers.resolveCaller();

        List<Institution> active = repository.findByCustomerIdAndStatusOrderByNameAsc(
                caller.getInstituteId(), InstitutionStatus.ACTIVE);

        if (active.size() != 1) {
            logger.warn("Institute {} has {} active institution(s); cannot settle one for a new record",
                    caller.getInstituteId(), active.size());
            throw new InvalidReferenceException(FIELD_INSTITUTION,
                    active.isEmpty() ? NO_ACTIVE_INSTITUTION : SEVERAL_INSTITUTIONS);
        }

        return mapper.toResponse(active.get(0));
    }
}
