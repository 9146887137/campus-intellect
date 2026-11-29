package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_AI_SUGGEST;

import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDraftRequest;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for what an assistant can suggest about a department.
 *
 * <p>A controller of its own, apart from the department's own API and from its analytics,
 * because these answers are of a different kind: they are proposals, they depend on a service
 * that may be switched off, and they can fail without anything being wrong. A screen can lose
 * these and still work.
 *
 * <p>POST rather than GET: each call runs a model, costs money, and is not safe to retry
 * automatically or cache. Nothing is written to the database by any of them.
 *
 * <p>Under the collection, not under one department: a description is asked for while a
 * department is being created, when there is no id to hang the call on.
 */
@ResponseBody
@Tag(name = "Department assistant",
     description = "Suggestions about one department, generated from its own records")
public interface DepartmentAiController {

  /**
   * Proposes a description for a department.
   *
   * @param publicId the department
   * @return the proposed text, for the form to show
   */
  @Operation(summary = "Suggest a description",
      description = "Writes a short description from what the form currently holds - the name, and "
          + "the code, status, parent and year where they are filled in. Takes the draft rather than "
          + "a saved record, so it works while a department is being created and reflects the name "
          + "somebody has just typed. Nothing is saved: the text is for them to read, edit and accept.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_AI_SUGGEST})},
      tags = {"Department assistant"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = AiSuggestionResponse.class))),
      @ApiResponse(responseCode = "400", description = APIConstants.RESP_BAD_REQUEST),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_AI_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @PostMapping(path = "/description", consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  AiSuggestionResponse describe(@Valid @RequestBody DepartmentDraftRequest draft);
}
