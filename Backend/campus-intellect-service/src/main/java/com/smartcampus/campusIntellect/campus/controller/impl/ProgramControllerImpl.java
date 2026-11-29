package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.ProgramController;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRequest;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramSearchRequest;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link ProgramController}.
 *
 * <p>Logs what was asked for and delegates. The institute is resolved in the service, validation
 * is declared on the DTOs, and failures are translated by
 * {@link com.smartcampus.campusIntellect.campus.exception.CampusExceptionHandler}.
 */
@RestController("campusProgramController")
@RequestMapping(path = APIConstants.PATH_PROGRAMS, produces = MediaType.APPLICATION_JSON_VALUE)
public class ProgramControllerImpl implements ProgramController {

  private static final Logger LOG = LogManager.getLogger(ProgramControllerImpl.class);

  private final ProgramService programService;

  public ProgramControllerImpl(ProgramService programService) {
    this.programService = programService;
  }

  @Override
  public PagedResponse<ProgramResponse> search(ProgramSearchRequest request) {
    LOG.info("Inside ProgramControllerImpl method search for department {}", request.getDepartmentPublicId());
    PagedResponse<ProgramResponse> page = programService.search(request);
    LOG.debug("Inside ProgramControllerImpl method search read {} of {} programmes",
        page.getContent().size(), page.getTotalElements());
    return page;
  }

  @Override
  public long count(ProgramSearchRequest request) {
    LOG.info("Inside ProgramControllerImpl method count for department {}", request.getDepartmentPublicId());
    return programService.count(request);
  }

  @Override
  public ProgramResponse findById(String publicId) {
    LOG.info("Inside ProgramControllerImpl method findById for {}", publicId);
    return programService.findByPublicId(publicId);
  }

  @Override
  public ProgramResponse create(ProgramRequest request) {
    LOG.info("Inside ProgramControllerImpl method create for programme {}", request.getCode());
    return programService.create(request);
  }

  @Override
  public ProgramResponse update(String publicId, ProgramRequest request) {
    LOG.info("Inside ProgramControllerImpl method update for programme {}", publicId);
    return programService.update(publicId, request);
  }

  @Override
  public void retire(String publicId) {
    LOG.info("Inside ProgramControllerImpl method retire for programme {}", publicId);
    programService.retire(publicId);
  }
}
