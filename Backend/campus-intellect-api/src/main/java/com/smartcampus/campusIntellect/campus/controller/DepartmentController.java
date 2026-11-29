package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_DEPARTMENT_WRITE;

import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadCandidateResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for {@code DEPARTMENT}, the units programmes, staff and students hang off.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute or
 * an institution, so there is nothing to edit in order to read or write another one's data.
 */
@ResponseBody
@Tag(name = "Department", description = "Rest APIs for the departments of the caller's institute")
public interface DepartmentController {

  /**
   * Lists departments of the caller's institute.
   *
   * @param request the filters, sorting and page, as query parameters
   * @return one page of departments
   */
  @Operation(summary = "Search departments",
      description = "Returns one page of the caller's own departments, narrowed by a FIQL filter - "
          + "status==ACTIVE, name==*science*;status==ACTIVE, establishedYear=ge=1990,code=in=(CSE,ECE). "
          + "Retired departments are never included, and no filter may name the institute: that comes "
          + "from the signed-in user. A field the list does not offer is a 400 naming the field.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department"})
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
  PagedResponse<DepartmentResponse> search(@Valid @ModelAttribute FiqlSearchRequest request);

  /**
   * Counts departments matching the filters.
   *
   * @param request the filters, as query parameters; paging and sorting are ignored
   * @return the number matching
   */
  @Operation(summary = "Count departments",
      description = "Returns how many of the caller's departments match the same FIQL filter, without "
          + "fetching them. Intended for dashboard tiles and pagers.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = Long.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long count(@Valid @ModelAttribute FiqlSearchRequest request);

  /**
   * One department of the caller's institute.
   *
   * @param publicId the identifier a list response carries
   * @return the department
   */
  @Operation(summary = "Fetch a department by its public id",
      description = "Returns one department of the caller's own institute, with the name of the "
          + "department above it when there is one.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentResponse findById(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Creates a department at the caller's own institute.
   *
   * @param request the details
   * @return the department as stored, carrying its new public identifier
   */
  @Operation(summary = "Create a department",
      description = "Files a new department under the signed-in person's institute and institution, "
          + "both taken from the access token rather than the payload. code is unique per institute.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentResponse create(@Valid @RequestBody DepartmentRequest request);

  /**
   * Updates a department of the caller's institute.
   *
   * @param publicId the department to change
   * @param request  the new details
   * @return the department as stored
   */
  @Operation(summary = "Update a department",
      description = "Changes one department of the caller's own institute. The institute and the "
          + "institution are not editable: a department does not move, because its programmes, staff "
          + "and students would move with it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentResponse update(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody DepartmentRequest request);

  /**
   * Retires a department of the caller's institute.
   *
   * @param publicId the department to retire
   */
  @Operation(summary = "Retire a department",
      description = "Marks the department as deleted. The row stays: programmes, staff and students "
          + "point at it and those references have to keep resolving. It stops appearing in lists.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "204", description = APIConstants.RESP_NO_CONTENT),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @DeleteMapping(path = "/{publicId}")
  void deleteById(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Who heads a department.
   *
   * @param publicId the department
   * @return the holder, or an answer saying the post is vacant
   */
  @Operation(summary = "Fetch the head of a department",
      description = "Who holds the post and since when. A vacant post is an answer rather than a "
          + "404: a department between heads is an ordinary state, and the screen says so instead "
          + "of showing the last holder for ever.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentHeadResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/head", produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentHeadResponse head(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * The staff who may be appointed to head it.
   *
   * @param publicId the department
   * @return the eligible staff, which may be empty
   */
  @Operation(summary = "List the candidates to head a department",
      description = "The rule made visible: active, permanent, teaching staff of this same "
          + "department. A screen offering everybody and refusing four of them on save teaches "
          + "administrators to guess; this is the set that will be accepted.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = DepartmentHeadCandidateResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}/head/candidates", produces = MediaType.APPLICATION_JSON_VALUE)
  List<DepartmentHeadCandidateResponse> headCandidates(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Appoints somebody head of a department.
   *
   * @param publicId the department
   * @param request  who, and from when
   * @return the post as it now stands
   */
  @Operation(summary = "Appoint the head of a department",
      description = "Records an appointment: the outgoing head's term is closed the day before "
          + "the new one begins, the new one is opened, and the department's own column is "
          + "brought in line - one transaction, so the history and the current answer cannot "
          + "disagree. Refused, naming the rule, for anybody who is not active, permanent, "
          + "teaching and of this department.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentHeadResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}/head", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentHeadResponse appointHead(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody DepartmentHeadRequest request);

  /**
   * Leaves the post vacant.
   *
   * @param publicId the department
   * @return the post, now vacant
   */
  @Operation(summary = "Vacate the head of a department",
      description = "Closes the current appointment today and appoints nobody. The history keeps "
          + "who held the post and until when.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = DepartmentHeadResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @DeleteMapping(path = "/{publicId}/head", produces = MediaType.APPLICATION_JSON_VALUE)
  DepartmentHeadResponse vacateHead(
      @Parameter(description = "Public identifier of the department", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * A code this institute does not use yet, for a department about to be created.
   *
   * @param name what the department will be called
   * @return the proposed code
   */
  @Operation(summary = "Suggest a department code",
      description = "Builds a code from the institution and the name - DIT-CSE-01 - and counts up "
          + "until one this institute does not already use is found. Retired departments do not "
          + "block a code: the database releases it on retirement and so does this. Nothing is "
          + "reserved; the code is free when proposed, and the duplicate check on save is final.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_DEPARTMENT_WRITE})},
      tags = {"Department"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CodeSuggestionResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = "Every candidate for that name is taken."),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/code-suggestion", produces = MediaType.APPLICATION_JSON_VALUE)
  CodeSuggestionResponse suggestCode(
      @Parameter(description = "What the department will be called", example = "Computer Science")
      @RequestParam(name = "name") String name);
}
