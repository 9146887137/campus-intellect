package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_STUDENT_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_STUDENT_WRITE;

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
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for the students enrolled at the caller's institute.
 *
 * <p>Two ways in, and no third. A new intake comes through admissions - enquiry, offer,
 * acceptance, enrolment - and the students the institution already had are entered here by an
 * administrator. Both end in the same record, and both go through the same identity rules, so
 * one person cannot become two.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute.
 */
@ResponseBody
@Tag(name = "Student", description = "Rest APIs for the students enrolled at the caller's institute")
public interface StudentController {

  /**
   * Lists students of the caller's institute.
   *
   * @param request the filters, sorting and page, as query parameters
   * @return one page of students
   */
  @Operation(summary = "Search students",
      description = "Returns one page of the caller's own students. Filter by departmentPublicId, which is answered through the programmes that department runs, or by programPublicId for one programme.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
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
  PagedResponse<StudentResponse> search(@Valid @ModelAttribute StudentSearchRequest request);

  /**
   * Counts the students matching the filters.
   *
   * @param request the filters, as query parameters; paging and sorting are ignored
   * @return the number matching
   */
  @Operation(summary = "Count students",
      description = "Returns how many match, without fetching them. Intended for dashboard tiles.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = Long.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long count(@Valid @ModelAttribute StudentSearchRequest request);

  /**
   * Reads one student of the caller's institute.
   *
   * @param publicId the identifier a list response carries
   * @return the record
   */
  @Operation(summary = "Fetch by public id",
      description = "Returns one student of the caller's own institute.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  StudentResponse findById(
      @Parameter(description = "Public identifier", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Enters a student the institution already has.
   *
   * @param request who they are and what they are studying
   * @return the student as stored
   */
  @Operation(summary = "Enter an existing student",
      description = "For the students already studying at the institution when the product was "
          + "adopted, and for transfers in. A new intake comes through admissions instead, and "
          + "there is no other way to create one. Refused when an Aadhaar, PAN, email or phone "
          + "number already belongs to a student here: a register being typed in is exactly "
          + "where one person gets entered twice. The student code is allotted unless one is "
          + "given; the institution's own registration number is kept as sent.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StudentResponse create(@Valid @RequestBody StudentRequest request);

  /**
   * Corrects a student's record.
   *
   * @param publicId the student
   * @param request  what the caller sent
   * @return the student as stored
   */
  @Operation(summary = "Update a student",
      description = "The same identity rules apply, minus the record being edited: a student "
          + "keeping their own Aadhaar is not a duplicate of themselves.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StudentResponse update(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody StudentRequest request);

  /**
   * The next student code this institution would allot.
   *
   * @return the proposed code
   */
  @Operation(summary = "Suggest a student code",
      description = "What the next student will be called - DIT-STU-0007 - so the form can "
          + "show it instead of leaving an administrator guessing. Nothing is reserved: the "
          + "check on save is what settles it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CodeSuggestionResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/code-suggestion", produces = MediaType.APPLICATION_JSON_VALUE)
  CodeSuggestionResponse suggestCode();

  /**
   * Moves a student from one state to another.
   *
   * @param publicId the student
   * @param request  where they are moving to, why, and from when
   * @return the student as stored
   */
  @Operation(summary = "Change a student's status",
      description = "Deactivating somebody, putting them on hold, graduating them and "
          + "reactivating them are one operation with different destinations. Each writes a "
          + "line of history rather than overwriting the last one, so \"suspended since when, "
          + "and why\" has an answer. Anything that takes a student off the rolls must say why.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}/status", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  StudentResponse changeStatus(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody StudentStatusRequest request);

  /**
   * How a student's state has changed.
   *
   * @param publicId the student
   * @return the trail, newest first
   */
  @Operation(summary = "Read a student's status history",
      description = "Every change, newest first, with the day it took effect, the reason and "
          + "who made it. The first line is the one written when they were enrolled.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = StudentStatusHistoryResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/status-history", produces = MediaType.APPLICATION_JSON_VALUE)
  List<StudentStatusHistoryResponse> statusHistory(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * One student's academic record.
   *
   * @param publicId the student
   * @return their attendance, their results, their terms, their courses, their marks, their
   *         assignments and the tasks assigned to them
   */
  @Operation(summary = "Read a student's academic record",
      description = "Attendance as the register stands, performance from the published results, "
          + "every term they have been enrolled for, every course they registered on with its "
          + "own attendance and result, every examination mark, the assignments set on their "
          + "courses, and the tasks assigned to them. Nothing is a stored total, and a figure "
          + "nobody has recorded comes back as null rather than as zero.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentRecordResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/record", produces = MediaType.APPLICATION_JSON_VALUE)
  StudentRecordResponse record(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Where a student lives.
   *
   * @param publicId the student
   * @return their addresses
   */
  @Operation(summary = "List a student's addresses",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = AddressResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/addresses", produces = MediaType.APPLICATION_JSON_VALUE)
  List<AddressResponse> addresses(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Replaces where a student lives.
   *
   * @param publicId the student
   * @param requests the addresses to keep
   * @return their addresses as stored
   */
  @Operation(summary = "Replace a student's addresses",
      description = "The whole list at once, because that is the only way to say an address is "
          + "gone. Coordinates somebody resolved survive an edit that did not move the address.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = AddressResponse.class)))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}/addresses", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  List<AddressResponse> replaceAddresses(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody List<AddressRequest> requests);

  /**
   * What a student studied before this institution.
   *
   * @param publicId the student
   * @return their qualifications, earliest first
   */
  @Operation(summary = "List a student's previous education",
      description = "The tenth and twelfth marks an admission office checks eligibility "
          + "against, and whatever a lateral entry or a postgraduate brought with them.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = StudentEducationResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/education", produces = MediaType.APPLICATION_JSON_VALUE)
  List<StudentEducationResponse> education(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The documents in a student's file.
   *
   * @param publicId the student
   * @return the certificates produced at admission, and what became of each
   */
  @Operation(summary = "List a student's documents",
      description = "The certificates produced during admission, with the verification each "
          + "was given. These are the admission's own rows rather than copies, so a document "
          + "re-checked on the application reads the same here.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = ApplicationDocumentResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/documents", produces = MediaType.APPLICATION_JSON_VALUE)
  List<ApplicationDocumentResponse> documents(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Replaces what a student studied before.
   *
   * @param publicId the student
   * @param requests the qualifications to keep
   * @return their qualifications as stored
   */
  @Operation(summary = "Replace a student's previous education",
      description = "Whole list, same reason as addresses. A qualification somebody has "
          + "already verified keeps that verification when the row comes back unchanged.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_STUDENT_WRITE})},
      tags = {"Student"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = StudentEducationResponse.class)))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}/education", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  List<StudentEducationResponse> replaceEducation(
      @Parameter(description = "Public identifier of the student")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody List<StudentEducationRequest> requests);
}
