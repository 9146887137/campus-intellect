package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.AdmissionController;
import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRequest;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionFunnelResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionLetterResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDocumentResponse;
import com.smartcampus.campusIntellect.campus.dto.DocumentVerificationRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDecisionRequest;
import com.smartcampus.campusIntellect.campus.dto.EnrolmentRequest;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.OfferDeclineRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.AdmissionLetterService;
import com.smartcampus.campusIntellect.campus.service.ApplicationDocumentService;
import com.smartcampus.campusIntellect.campus.service.AdmissionOfferService;
import com.smartcampus.campusIntellect.campus.service.EnrolmentService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Implementation of {@link AdmissionController}.
 *
 * <p>Says what was asked for and hands it to the service that owns the step. There is no logic
 * here, including no decision about what may follow what: that is the application service's,
 * and a controller with its own copy would be a second place to change when the process does.
 */
@RestController("campusAdmissionController")
public class AdmissionControllerImpl implements AdmissionController {

  private static final Logger LOG = LogManager.getLogger(AdmissionControllerImpl.class);

  private final AdmissionCycleService cycleService;
  private final AdmissionApplicationService applicationService;
  private final AdmissionOfferService offerService;
  private final EnrolmentService enrolmentService;
  private final AdmissionLetterService letterService;
  private final ApplicationDocumentService documentService;

  public AdmissionControllerImpl(AdmissionCycleService cycleService,
      AdmissionApplicationService applicationService,
      AdmissionOfferService offerService,
      EnrolmentService enrolmentService,
      AdmissionLetterService letterService,
      ApplicationDocumentService documentService) {
    this.cycleService = cycleService;
    this.applicationService = applicationService;
    this.offerService = offerService;
    this.enrolmentService = enrolmentService;
    this.letterService = letterService;
    this.documentService = documentService;
  }

  // ---- Intakes --------------------------------------------------------------

  @Override
  public List<AdmissionCycleResponse> cycles(boolean openOnly) {
    LOG.info("Inside AdmissionControllerImpl method cycles openOnly={}", openOnly);
    return cycleService.findAll(openOnly);
  }

  @Override
  public AdmissionCycleResponse createCycle(AdmissionCycleRequest request) {
    LOG.info("Inside AdmissionControllerImpl method createCycle for {}", request.getCode());
    return cycleService.create(request);
  }

  @Override
  public AdmissionCycleResponse updateCycle(String publicId, AdmissionCycleRequest request) {
    LOG.info("Inside AdmissionControllerImpl method updateCycle for {}", publicId);
    return cycleService.update(publicId, request);
  }

  @Override
  public AdmissionCycleResponse setCycleOpen(String publicId, boolean open) {
    LOG.info("Inside AdmissionControllerImpl method setCycleOpen for {} to {}", publicId, open);
    return cycleService.setOpen(publicId, open);
  }

  @Override
  public CodeSuggestionResponse suggestCycleCode() {
    LOG.info("Inside AdmissionControllerImpl method suggestCycleCode");
    return cycleService.suggestCode();
  }

  // ---- Applications ---------------------------------------------------------

  @Override
  public PagedResponse<AdmissionApplicationResponse> searchApplications(
      FiqlSearchRequest request, String cyclePublicId, String programPublicId) {
    LOG.info("Inside AdmissionControllerImpl method searchApplications with filter {}",
        request.getFilter());
    return applicationService.search(request, cyclePublicId, programPublicId);
  }

  @Override
  public long countApplications(FiqlSearchRequest request, String cyclePublicId,
      String programPublicId) {
    LOG.info("Inside AdmissionControllerImpl method countApplications");
    return applicationService.count(request, cyclePublicId, programPublicId);
  }

  @Override
  public AdmissionFunnelResponse funnel(String cyclePublicId) {
    LOG.info("Inside AdmissionControllerImpl method funnel for cycle {}", cyclePublicId);
    return applicationService.funnel(cyclePublicId);
  }

  @Override
  public AdmissionApplicationResponse findApplication(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method findApplication for {}", publicId);
    return applicationService.findByPublicId(publicId);
  }

