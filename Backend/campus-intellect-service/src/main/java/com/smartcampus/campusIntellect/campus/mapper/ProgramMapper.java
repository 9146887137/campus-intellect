package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.model.Program;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns {@link Program} rows into responses. */
@Component("campusProgramMapper")
public class ProgramMapper {

    /**
     * One programme as the API returns it.
     *
     * @param program    the row
     * @param department the department that runs it, or null when it was not loaded
     * @return the response
     */
    public ProgramResponse toResponse(Program program, DepartmentRef department) {
        ProgramResponse response = new ProgramResponse();
        response.setPublicId(program.getPublicId());
        response.setDepartmentPublicId(department == null ? null : department.publicId());
        response.setDepartmentName(department == null ? null : department.name());
        response.setCode(program.getCode());
        response.setName(program.getName());
        response.setLevel(program.getLevel());
        response.setAcademicPattern(program.getAcademicPattern());
        response.setDurationYears(program.getDurationYears());
        response.setTermsPerYear(program.getTermsPerYear());
        response.setTotalCredits(program.getTotalCredits());
        response.setIntakeCapacity(program.getIntakeCapacity());
        response.setStatus(program.getStatus());
        return response;
    }

    /**
     * A page of programmes, in the order given.
     *
     * @param programs    the rows
     * @param departments the departments on the page, keyed by database id
     * @return the responses, in the same order
     */
    public List<ProgramResponse> toResponses(List<Program> programs, Map<Long, DepartmentRef> departments) {
        List<ProgramResponse> responses = new ArrayList<>(programs.size());
        for (Program program : programs) {
            responses.add(toResponse(program, departments.get(program.getDepartmentId())));
        }
        return responses;
    }
}
