package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.DepartmentAiController;
import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDraftRequest;
import com.smartcampus.campusIntellect.campus.service.DepartmentAiService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link DepartmentAiController}.
 *
 * <p>Delegates. Which prompt is used and what the assistant is told are decided in the service,
 * and a failure to reach it is translated by the exception handler into a 503 the screen can
 * carry on without.
 */
@RestController("campusDepartmentAiController")
@RequestMapping(path = APIConstants.PATH_DEPARTMENT_AI, produces = MediaType.APPLICATION_JSON_VALUE)
public class DepartmentAiControllerImpl implements DepartmentAiController {

  private static final Logger LOG = LogManager.getLogger(DepartmentAiControllerImpl.class);

  private final DepartmentAiService departmentAiService;

  public DepartmentAiControllerImpl(DepartmentAiService departmentAiService) {
    this.departmentAiService = departmentAiService;
  }

  @Override
  public AiSuggestionResponse describe(DepartmentDraftRequest draft) {
    LOG.info("Inside DepartmentAiControllerImpl method describe for {}", draft.getName());
    return departmentAiService.describeDraft(draft);
  }
}