  @Override
  public AdmissionApplicationResponse createApplication(AdmissionApplicationRequest request) {
    LOG.info("Inside AdmissionControllerImpl method createApplication into cycle {}",
        request.getCyclePublicId());
    return applicationService.create(request);
  }

  @Override
  public AdmissionApplicationResponse updateApplication(String publicId,
      AdmissionApplicationRequest request) {
    LOG.info("Inside AdmissionControllerImpl method updateApplication for {}", publicId);
    return applicationService.update(publicId, request);
  }

  @Override
  public AdmissionApplicationResponse submitApplication(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method submitApplication for {}", publicId);
    return applicationService.submit(publicId);
  }

  @Override
  public AdmissionApplicationResponse decideApplication(String publicId,
      ApplicationDecisionRequest request) {
    LOG.info("Inside AdmissionControllerImpl method decideApplication for {} as {}",
        publicId, request.getDecision());
    return applicationService.decide(publicId, request);
  }

  @Override
  public AdmissionApplicationResponse withdrawApplication(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method withdrawApplication for {}", publicId);
    return applicationService.withdraw(publicId);
  }

  @Override
  public AdmissionLetterResponse letter(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method letter for application {}", publicId);
    return letterService.forApplication(publicId);
  }

  // ---- Documents ------------------------------------------------------------

  @Override
  public List<ApplicationDocumentResponse> documents(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method documents for application {}", publicId);
    return documentService.forApplication(publicId);
  }

  @Override
  public List<ApplicationDocumentResponse> uploadDocument(String publicId, String documentType,
      String documentNumber, MultipartFile file) {
    LOG.info("Inside AdmissionControllerImpl method uploadDocument {} for application {}",
        documentType, publicId);
    return documentService.upload(publicId, documentType, documentNumber, file);
  }

  @Override
  public List<ApplicationDocumentResponse> verifyDocument(String publicId,
      DocumentVerificationRequest request) {
    LOG.info("Inside AdmissionControllerImpl method verifyDocument {} to {}",
        publicId, request.getStatus());
    return documentService.verify(publicId, request);
  }

  @Override
  public List<ApplicationDocumentResponse> removeDocument(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method removeDocument {}", publicId);
    return documentService.remove(publicId);
  }

  @Override
  public ResponseEntity<byte[]> downloadDocument(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method downloadDocument {}", publicId);
    ApplicationDocumentService.StoredFile file = documentService.read(publicId);

    /* Inline, so a reviewer sees the certificate rather than downloading it, and with the
       name it was uploaded under so a saved copy is recognisable. */
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_TYPE,
            file.contentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : file.contentType())
        .header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.inline().filename(file.fileName() == null ? publicId : file.fileName())
                .build().toString())
        .body(file.content());
  }

  // ---- Offers ---------------------------------------------------------------

  @Override
  public List<AdmissionOfferResponse> offers(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method offers for application {}", publicId);
    return offerService.forApplication(publicId);
  }

  @Override
  public AdmissionOfferResponse issueOffer(String publicId, AdmissionOfferRequest request) {
    LOG.info("Inside AdmissionControllerImpl method issueOffer for application {}", publicId);
    return offerService.issue(publicId, request);
  }

  @Override
  public AdmissionOfferResponse acceptOffer(String publicId) {
    LOG.info("Inside AdmissionControllerImpl method acceptOffer for application {}", publicId);
    return offerService.accept(publicId);
  }

  @Override
  public AdmissionOfferResponse declineOffer(String publicId, OfferDeclineRequest request) {
    LOG.info("Inside AdmissionControllerImpl method declineOffer for application {}", publicId);
    return offerService.decline(publicId, request);
  }

  // ---- Enrolment ------------------------------------------------------------

  @Override
  public StudentResponse enrol(String publicId, EnrolmentRequest request) {
    LOG.info("Inside AdmissionControllerImpl method enrol for application {}", publicId);
    return enrolmentService.enrol(publicId, request);
  }
}
