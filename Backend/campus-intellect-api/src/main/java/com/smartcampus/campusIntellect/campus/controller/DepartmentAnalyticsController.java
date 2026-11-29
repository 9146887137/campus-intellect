package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH;

import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse;
import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentInsightResponse;
import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for what a department's own records add up to.
 *
 * <p>Apart from {@code DepartmentController}, which is about the record itself. These two are
 * derived: the figures across its staff, programmes, courses and students, and the findings
 * those figures support. Keeping them here means the shape of the department can change without
 * touching how it is summarised, and the other way round.
 */
@ResponseBody
@Tag(name = "Department analytics",
     description = "Figures and findings for one department of the caller's institute")
public interface DepartmentAnalyticsController {

  /**
   * The figures at the top of a department's page.
   *
   * @param publicId the department
   * @return its figures
   */
  @Operation(summary = "A department's figures",
      description = "Staff, programmes, courses and students counted for one department, in a single "
          + "call. Counted with the same rules the matching lists use, so the figure and the list "
          + "always agree.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentDashboardResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/dashboard", produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentDashboardResponse dashboard(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * What those figures say about the department.
   *
   * @param publicId the department
   * @return the findings, most serious first
   */
  @Operation(summary = "A department's findings",
      description = "Points worth a second look, worked out from the department's own records against "
          + "rules the institute configures - an unstaffed department, a programme with nobody "
          + "enrolled, a student-to-teacher ratio above the ceiling. Each finding carries the figure "
          + "it rests on. No language model is involved.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentInsightResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/insights", produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentInsightResponse insights(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * How the department's students have done in published results.
   *
   * @param publicId the department
   * @return pass rate, mean mark, grade spread and the weakest courses
   */
  @Operation(summary = "A department's exam performance",
      description = "Counted over published results for the courses this department owns. The pass "
          + "rate is over passes and failures only - a withheld or absent result is neither, and "
          + "counting it as a failure would punish a department for exams still being processed.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ExamPerformanceResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/exam-performance", produces = MediaType.APPLICATION_JSON_VALUE)
  ExamPerformanceResponse examPerformance(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * How attendance has gone in the department, month by month.
   *
   * @param publicId the department
   * @param months   how far back to look, 1 to 12
   * @return the monthly series and who is short of the threshold
   */
  @Operation(summary = "A department's attendance, month by month",
      description = "Marks taken in this department's own course offerings, grouped by month. "
          + "Present and late both count as attended - a late arrival was in the room. Months with "
          + "no marks are absent from the series rather than reported as zero attendance.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AttendancePerformanceResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/attendance-performance", produces = MediaType.APPLICATION_JSON_VALUE)
  AttendancePerformanceResponse attendancePerformance(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Parameter(description = "How many months back to count, 1 to 12", example = "6")
      @RequestParam(name = "months", required = false, defaultValue = "6") int months);

  /**
   * What the department's teachers are carrying.
   *
   * @param publicId the department
   * @return every active teacher, heaviest load first, with the totals across them
   */
  @Operation(summary = "A department's teaching load",
      description = "Hours a week assigned to each active teacher of this department, against what "
          + "their record says they should carry. Scoped by the teacher's own department, not by "
          + "whose course it is - a lecturer here teaching another department's course is still "
          + "carrying those hours. Teachers with nothing assigned are listed too: that is the half "
          + "of the question a list of assignments cannot answer.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = TeachingWorkloadResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/workload", produces = MediaType.APPLICATION_JSON_VALUE)
  TeachingWorkloadResponse workload(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The department's students who need someone to look at them.
   *
   * @param publicId the department
   * @param limit    how many to return; the totals still count them all
   * @return the students, most at risk first
   */
  @Operation(summary = "A department's at-risk students",
      description = "A named list, not a count. A student appears because of something already "
          + "recorded about them - attendance below the line, published failures outstanding, fees "
          + "past due - and carries the reasons and figures that put them there. Rules over the "
          + "records with thresholds the institute configures; nothing is predicted.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AtRiskStudentsResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/at-risk-students", produces = MediaType.APPLICATION_JSON_VALUE)
  AtRiskStudentsResponse atRiskStudents(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Parameter(description = "How many students to return, 1 to 200", example = "20")
      @RequestParam(name = "limit", required = false, defaultValue = "20") int limit);

  /**
   * What the department's figures add up to, in a few sentences.
   *
   * @param publicId the department
   * @return the proposed text
   */
  @Operation(summary = "Brief on the department's figures",
      description = "A few sentences on how the department is doing, from the same counts this page "
          + "already shows - staff, teachers, programmes, courses, students and the ratio between "
          + "them. The figures are computed here; only the reading of them is the model's. A "
          + "suggestion, saved nowhere.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department analytics"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AiSuggestionResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_AI_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/ai/briefing", produces = MediaType.APPLICATION_JSON_VALUE)
  AiSuggestionResponse brief(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);
}
