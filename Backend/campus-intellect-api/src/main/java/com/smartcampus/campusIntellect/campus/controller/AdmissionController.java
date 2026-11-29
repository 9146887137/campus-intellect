package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_ADMISSION_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_ADMISSION_WRITE;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Rest APIs for admissions: intakes, applications, offers and enrolment.
 *
 * <p>The endpoints are the steps of the process, in order, and each refuses to run out of it.
 * There is no endpoint that sets a stage, and none that creates a student: a student exists
 * because an offer was accepted and enrolled, which is the last call here.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute.
 */
@ResponseBody
@RequestMapping("/campus/admissions")
@Tag(name = "Admissions", description = "Intakes, applications, offers and enrolment")
public interface AdmissionController {

  // ---- Intakes --------------------------------------------------------------

  /**
   * The intakes this institute runs.
   *
   * @param openOnly true for the ones taking applications now
   * @return the intakes
   */
  @Operation(summary = "List admission cycles",
      description = "Every intake this institute has, newest first. An institution runs one or "
          + "two a year, so this is a list rather than a page.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = AdmissionCycleResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/cycles", produces = MediaType.APPLICATION_JSON_VALUE)
  List<AdmissionCycleResponse> cycles(
      @Parameter(description = "Only the intakes taking applications now")
      @RequestParam(name = "openOnly", required = false, defaultValue = "false") boolean openOnly);

