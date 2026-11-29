package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.model.Institution;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns {@link Institution} rows into responses.
 *
 * <p>A component rather than a static helper so it can be injected, and so a later change - a
 * logo URL, say, which has to be built from a file id - has somewhere to go that is already
 * wired up.
 */
@Component("campusInstitutionMapper")
public class InstitutionMapper {

    /**
     * One institution as the API returns it.
     *
     * @param institution the row
     * @return the response
     */
    public InstitutionResponse toResponse(Institution institution) {
        InstitutionResponse response = new InstitutionResponse();
        response.setId(institution.getId());
        response.setPublicId(institution.getPublicId());
        response.setCode(institution.getCode());
        response.setName(institution.getName());
        response.setShortName(institution.getShortName());
        response.setStatus(institution.getStatus());
        return response;
    }

    /**
     * A list of institutions, in the order given.
     *
     * @param institutions the rows
     * @return the responses
     */
    public List<InstitutionResponse> toResponses(List<Institution> institutions) {
        return institutions.stream().map(this::toResponse).toList();
    }
}
