package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.model.Student;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns {@link Student} rows into responses. */
@Component("campusStudentMapper")
public class StudentMapper {

    /**
     * One student as the API returns them.
     *
     * @param student the row
     * @param program the programme they are on, or null when it was not loaded
     * @return the response
     */
    public StudentResponse toResponse(Student student, ProgramRef program) {
        StudentResponse response = new StudentResponse();
        response.setPublicId(student.getPublicId());
        response.setUserId(student.getUserId());
        /* ADMISSION_NUMBER holds this product's code, and ENROLLMENT_NUMBER the
           institution's own registration number: both are unique per institution in the
           schema, which is what each of them needs. */
        response.setStudentCode(student.getAdmissionNumber());
        response.setRegistrationNumber(student.getEnrollmentNumber());
        response.setRollNumber(student.getRollNumber());
        response.setProgramPublicId(program == null ? null : program.publicId());
        response.setProgramName(program == null ? null : program.name());
        response.setDepartmentPublicId(program == null ? null : program.departmentPublicId());
        response.setDepartmentName(program == null ? null : program.departmentName());
        response.setCurrentYearOfStudy(student.getCurrentYearOfStudy());
        response.setAdmissionDate(student.getAdmissionDate());
        response.setStatus(student.getStatus());
        response.setAdmissionType(student.getAdmissionType());
        response.setHosteller(student.getHosteller());
        response.setUsesTransport(student.getUsesTransport());
        response.setPanNumber(student.getPanNumber());
        response.setPersonalEmail(student.getPersonalEmail());
        response.setPersonalPhone(student.getPersonalPhone());
        response.setAadhaarLastFour(lastFour(student.getAadhaarNumber()));
        response.setRowVersion(student.getRowVersion());
        return response;
    }

    /**
     * The last four digits of an Aadhaar number, which is all this API returns of it.
     *
     * <p>Enough to tell two records apart in front of the person; not enough to be used as an
     * identity document by anything that reads this response.
     */
    private String lastFour(String aadhaar) {
        if (aadhaar == null || aadhaar.length() < 4) {
            return null;
        }
        return aadhaar.substring(aadhaar.length() - 4);
    }

    /**
     * A page of students, in the order given.
     *
     * @param students the rows
     * @param programs the programmes on the page, keyed by database id
     * @return the responses, in the same order
     */
    public List<StudentResponse> toResponses(List<Student> students, Map<Long, ProgramRef> programs) {
        List<StudentResponse> responses = new ArrayList<>(students.size());
        for (Student student : students) {
            responses.add(toResponse(student, programs.get(student.getProgramId())));
        }
        return responses;
    }
}
