package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.StaffController;
import com.smartcampus.campusIntellect.campus.dto.AccountInvitationResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffExpertiseResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffFeedbackRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceSummaryResponse;
import com.smartcampus.campusIntellect.campus.dto.QualificationRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffQualificationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRelieveRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponsibilityResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffTeachingResponse;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.service.StaffAiService;
import com.smartcampus.campusIntellect.campus.service.StaffPerformanceService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implementation of {@link StaffController}.
 *
 * <p>Logs what was asked for and delegates. The institute is resolved in the service, validation
 * is declared on the DTOs, and failures are translated by
 * {@link com.smartcampus.campusIntellect.campus.exception.CampusExceptionHandler}.
 */
@RestController("campusStaffController")
@RequestMapping(path = APIConstants.PATH_STAFF, produces = MediaType.APPLICATION_JSON_VALUE)
public class StaffControllerImpl implements StaffController {

  private static final Logger LOG = LogManager.getLogger(StaffControllerImpl.class);

  private final StaffService staffService;
  private final StaffPerformanceService performanceService;
  private final StaffAiService aiService;

  public StaffControllerImpl(StaffService staffService,
      StaffPerformanceService performanceService,
      StaffAiService aiService) {
    this.staffService = staffService;
    this.performanceService = performanceService;
    this.aiService = aiService;
  }

  @Override
  public PagedResponse<StaffResponse> search(FiqlSearchRequest request, String departmentPublicId) {
    LOG.info("Inside StaffControllerImpl method search with filter {} for department {}",
        request.getFilter(), departmentPublicId);

    PagedResponse<StaffResponse> page = staffService.search(request, departmentPublicId);

    LOG.debug("Inside StaffControllerImpl method search read {} of {} staff",
        page.getContent().size(), page.getTotalElements());
    return page;
  }

  @Override
  public long count(FiqlSearchRequest request, String departmentPublicId) {
    LOG.info("Inside StaffControllerImpl method count with filter {} for department {}",
        request.getFilter(), departmentPublicId);
    return staffService.count(request, departmentPublicId);
  }

  @Override
  public StaffResponse findById(String publicId) {
    LOG.info("Inside StaffControllerImpl method findById for {}", publicId);
    return staffService.findByPublicId(publicId);
  }

  @Override
  public CodeSuggestionResponse suggestCode(StaffCategory staffCategory) {
    LOG.info("Inside StaffControllerImpl method suggestCode for {}", staffCategory);
    return staffService.suggestEmployeeCode(staffCategory);
  }

  @Override
  public StaffResponse create(StaffRequest request) {
    LOG.info("Inside StaffControllerImpl method create for code {}", request.getEmployeeCode());
    return staffService.create(request);
  }

  @Override
  public StaffResponse update(String publicId, StaffRequest request) {
    LOG.info("Inside StaffControllerImpl method update for {}", publicId);
    return staffService.update(publicId, request);
  }

  @Override
  public StaffResponse relieve(String publicId, StaffRelieveRequest request) {
    LOG.info("Inside StaffControllerImpl method relieve for {} as {}", publicId, request.getStatus());
    return staffService.relieve(publicId, request);
  }

  @Override
  public StaffResponse linkIdentity(String publicId) {
    LOG.info("Inside StaffControllerImpl method linkIdentity for {}", publicId);
    return staffService.linkIdentity(publicId);
  }

  @Override
  public AccountInvitationResponse invite(String publicId) {
    LOG.info("Inside StaffControllerImpl method invite for {}", publicId);
    return staffService.inviteToSignIn(publicId);
  }

  @Override
  public StaffTeachingResponse teaching(String publicId) {
    LOG.info("Inside StaffControllerImpl method teaching for {}", publicId);
    return staffService.teachingFor(publicId);
  }

  @Override
  public List<StaffQualificationResponse> qualifications(String publicId) {
    LOG.info("Inside StaffControllerImpl method qualifications for {}", publicId);
    return staffService.qualificationsFor(publicId);
  }

  @Override
  public List<StaffResponsibilityResponse> responsibilities(String publicId) {
    LOG.info("Inside StaffControllerImpl method responsibilities for {}", publicId);
    return staffService.responsibilitiesFor(publicId);
  }

  @Override
  public StaffPerformanceResponse performance(String publicId) {
    LOG.info("Inside StaffControllerImpl method performance for {}", publicId);
    return performanceService.forStaff(publicId);
  }

  @Override
  public StaffPerformanceResponse giveFeedback(String publicId, StaffFeedbackRequest request) {
    LOG.info("Inside StaffControllerImpl method giveFeedback for {} on offering {}",
        publicId, request.getOfferingPublicId());
    return performanceService.recordFeedback(publicId, request);
  }

  @Override
  public StaffExpertiseResponse expertise(String publicId) {
    LOG.info("Inside StaffControllerImpl method expertise for {}", publicId);
    return aiService.assessExpertise(publicId);
  }

  @Override
  public StaffPerformanceSummaryResponse performanceSummary(String publicId) {
    LOG.info("Inside StaffControllerImpl method performanceSummary for {}", publicId);
    return aiService.summarisePerformance(publicId);
  }

  @Override
  public List<StaffQualificationResponse> replaceQualifications(
      String publicId, List<QualificationRequest> requests) {
    LOG.info("Inside StaffControllerImpl method replaceQualifications for {} with {} row(s)",
        publicId, requests == null ? 0 : requests.size());
    return staffService.replaceQualifications(publicId, requests);
  }
}
