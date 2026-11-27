package com.smartcampus.campusIntellect.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.CreateStudentGroupRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentGroupResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/student-group")
public interface StudentGroupController {

    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<StudentGroupResponseDto>> createGroup(
        @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateStudentGroupRequest request
    );

    @GetMapping(path = "/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByInstitutionId(
        @PathVariable @NotNull(message = "Institution ID is required") Long institutionId
    );

    @GetMapping(path = "/department/{departmentId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByDepartmentId(
        @PathVariable @NotNull(message = "Department ID is required") Long departmentId
    );

    @GetMapping(path = "/subject/{subjectId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllBySubjectId(
        @PathVariable @NotNull(message = "Subject ID is required") Long subjectId
    );

    @GetMapping(path = "/class/{classId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByClassId(
        @PathVariable @NotNull(message = "Class ID is required") Long classId
    );

    @GetMapping(path = "/all/{institutionId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> getAllGroups(
        @PathVariable @NotNull(message = "Institution ID is required") Long institutionId
    );

    @GetMapping(path = "/student/{studentId}")
    ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> getGroupsByStudentId(
        @PathVariable @NotNull(message = "Student ID is required") Long studentId
    );

    @GetMapping(path = "/{id}")
    ResponseEntity<ResponseDto<StudentGroupResponseDto>> getById(
        @PathVariable @NotNull(message = "Group ID is required") Long id
    );

    @PutMapping(path = "/update/{id}")
    ResponseEntity<ResponseDto<StudentGroupResponseDto>> updateGroup(
        @PathVariable @NotNull(message = "Group ID is required") Long id,
        @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateStudentGroupRequest request
    );

    @DeleteMapping(path = "/delete/{id}")
    ResponseEntity<ResponseDto<Void>> deleteGroup(
        @PathVariable @NotNull(message = "Group ID is required") Long id
    );

    @PostMapping(path = "/leave/{groupId}/student/{studentId}")
    ResponseEntity<ResponseDto<Void>> leaveGroup(
        @PathVariable @NotNull(message = "Group ID is required") Long groupId,
        @PathVariable @NotNull(message = "Student ID is required") Long studentId
    );

    @GetMapping(path = "/students/{institutionId}")
    ResponseEntity<ResponseDto<List<com.smartcampus.campusIntellect.dto.StudentResponseDto>>> getAllStudents(
        @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId
    );
}
