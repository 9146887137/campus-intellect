package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_STAFF_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_AI_SUGGEST;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_STAFF_WRITE;

import com.smartcampus.campusIntellect.campus.dto.AccountInvitationResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.QualificationRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffExpertiseResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffFeedbackRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceSummaryResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffQualificationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRelieveRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponsibilityResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffTeachingResponse;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

/**
 * Rest APIs for {@code STAFF}, the people the institute employs.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute, so
 * there is nothing to edit in order to read or write another one's people.
 *
 * <p>An appointment here is an employment record. Who the person is belongs to campus-core,
 * which owns people across the platform: creating an appointment mirrors them into core with
 * the right role, and the response says whether that succeeded.
 */
@ResponseBody
@Tag(name = "Staff", description = "Rest APIs for the staff of the caller's institute")
public interface StaffController {

  /**
   * Lists staff of the caller's institute.
   *
   * @param request            the filter, sorting and page, as query parameters
   * @param departmentPublicId narrows to one department, or null for all of them
   * @return one page of staff
   */
  @Operation(summary = "Search staff",
      description = "Returns one page of the caller's own staff, narrowed by a FIQL filter - "
          + "status==ACTIVE, staffCategory==TEACHING;designation==*professor*, joiningDate=ge=2020-01-01, "
          + "employmentType=in=(PERMANENT,CONTRACT). Add departmentPublicId to narrow to one department. "
          + "No filter may name the institute or the numeric department id: the first comes from the "
          + "signed-in user and the second is not part of the contract. A field the list does not offer "
          + "is a 400 naming the field.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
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
  PagedResponse<StaffResponse> search(
      @Valid @ModelAttribute FiqlSearchRequest request,
      @Parameter(description = "Public identifier of a department to narrow to",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @RequestParam(value = APIConstants.DEPARTMENT_PUBLIC_ID, required = false) String departmentPublicId);

  /**
   * Counts staff matching the filters.
   *
   * @param request            the filter, as query parameters; paging and sorting are ignored
   * @param departmentPublicId narrows to one department, or null for all of them
   * @return the number matching
   */
  @Operation(summary = "Count staff",
      description = "Returns how many of the caller's staff match the same FIQL filter, without "
          + "fetching them. Intended for dashboard tiles and pagers.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = Long.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long count(
      @Valid @ModelAttribute FiqlSearchRequest request,
      @Parameter(description = "Public identifier of a department to narrow to",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @RequestParam(value = APIConstants.DEPARTMENT_PUBLIC_ID, required = false) String departmentPublicId);

  /**
   * One member of staff of the caller's institute.
   *
   * @param publicId the identifier a list response carries
   * @return the member of staff, with who they are read from campus-core
   */
  @Operation(summary = "Fetch a member of staff by public id",
      description = "Returns one member of the caller's own staff: the employment from this service "
          + "and the person from campus-core. The person's fields come back null when core could not "
          + "be asked; the employment is still correct.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  StaffResponse findById(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * An employee code this institute does not use yet.
   *
   * @param staffCategory the kind of post the code is for
   * @return the proposed code
   */
  @Operation(summary = "Propose an employee code",
      description = "Builds a code from the institution and the kind of post - DIT-FAC-0001 - and "
          + "returns the first one this institute does not already use. Nothing is reserved: a code "
          + "taken between the proposal and the save is refused on save.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CodeSuggestionResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/code-suggestion", produces = MediaType.APPLICATION_JSON_VALUE)
  CodeSuggestionResponse suggestCode(
      @Parameter(description = "Kind of post the code is for", example = "TEACHING")
      @RequestParam(value = APIConstants.STAFF_CATEGORY) StaffCategory staffCategory);

  /**
   * Appoints somebody at the caller's own institute.
   *
   * @param request the appointment, person and employment together
   * @return the member of staff as stored, carrying their new public identifier
   */
  @Operation(summary = "Appoint a member of staff",
      description = "Writes the employment under the signed-in person's institute and institution, "
          + "both taken from the access token rather than the payload, and mirrors the person into "
          + "campus-core with the matching role - TEACHER for teaching staff, STAFF otherwise. "
          + "employeeCode is unique per institute. If core cannot be reached the appointment is still "
          + "created, with identityLinked false, and POST /{publicId}/identity completes it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StaffResponse create(@Valid @RequestBody StaffRequest request);

  /**
   * Changes an appointment at the caller's institute.
   *
   * @param publicId the member of staff to change
   * @param request  the new details
   * @return the member of staff as stored
   */
  @Operation(summary = "Update a member of staff",
      description = "Changes one appointment of the caller's own institute and tells campus-core what "
          + "changed about the person. A status that ends the employment is refused here: use "
          + "POST /{publicId}/relieve, which records the date with it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StaffResponse update(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody StaffRequest request);

  /**
   * Ends somebody's employment.
   *
   * @param publicId the member of staff leaving
   * @param request  how and when the employment ended
   * @return the member of staff as stored
   */
  @Operation(summary = "Relieve a member of staff",
      description = "Records that somebody has left: RESIGNED, RETIRED or TERMINATED, with the date. "
          + "The row stays - their marks, classes and documents point at it - and they stop appearing "
          + "as active staff. There is no delete.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/relieve", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StaffResponse relieve(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody StaffRelieveRequest request);

  /**
   * Links an appointment to its campus-core person, or refreshes the link.
   *
   * @param publicId the member of staff to link
   * @return the member of staff, now linked
   */
  @Operation(summary = "Link a member of staff to campus-core",
      description = "Mirrors the appointment into campus-core and stores the user id it returns. For "
          + "an appointment created while core was unreachable, and safe to repeat: core upserts on "
          + "this service's own id, so a second call resolves the same person.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_CORE_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/identity", produces = MediaType.APPLICATION_JSON_VALUE)
  StaffResponse linkIdentity(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * What one member of staff is teaching.
   *
   * @param publicId the member of staff
   * @return their assignments, with contracted and assigned hours
   */
  @Operation(summary = "Fetch a member of staff's teaching",
      description = "Returns the course offerings this person is attached to, together with the hours "
          + "they are contracted for, the hours those offerings add up to, and the band that follows "
          + "from the two. Derived from the offerings, never stored.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffTeachingResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/teaching", produces = MediaType.APPLICATION_JSON_VALUE)
  StaffTeachingResponse teaching(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The qualifications one member of staff holds.
   *
   * @param publicId the member of staff
   * @return their qualifications, most recent first
   */
  @Operation(summary = "Fetch a member of staff's qualifications",
      description = "Returns the degrees and certifications recorded against this person, saying for "
          + "each whether the institution has seen the certificate.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffQualificationResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/qualifications", produces = MediaType.APPLICATION_JSON_VALUE)
  List<StaffQualificationResponse> qualifications(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The posts one member of staff holds in departments.
   *
   * @param publicId the member of staff
   * @return their posts, current first
   */
  @Operation(summary = "Fetch a member of staff's departmental posts",
      description = "Returns what this person holds in departments beyond belonging to one - head of "
          + "department, deputy, coordinator, examinations in charge - with the dates they held it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffResponsibilityResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/responsibilities", produces = MediaType.APPLICATION_JSON_VALUE)
  List<StaffResponsibilityResponse> responsibilities(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Gives somebody a sign-in account and invites them to set a password.
   *
   * @param publicId the member of staff to invite
   * @return whether they have an account, and whether the invitation went out
   */
  @Operation(summary = "Invite a member of staff to sign in",
      description = "Asks campus-core, which owns the identity provider, to make sure this person "
          + "has an account and to email them a link to set a password. No password is ever chosen, "
          + "returned or logged: the account carries a required action, so they set their own. Where "
          + "the platform has no email server the response says the invitation could not be sent and "
          + "the account still exists. Safe to repeat. Refused with a 400 while the appointment has "
          + "no campus-core person behind it - link the account first.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AccountInvitationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_CORE_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/invitation", produces = MediaType.APPLICATION_JSON_VALUE)
  AccountInvitationResponse invite(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * How one member of staff's teaching is going.
   *
   * @param publicId the member of staff
   * @return their rating, week, subjects, results and attendance
   */
  @Operation(summary = "Fetch a member of staff's performance",
      description = "Returns five things a head of department asks about one teacher, each derived "
          + "from the records rather than stored: what students said about them, the hours their "
          + "published timetable puts them in front of a class each day, what they teach, how those "
          + "courses did in examinations, and the attendance in the sessions they took. Every part "
          + "can be empty, and empty is said rather than filled in - a teacher with no feedback is "
          + "not a teacher rated zero.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffPerformanceResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/performance", produces = MediaType.APPLICATION_JSON_VALUE)
  StaffPerformanceResponse performance(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Records what a student thought of the teaching they received.
   *
   * @param publicId the member of staff being rated
   * @param request  the offering and the five scores
   * @return the teacher's figures as they now stand
   */
  @Operation(summary = "Give feedback on a member of staff",
      description = "Records one student's view of one offering they were taught: five scores out of "
          + "five and an optional comment. The student is taken from the signed-in user, never from "
          + "the payload, and must be registered on that offering - so nobody can rate teaching they "
          + "did not attend or file feedback as somebody else. One student may rate one teacher on "
          + "one offering once; a second attempt is a 409. Feedback is only ever read back as counts "
          + "and averages, never attributed.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_READ_SEARCH})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffPerformanceResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/feedback", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StaffPerformanceResponse giveFeedback(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody StaffFeedbackRequest request);

  /**
   * What the assistant makes of somebody's teaching record.
   *
   * @param publicId the member of staff
   * @return where it places them, and the figures it read
   */
  @Operation(summary = "Assess a member of staff's expertise",
      description = "Asks the assistant to read this institution's own figures about one person - "
          + "qualification, specialisation, what they teach, how those courses did, what students "
          + "said - and say what they appear to be strong at. Returns a level, a headline, short "
          + "lists of strengths and things to develop, and the evidence it rests on, which is built "
          + "here rather than by the model so it can be checked against the rest of the page. "
          + "Generated text: the screen says so.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_AI_SUGGEST})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffExpertiseResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_AI_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/ai/expertise", produces = MediaType.APPLICATION_JSON_VALUE)
  StaffExpertiseResponse expertise(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The written summary that opens a performance report.
   *
   * @param publicId the member of staff
   * @return the summary, in the parts a report places separately
   */
  @Operation(summary = "Write a member of staff's performance summary",
      description = "Asks the assistant to read the same figures the performance tab draws - the "
          + "teaching they carry, the classes the register says were held, what students answered "
          + "and how their courses did - and write them up for a report. Returns the summary in "
          + "labelled parts, so a template can place each paragraph, with the evidence it rests "
          + "on, which is built here rather than by the model. Written on request, never stored: "
          + "the figures move, and a saved summary would quietly go stale. Generated text: the "
          + "screen says so.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_AI_SUGGEST})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffPerformanceSummaryResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_AI_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/{publicId}/ai/performance-summary",
      produces = MediaType.APPLICATION_JSON_VALUE)
  StaffPerformanceSummaryResponse performanceSummary(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Replaces somebody's education history.
   *
   * @param publicId the member of staff
   * @param requests the qualifications to keep
   * @return their qualifications as stored
   */
  @Operation(summary = "Replace a member of staff's qualifications",
      description = "Stores the education history sent, in place of whatever was on file: a "
          + "qualification absent from the list has been removed, which a partial update could not "
          + "say. An empty list clears them. Whether a certificate has been seen is not part of the "
          + "payload - that is recorded by whoever checked it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STAFF_WRITE})},
      tags = {"Staff"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StaffQualificationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}/qualifications", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  List<StaffQualificationResponse> replaceQualifications(
      @Parameter(description = "Public identifier of the member of staff",
          example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody List<QualificationRequest> requests);
}
