package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.InstitutionController;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link InstitutionController}.
 *
 * <p>Delegates to {@link InstitutionService}. The institute is resolved there from the access
 * token, so this takes no parameter that could widen the lookup.
 */
@RestController("campusInstitutionController")
@RequestMapping(path = APIConstants.PATH_INSTITUTIONS, produces = MediaType.APPLICATION_JSON_VALUE)
public class InstitutionControllerImpl implements InstitutionController {

  private static final Logger LOG = LogManager.getLogger(InstitutionControllerImpl.class);

  private final InstitutionService institutionService;

  public InstitutionControllerImpl(InstitutionService institutionService) {
    this.institutionService = institutionService;
  }

  @Override
  public List<InstitutionResponse> findAll() {
    LOG.info("Inside InstitutionControllerImpl method findAll");
    return institutionService.findAllActive();
  }
}
