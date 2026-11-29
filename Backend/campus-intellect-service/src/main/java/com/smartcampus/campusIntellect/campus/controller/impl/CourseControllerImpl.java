package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.CourseController;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseSearchRequest;
import com.smartcampus.campusIntellect.campus.service.CourseService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link CourseController}.
 *
 * <p>Logs what was asked for and delegates. The institute is resolved in the service, validation
 * is declared on the DTOs, and failures are translated by
 * {@link com.smartcampus.campusIntellect.campus.exception.CampusExceptionHandler}.
 */
@RestController("campusCourseController")
@RequestMapping(path = APIConstants.PATH_COURSES, produces = MediaType.APPLICATION_JSON_VALUE)
public class CourseControllerImpl implements CourseController {

  private static final Logger LOG = LogManager.getLogger(CourseControllerImpl.class);

  private final CourseService courseService;

  public CourseControllerImpl(CourseService courseService) {
    this.courseService = courseService;
  }

  @Override
  public PagedResponse<CourseResponse> search(CourseSearchRequest request) {
    LOG.info("Inside CourseControllerImpl method search for department {}", request.getDepartmentPublicId());
    PagedResponse<CourseResponse> page = courseService.search(request);
    LOG.debug("Inside CourseControllerImpl method search read {} of {} courses",
        page.getContent().size(), page.getTotalElements());
    return page;
  }

  @Override
  public long count(CourseSearchRequest request) {
    LOG.info("Inside CourseControllerImpl method count for department {}", request.getDepartmentPublicId());
    return courseService.count(request);
  }

  @Override
  public CourseResponse findById(String publicId) {
    LOG.info("Inside CourseControllerImpl method findById for {}", publicId);
    return courseService.findByPublicId(publicId);
  }
}
