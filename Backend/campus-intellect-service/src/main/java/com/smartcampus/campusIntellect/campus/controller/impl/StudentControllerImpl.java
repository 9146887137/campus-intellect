package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.StudentController;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDocumentResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusHistoryResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentSearchRequest;
import com.smartcampus.campusIntellect.campus.service.StudentRecordService;
import com.smartcampus.campusIntellect.campus.service.ApplicationDocumentService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link StudentController}.
 *
 * <p>Logs what was asked for and delegates. The institute is resolved in the service, validation
 * is declared on the DTOs, and failures are translated by
 * {@link com.smartcampus.campusIntellect.campus.exception.CampusExceptionHandler}.
 */
@RestController("campusStudentController")
@RequestMapping(path = APIConstants.PATH_STUDENTS, produces = MediaType.APPLICATION_JSON_VALUE)
public class StudentControllerImpl implements StudentController {

  private static final Logger LOG = LogManager.getLogger(StudentControllerImpl.class);

  private final StudentService studentService;
  private final StudentRecordService recordService;

  private final ApplicationDocumentService documentService;

  public StudentControllerImpl(StudentService studentService, StudentRecordService recordService,
      ApplicationDocumentService documentService) {
    this.studentService = studentService;
    this.recordService = recordService;
    this.documentService = documentService;
  }

  @Override
  public PagedResponse<StudentResponse> search(StudentSearchRequest request) {
    LOG.info("Inside StudentControllerImpl method search for department {}", request.getDepartmentPublicId());
    PagedResponse<StudentResponse> page = studentService.search(request);
    LOG.debug("Inside StudentControllerImpl method search read {} of {} students",
        page.getContent().size(), page.getTotalElements());
    return page;
  }

  @Override
  public long count(StudentSearchRequest request) {
    LOG.info("Inside StudentControllerImpl method count for department {}", request.getDepartmentPublicId());
    return studentService.count(request);
  }

  @Override
  public StudentResponse findById(String publicId) {
    LOG.info("Inside StudentControllerImpl method findById for {}", publicId);
    return studentService.findByPublicId(publicId);
  }

  @Override
  public StudentResponse create(StudentRequest request) {
    LOG.info("Inside StudentControllerImpl method create for programme {}",
        request.getProgramPublicId());
    return studentService.create(request);
  }

  @Override
  public StudentResponse update(String publicId, StudentRequest request) {
    LOG.info("Inside StudentControllerImpl method update for student {}", publicId);
    return studentService.update(publicId, request);
  }

  @Override
  public CodeSuggestionResponse suggestCode() {
    LOG.info("Inside StudentControllerImpl method suggestCode");
    return studentService.suggestStudentCode();
  }

  @Override
  public StudentResponse changeStatus(String publicId, StudentStatusRequest request) {
    LOG.info("Inside StudentControllerImpl method changeStatus for student {} to {}",
        publicId, request.getStatus());
    return studentService.changeStatus(publicId, request);
  }

  @Override
  public List<StudentStatusHistoryResponse> statusHistory(String publicId) {
    LOG.info("Inside StudentControllerImpl method statusHistory for student {}", publicId);
    return studentService.statusHistory(publicId);
  }

  @Override
  public StudentRecordResponse record(String publicId) {
    LOG.info("Inside StudentControllerImpl method record for student {}", publicId);
    return recordService.forStudent(publicId);
  }

  @Override
  public List<AddressResponse> addresses(String publicId) {
    LOG.info("Inside StudentControllerImpl method addresses for student {}", publicId);
    return studentService.addressesFor(publicId);
  }

  @Override
  public List<AddressResponse> replaceAddresses(String publicId, List<AddressRequest> requests) {
    LOG.info("Inside StudentControllerImpl method replaceAddresses for student {} with {} row(s)",
        publicId, requests == null ? 0 : requests.size());
    return studentService.replaceAddresses(publicId, requests);
  }

  @Override
  public List<ApplicationDocumentResponse> documents(String publicId) {
    LOG.info("Inside StudentControllerImpl method documents for student {}", publicId);
    return documentService.forStudent(publicId);
  }

  @Override
  public List<StudentEducationResponse> education(String publicId) {
    LOG.info("Inside StudentControllerImpl method education for student {}", publicId);
    return studentService.educationFor(publicId);
  }

  @Override
  public List<StudentEducationResponse> replaceEducation(
      String publicId, List<StudentEducationRequest> requests) {
    LOG.info("Inside StudentControllerImpl method replaceEducation for student {} with {} row(s)",
        publicId, requests == null ? 0 : requests.size());
    return studentService.replaceEducation(publicId, requests);
  }
}
