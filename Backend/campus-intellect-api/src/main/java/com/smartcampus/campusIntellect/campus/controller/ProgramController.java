package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_PROGRAM_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_PROGRAM_WRITE;

import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRequest;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramSearchRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for the programmes of study the caller's institute runs.
 *
 * <p>Read-only: these records are created by flows that are not yet rebuilt. What is here is
 * what a department's page and the directories need.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token. No path, query parameter or body field names an institute.
 */
@ResponseBody
@Tag(name = "Programme", description = "Rest APIs for the programmes of study the caller's institute runs")
public interface ProgramController {

  /**
   * Lists programmes of the caller's institute.
   *
   * @param request the filters, sorting and page, as query parameters
   * @return one page of programmes
   */
  @Operation(summary = "Search programmes",
      description = "Returns one page of the caller's own programmes. Filter by departmentPublicId for the programmes of one department.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_READ_SEARCH})},
      tags = {"Programme"})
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
  PagedResponse<ProgramResponse> search(@Valid @ModelAttribute ProgramSearchRequest request);

  /**
   * Counts the programmes matching the filters.
   *
   * @param request the filters, as query parameters; paging and sorting are ignored
   * @return the number matching
   */
  @Operation(summary = "Count programmes",
      description = "Returns how many match, without fetching them. Intended for dashboard tiles.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_READ_SEARCH})},
      tags = {"Programme"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = Long.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/count", produces = MediaType.APPLICATION_JSON_VALUE)
  long count(@Valid @ModelAttribute ProgramSearchRequest request);

  /**
   * Reads one programme of the caller's institute.
   *
   * @param publicId the identifier a list response carries
   * @return the record
   */
  @Operation(summary = "Fetch by public id",
      description = "Returns one programme of the caller's own institute.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_READ_SEARCH})},
      tags = {"Programme"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ProgramResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  ProgramResponse findById(
      @Parameter(description = "Public identifier", example = "01JDE7Q9S0K6K8YQ2T3V4W5X6Y")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * Opens a programme in a department.
   *
   * @param request what the caller sent
   * @return the programme as stored
   */
  @Operation(summary = "Create a programme",
      description = "A programme is what students are admitted to: a degree in a college, a "
          + "class in a school, a trade in a polytechnic, a course in a coaching institute. "
          + "The level says which, and the academic pattern says how its year is divided, so "
          + "one model serves every kind of institution. The terms in a year are worked out "
          + "from the pattern when they are not given.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Program"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ProgramResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  ProgramResponse create(@Valid @RequestBody ProgramRequest request);

  /**
   * Edits a programme.
   *
   * @param publicId the programme
   * @param request  what the caller sent
   * @return the programme as stored
   */
  @Operation(summary = "Update a programme",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Program"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = ProgramResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  ProgramResponse update(
      @Parameter(description = "Public identifier of the programme")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody ProgramRequest request);

  /**
   * Retires a programme.
   *
   * @param publicId the programme
   */
  @Operation(summary = "Retire a programme",
      description = "Soft, like a department: the students who took it and the results against "
          + "it still point here. The code is released for whatever replaces it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Program"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "204", description = APIConstants.RESP_NO_CONTENT),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @DeleteMapping(path = "/{publicId}")
  void retire(
      @Parameter(description = "Public identifier of the programme")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);
}
