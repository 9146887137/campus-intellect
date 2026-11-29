package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.BatchController;
import com.smartcampus.campusIntellect.campus.dto.BatchRequest;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.service.BatchService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Implementation of {@link BatchController}. */
@RestController("campusBatchController")
public class BatchControllerImpl implements BatchController {

  private static final Logger LOG = LogManager.getLogger(BatchControllerImpl.class);

  private final BatchService batchService;

  public BatchControllerImpl(BatchService batchService) {
    this.batchService = batchService;
  }

  @Override
  public List<BatchResponse> search(String programPublicId, boolean activeOnly) {
    LOG.info("Inside BatchControllerImpl method search for programme {} activeOnly={}",
        programPublicId, activeOnly);
    return batchService.findAll(programPublicId, activeOnly);
  }

  @Override
  public BatchResponse findById(String publicId) {
    LOG.info("Inside BatchControllerImpl method findById for batch {}", publicId);
    return batchService.findByPublicId(publicId);
  }

  @Override
  public CodeSuggestionResponse suggestCode(String programPublicId) {
    LOG.info("Inside BatchControllerImpl method suggestCode for programme {}", programPublicId);
    return batchService.suggestCode(programPublicId);
  }

  @Override
  public BatchResponse create(BatchRequest request) {
    LOG.info("Inside BatchControllerImpl method create for batch {}", request.getCode());
    return batchService.create(request);
  }

  @Override
  public BatchResponse update(String publicId, BatchRequest request) {
    LOG.info("Inside BatchControllerImpl method update for batch {}", publicId);
    return batchService.update(publicId, request);
  }

  @Override
  public BatchResponse complete(String publicId) {
    LOG.info("Inside BatchControllerImpl method complete for batch {}", publicId);
    return batchService.complete(publicId);
  }
}