  /**
   * Opens a new intake, in draft.
   *
   * @param request what the caller sent
   * @return the intake as stored
   */
  @Operation(summary = "Create an admission cycle",
      description = "Creates an intake in draft. It takes no applications until it is opened, "
          + "because the programmes and seats are set up after it exists.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionCycleResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "/cycles", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionCycleResponse createCycle(@Valid @RequestBody AdmissionCycleRequest request);

  /**
   * Edits an intake.
   *
   * @param publicId the intake
   * @param request  what the caller sent
   * @return the intake as stored
   */
  @Operation(summary = "Update an admission cycle",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionCycleResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/cycles/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionCycleResponse updateCycle(
      @Parameter(description = "Public identifier of the intake")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody AdmissionCycleRequest request);

  /**
   * A code this institution does not use yet, for a new intake.
   *
   * @return the suggested code
   */
  @Operation(summary = "Suggest an intake code",
      description = "ADM- and the year, counted up until one this institution does not use is "
          + "found. Proposed, not reserved: the duplicate check on save is what makes it final.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CodeSuggestionResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/cycles/code-suggestion", produces = MediaType.APPLICATION_JSON_VALUE)
  CodeSuggestionResponse suggestCycleCode();

  /**
   * Opens or closes an intake.
   *
   * @param publicId the intake
   * @param open     true to open it, false to close it
   * @return the intake as stored
   */
  @Operation(summary = "Open or close an admission cycle",
      description = "Closing does not touch the applications already in it: they carry on "
          + "through verification, offers and enrolment, which is what closing an intake means.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionCycleResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/cycles/{publicId}/open", produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionCycleResponse setCycleOpen(
      @Parameter(description = "Public identifier of the intake")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Parameter(description = "true to take applications, false to stop")
      @RequestParam(name = "open", defaultValue = "true") boolean open);

  // ---- Applications ---------------------------------------------------------

  /**
   * Applications of this institute.
   *
   * @param request         the FIQL filter, offset, limit and order
   * @param cyclePublicId   narrow to one intake
   * @param programPublicId narrow to one programme
   * @return one page of applications
   */
  @Operation(summary = "Search applications",
      description = "One page of applications, filtered in FIQL over the application's own "
          + "fields - applicant name, stage, status, decision, merit rank - and narrowed to an "
          + "intake or a programme by their public ids.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = PagedResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications", produces = MediaType.APPLICATION_JSON_VALUE)
  PagedResponse<AdmissionApplicationResponse> searchApplications(
      @Valid @ModelAttribute FiqlSearchRequest request,
      @Parameter(description = "Public identifier of an intake")
      @RequestParam(name = "cyclePublicId", required = false) String cyclePublicId,
      @Parameter(description = "Public identifier of a programme")
      @RequestParam(name = "programPublicId", required = false) String programPublicId);

  /**
   * How many match.
   *
   * @param request         the same filter
   * @param cyclePublicId   narrow to one intake
   * @param programPublicId narrow to one programme
   * @return the count
   */
  @Operation(summary = "Count applications",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long countApplications(
      @Valid @ModelAttribute FiqlSearchRequest request,
      @RequestParam(name = "cyclePublicId", required = false) String cyclePublicId,
      @RequestParam(name = "programPublicId", required = false) String programPublicId);

  /**
   * How an intake is going, counted by stage.
   *
   * @param cyclePublicId the intake; every application when it is left out
   * @return the counts
   */
  @Operation(summary = "Count the admission funnel",
      description = "How many applications are at each stage. Counted from the applications "
          + "themselves, never stored.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionFunnelResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/funnel", produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionFunnelResponse funnel(
      @RequestParam(name = "cyclePublicId", required = false) String cyclePublicId);

  /**
   * One application.
   *
   * @param publicId the application
   * @return the application, its live offer and what may be done to it next
   */
  @Operation(summary = "Fetch an application",
      description = "Carries the live offer and the actions the server will allow next, so a "
          + "screen draws the buttons the rules actually permit.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse findApplication(
      @Parameter(description = "Public identifier of the application")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Takes an application.
   *
   * @param request what the caller sent
   * @return the application as stored
   */
  @Operation(summary = "Take an application",
      description = "Files an application into an open intake. Refused when the applicant is "
          + "already a student here, or has already applied to this intake: the identity "
          + "numbers are checked at the counter rather than at enrolment.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "/applications", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse createApplication(
      @Valid @RequestBody AdmissionApplicationRequest request);

  /**
   * Corrects an application that has not been decided.
   *
   * @param publicId the application
   * @param request  what the caller sent
   * @return the application as stored
   */
  @Operation(summary = "Update an application",
      description = "Only before a decision. After one, the application is the evidence of "
          + "what was decided and on what.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/applications/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse updateApplication(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody AdmissionApplicationRequest request);

  /**
   * Submits an application for verification.
   *
   * @param publicId the application
   * @return the application as stored
   */
  @Operation(summary = "Submit an application",
      description = "Needs a programme and a way to reach the applicant. Refused with the "
          + "missing field named rather than accepted and stuck.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/applications/{publicId}/submission",
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse submitApplication(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Records the institution's decision.
   *
   * @param publicId the application
   * @param request  the decision, the merit figures and the remarks
   * @return the application as stored
   */
  @Operation(summary = "Decide an application",
      description = "Selected, waitlisted or rejected, on a submitted application only. Who "
          + "decided and when come from the token and the clock; a rejection must say why.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/applications/{publicId}/decision",
      consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse decideApplication(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody ApplicationDecisionRequest request);

  /**
   * Closes an application nobody is taking further.
   *
   * @param publicId the application
   * @return the application as stored
   */
  @Operation(summary = "Withdraw an application",
      description = "Not a delete: a withdrawn application is part of how the intake went, and "
          + "the funnel counts it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionApplicationResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @DeleteMapping(path = "/applications/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionApplicationResponse withdrawApplication(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  // ---- Offers ---------------------------------------------------------------

  /**
   * The letter that goes with one application.
   *
   * @param publicId the application
   * @return the letter, rendered from the template this institution ships
   */
  @Operation(summary = "Read an application's letter",
      description = "An acknowledgement, a provisional offer or a confirmation of admission, "
          + "chosen by the stage the application has reached. Rendered on the server from a "
          + "template under resources/letters, so what is printed and what is sent are the "
          + "same document. Stamped with a verification code once the institution has "
          + "committed - an accepted offer, or a student on the rolls.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionLetterResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications/{publicId}/letter", produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionLetterResponse letter(
      @Parameter(description = "Public identifier of the application")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The documents checklist for one application.
   *
   * @param publicId the application
   * @return one line per document the institution asks for, and any other that was produced
   */
  @Operation(summary = "Read an application's documents checklist",
      description = "Every document this institution asks an applicant for, whether or not "
          + "anything has been produced against it, followed by anything produced that was "
          + "not asked for. What is asked for is configuration, not code.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = ApplicationDocumentResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications/{publicId}/documents",
      produces = MediaType.APPLICATION_JSON_VALUE)
  List<ApplicationDocumentResponse> documents(
      @Parameter(description = "Public identifier of the application")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Takes a document in against one line of the checklist.
   *
   * @param publicId       the application
   * @param documentType   the line of the checklist, such as MARK_SHEET_12
   * @param documentNumber the number on the certificate, where it has one
   * @param file           what was produced
   * @return the checklist as it now stands
   */
  @Operation(summary = "Upload a document",
      description = "Uploading again against the same line replaces what is there and sets "
          + "it back to pending: whatever was decided about the previous file was decided "
          + "about that file. Size and content type are checked against this institution's "
          + "configuration.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = ApplicationDocumentResponse.class)))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "/applications/{publicId}/documents",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  List<ApplicationDocumentResponse> uploadDocument(
      @Parameter(description = "Public identifier of the application")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @RequestParam(name = "documentType") String documentType,
      @RequestParam(name = "documentNumber", required = false) String documentNumber,
      @RequestPart(name = "file") MultipartFile file);

  /**
   * Records what an officer made of a document.
   *
   * @param publicId the document, addressed by its file's public identifier
   * @param request  the verdict, and the reason where it is not a pass
   * @return the checklist as it now stands
   */
  @Operation(summary = "Verify a document",
      description = "A rejection or a request to resubmit has to say why: an applicant told "
          + "only that their document was refused cannot do anything about it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = ApplicationDocumentResponse.class)))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/documents/{publicId}/verification",
      consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  List<ApplicationDocumentResponse> verifyDocument(
      @Parameter(description = "Public identifier of the document")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody DocumentVerificationRequest request);

  /**
   * Removes a document that should not have been taken in.
   *
   * @param publicId the document
   * @return the checklist as it now stands
   */
  @Operation(summary = "Remove a document",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @DeleteMapping(path = "/documents/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  List<ApplicationDocumentResponse> removeDocument(
      @Parameter(description = "Public identifier of the document")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The document itself, for showing or downloading.
   *
   * @param publicId the document
   * @return the bytes, with the name and type it was uploaded under
   */
  @Operation(summary = "Download a document",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @GetMapping(path = "/documents/{publicId}/file")
  ResponseEntity<byte[]> downloadDocument(
      @Parameter(description = "Public identifier of the document")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Every offer made on an application.
   *
   * @param publicId the application
   * @return the offers, newest first
   */
  @Operation(summary = "List the offers on an application",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_READ_SEARCH})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = AdmissionOfferResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/applications/{publicId}/offers", produces = MediaType.APPLICATION_JSON_VALUE)
  List<AdmissionOfferResponse> offers(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Offers a place.
   *
   * @param publicId the application
   * @param request  the batch, the kind of offer and any token amount
   * @return the offer as stored
   */
  @Operation(summary = "Issue an offer",
      description = "Against a selected application only, into a batch of the programme applied "
          + "for, expiring after the intake's own offer validity. One live offer per "
          + "application: nobody holds two places at once.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionOfferResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "/applications/{publicId}/offers",
      consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionOfferResponse issueOffer(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody AdmissionOfferRequest request);

  /**
   * Records that the applicant took the place.
   *
   * @param publicId the application
   * @return the offer as stored
   */
  @Operation(summary = "Accept an offer",
      description = "Refused once the offer has expired: an offer past its date is expired "
          + "whether or not anything has swept it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionOfferResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/applications/{publicId}/offers/acceptance",
      produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionOfferResponse acceptOffer(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Records that the applicant turned the place down.
   *
   * @param publicId the application
   * @param request  why, where they said
   * @return the offer as stored
   */
  @Operation(summary = "Decline an offer",
      description = "Closes the application as withdrawn and frees the seat.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AdmissionOfferResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/applications/{publicId}/offers/decline",
      consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  AdmissionOfferResponse declineOffer(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @RequestBody(required = false) OfferDeclineRequest request);

  // ---- Enrolment ------------------------------------------------------------

  /**
   * Turns an accepted offer into a student.
   *
   * @param publicId the application
   * @param request  how they are coming in
   * @return the student as stored
   */
  @Operation(summary = "Enrol an accepted applicant",
      description = "The only call in this product that creates a student. One transaction: the "
          + "student, their first term, the first line of their status history, the person in "
          + "campus-core, the seat taken in the intake and the application marked enrolled. "
          + "Refused unless an offer has been accepted, and refused twice for an application "
          + "already enrolled.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_ADMISSION_WRITE})},
      tags = {"Admissions"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = StudentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "/applications/{publicId}/enrolment",
      produces = MediaType.APPLICATION_JSON_VALUE)
  StudentResponse enrol(
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @RequestBody(required = false) EnrolmentRequest request);
}
