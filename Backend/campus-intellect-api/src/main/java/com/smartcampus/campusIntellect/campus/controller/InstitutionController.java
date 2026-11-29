package com.smartcampus.campusIntellect.campus.controller;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_INSTITUTION_READ_SEARCH;

import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Rest APIs for {@code INSTITUTION}, the colleges and schools of the caller's institute.
 *
 * <p>Read-only. The rows are issued by the identity registry and synced in, and nothing is filed
 * under an institution by naming it in a payload - the service settles that from the signed-in
 * user. This exists so a screen can show which institution it is working in.
 */
@ResponseBody
@Tag(name = "Institution", description = "Read-only APIs for the caller's own institutions")
public interface InstitutionController {

  /**
   * The caller's active institutions, by name.
   *
   * @return the active institutions of the caller's institute
   */
  @Operation(summary = "List the caller's institutions",
      description = "Returns the active institutions of the signed-in person's own institute, ordered "
          + "by name. Not paged: an institute runs a handful at most.",
      security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
          scopes = {CAMPUSINTELLECT_INSTITUTION_READ_SEARCH})},
      tags = {"Institution"})
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
          content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
              schema = @Schema(implementation = InstitutionResponse.class))),
      @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
      @ApiResponse(responseCode = "503", description = APIConstants.RESP_CORE_UNAVAILABLE),
      @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
  @ResponseStatus(HttpStatus.OK)
  @GetMapping(path = "", produces = MediaType.APPLICATION_JSON_VALUE)
  List<InstitutionResponse> findAll();
}
