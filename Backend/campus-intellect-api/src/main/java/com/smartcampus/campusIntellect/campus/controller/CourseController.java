package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_COURSE_READ_SEARCH;

import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseResponse;
import com.smartcampus.campusIntellect.campus.dto.CourseSearchRequest;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for the courses the caller's institute teaches.
 *
 * <p>Read-only: these records are created by flows that are not yet rebuilt. What is here is
 * what a department's page and the directories need.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute.
 */
@ResponseBody
@Tag(name = "Course", description = "Rest APIs for the courses the caller's institute teaches")
public interface CourseController {

  /**
   * Lists courses of the caller's institute.
   *
   * @param request the filters, sorting and page, as query parameters
   * @return one page of courses
   */
  @Operation(summary = "Search courses",
      description = "Returns one page of the caller's own courses. Filter by departmentPublicId for the courses one department owns.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_COURSE_READ_SEARCH})},
      tags = {"Course"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = PagedResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_CORE_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "", produces = MediaType.APPLICATION_JSON_VALUE)
  PagedResponse<CourseResponse> search(@Valid @ModelAttribute CourseSearchRequest request);

  /**
   * Counts the courses matching the filters.
   *
   * @param request the filters, as query parameters; paging and sorting are ignored
   * @return the number matching
   */
  @Operation(summary = "Count courses",
      description = "Returns how many match, without fetching them. Intended for dashboard tiles.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_COURSE_READ_SEARCH})},
      tags = {"Course"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = Long.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long count(@Valid @ModelAttribute CourseSearchRequest request);

  /**
   * Reads one course of the caller's institute.
   *
   * @param publicId the identifier a list response carries
   * @return the record
   */
  @Operation(summary = "Fetch by public id",
      description = "Returns one course of the caller's own institute.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_COURSE_READ_SEARCH})},
      tags = {"Course"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CourseResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  CourseResponse findById(
      @Parameter(description = "Public identifier", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);
}
