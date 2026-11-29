package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.DepartmentController;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadCandidateResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadResponse;
import com.smartcampus.campusIntellect.campus.service.DepartmentHeadService;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link DepartmentController}.
 *
 * <p>Delegates to {@link DepartmentService} and holds no business logic. Validation is declared
 * on the DTOs, the institute and institution are settled in the service, and failures are
 * translated centrally by
 * {@link com.smartcampus.campusIntellect.campus.exception.CampusExceptionHandler} - so there are
 * no try/catch blocks here.
 */
@RestController("campusDepartmentController")
@RequestMapping(path = APIConstants.PATH_DEPARTMENTS, produces = MediaType.APPLICATION_JSON_VALUE)
public class DepartmentControllerImpl implements DepartmentController {

  private static final Logger LOG = LogManager.getLogger(DepartmentControllerImpl.class);

  private final DepartmentService departmentService;
  private final DepartmentHeadService headService;

  public DepartmentControllerImpl(DepartmentService departmentService,
      DepartmentHeadService headService) {
    this.departmentService = departmentService;
    this.headService = headService;
  }

  @Override
  public PagedResponse<DepartmentResponse> search(FiqlSearchRequest request) {
    LOG.info("Inside DepartmentControllerImpl method search with filter {}", request.getFilter());
    PagedResponse<DepartmentResponse> departments = departmentService.search(request);
    LOG.debug("Inside DepartmentControllerImpl method search read {} of {} departments",
        departments.getContent().size(), departments.getTotalElements());
    return departments;
  }

  @Override
  public long count(FiqlSearchRequest request) {
    LOG.info("Inside DepartmentControllerImpl method count with filter {}", request.getFilter());
    return departmentService.count(request);
  }

  @Override
  public DepartmentResponse findById(String publicId) {
    LOG.info("Inside DepartmentControllerImpl method findById for department {}", publicId);
    return departmentService.findByPublicId(publicId);
  }

  @Override
  public DepartmentResponse create(DepartmentRequest request) {
    LOG.info("Inside DepartmentControllerImpl method create for code {}", request.getCode());
    return departmentService.create(request);
  }

  @Override
  public DepartmentResponse update(String publicId, DepartmentRequest request) {
    LOG.info("Inside DepartmentControllerImpl method update for department {}", publicId);
    return departmentService.update(publicId, request);
  }

  @Override
  public void deleteById(String publicId) {
    LOG.info("Inside DepartmentControllerImpl method deleteById for department {}", publicId);
    departmentService.deleteByPublicId(publicId);
  }

  @Override
  public CodeSuggestionResponse suggestCode(String name) {
    LOG.info("Inside DepartmentControllerImpl method suggestCode for {}", name);
    return departmentService.suggestCode(name);
  }

  @Override
  public DepartmentHeadResponse head(String publicId) {
    LOG.info("Inside DepartmentControllerImpl method head for department {}", publicId);
    return headService.current(publicId);
  }

  @Override
  public List<DepartmentHeadCandidateResponse> headCandidates(String publicId) {
    LOG.info("Inside DepartmentControllerImpl method headCandidates for department {}", publicId);
    return headService.candidates(publicId);
  }

  @Override
  public DepartmentHeadResponse appointHead(String publicId, DepartmentHeadRequest request) {
    LOG.info("Inside DepartmentControllerImpl method appointHead for department {} and staff {}",
        publicId, request.getStaffPublicId());
    return headService.appoint(publicId, request);
  }

  @Override
  public DepartmentHeadResponse vacateHead(String publicId) {
    LOG.info("Inside DepartmentControllerImpl method vacateHead for department {}", publicId);
    return headService.vacate(publicId);
  }
}
