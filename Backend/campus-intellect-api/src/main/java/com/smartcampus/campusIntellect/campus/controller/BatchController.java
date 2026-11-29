package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_PROGRAM_READ_SEARCH;
import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_PROGRAM_WRITE;

import com.smartcampus.campusIntellect.campus.dto.BatchRequest;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

/**
 * Rest APIs for the intake groups a programme takes.
 *
 * <p>A batch is the year group students join together, and both ways into the product - an
 * offer and a direct entry - have to name one. A programme with no batch cannot be admitted
 * into, which makes this the step between opening a programme and taking students.
 *
 * <p>Every operation works inside the signed-in person's own institute, which campus-core
 * resolves from the access token.
 */
@ResponseBody
@RequestMapping("/campus/batches")
@Tag(name = "Batch", description = "Rest APIs for the intake groups a programme takes")
public interface BatchController {

  /**
   * The batches of this institute.
   *
   * @param programPublicId narrow to one programme
   * @param activeOnly      only the ones still running
   * @return the batches, newest intake first
   */
  @Operation(summary = "List batches",
      description = "Newest intake first, with how many students are in each and how many "
          + "places are left - both counted from the students rather than stored.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_READ_SEARCH})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              array = @ArraySchema(schema = @Schema(implementation = BatchResponse.class)))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "", produces = MediaType.APPLICATION_JSON_VALUE)
  List<BatchResponse> search(
      @Parameter(description = "Public identifier of a programme")
      @RequestParam(name = "programPublicId", required = false) String programPublicId,
      @Parameter(description = "Only the batches still running")
      @RequestParam(name = "activeOnly", required = false, defaultValue = "false") boolean activeOnly);

  /**
   * One batch.
   *
   * @param publicId the batch
   * @return the batch
   */
  @Operation(summary = "Fetch a batch",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_READ_SEARCH})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = BatchResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  BatchResponse findById(
      @Parameter(description = "Public identifier of the batch")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);

  /**
   * A code this institution does not use yet.
   *
   * @param programPublicId the programme the batch will take
   * @return the proposed code
   */
  @Operation(summary = "Suggest a batch code",
      description = "Built from the programme's code and the year being admitted - BTECH-CSE-2026 "
          + "- and counted up until one this institution does not use is found.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = CodeSuggestionResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "/code-suggestion", produces = MediaType.APPLICATION_JSON_VALUE)
  CodeSuggestionResponse suggestCode(
      @Parameter(description = "Public identifier of the programme")
      @RequestParam(name = "programPublicId") String programPublicId);

  /**
   * Opens an intake group.
   *
   * @param request what the caller sent
   * @return the batch as stored
   */
  @Operation(summary = "Open a batch",
      description = "Admitted into the academic year the institution is currently on. A "
          + "programme needs one of these before anybody can be admitted to it.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "201", description = APIConstants.RESP_CREATED,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = BatchResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.CREATED)
  @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  BatchResponse create(@Valid @RequestBody BatchRequest request);

  /**
   * Edits a batch.
   *
   * @param publicId the batch
   * @param request  what the caller sent
   * @return the batch as stored
   */
  @Operation(summary = "Update a batch",
      description = "The programme cannot be changed here: moving a batch would move every "
          + "student in it, which is a transfer rather than an edit.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = BatchResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "409", description = APIConstants.RESP_CONFLICT),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PutMapping(path = "/{publicId}", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  BatchResponse update(
      @Parameter(description = "Public identifier of the batch")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId,
      @Valid @RequestBody BatchRequest request);

  /**
   * Marks a batch finished.
   *
   * @param publicId the batch
   * @return the batch as stored
   */
  @Operation(summary = "Complete a batch",
      description = "Not a delete: the students who were in it and their records point here. "
          + "A completed batch is no longer offered when somebody is admitted.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_PROGRAM_WRITE})},
      tags = {"Batch"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = BatchResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "404", description = APIConstants.RESP_NOT_FOUND),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @DeleteMapping(path = "/{publicId}", produces = MediaType.APPLICATION_JSON_VALUE)
  BatchResponse complete(
      @Parameter(description = "Public identifier of the batch")
      @PathVariable(APIConstants.PUBLIC_ID) String publicId);
}
