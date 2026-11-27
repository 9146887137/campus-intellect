package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.StudentGroupController;
import com.smartcampus.campusIntellect.dto.CreateStudentGroupRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentGroupResponseDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;
import com.smartcampus.campusIntellect.service.StudentGroupService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("studentGroupController")
public class StudentGroupControllerImpl implements StudentGroupController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentGroupControllerImpl.class);

    @Autowired
    private StudentGroupService studentGroupService;

    @Override
    public ResponseEntity<ResponseDto<StudentGroupResponseDto>> createGroup(
            @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateStudentGroupRequest request) {
        log.info("Inside @class StudentGroupControllerImpl @method: createGroup");
        try {
            StudentGroupResponseDto response = studentGroupService.createGroup(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student group created successfully"));
        } catch (Exception e) {
            log.error("Error creating student group: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByInstitutionId(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class StudentGroupControllerImpl @method: findAllByInstitutionId");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.findAllByInstitutionId(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByDepartmentId(
            @PathVariable @NotNull(message = "Department ID is required") Long departmentId) {
        log.info("Inside @class StudentGroupControllerImpl @method: findAllByDepartmentId");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.findAllByDepartmentId(departmentId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllBySubjectId(
            @PathVariable @NotNull(message = "Subject ID is required") Long subjectId) {
        log.info("Inside @class StudentGroupControllerImpl @method: findAllBySubjectId");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.findAllBySubjectId(subjectId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> findAllByClassId(
            @PathVariable @NotNull(message = "Class ID is required") Long classId) {
        log.info("Inside @class StudentGroupControllerImpl @method: findAllByClassId");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.findAllByClassId(classId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> getAllGroups(
            @PathVariable @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class StudentGroupControllerImpl @method: getAllGroups");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.getAllGroups(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentGroupResponseDto>>> getGroupsByStudentId(
            @PathVariable @NotNull(message = "Student ID is required") Long studentId) {
        log.info("Inside @class StudentGroupControllerImpl @method: getGroupsByStudentId");
        try {
            List<StudentGroupResponseDto> groups = studentGroupService.getGroupsByStudentId(studentId);
            return ResponseEntity.ok(new ResponseDto<>(groups, HttpStatus.OK.value(), "Student groups retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student groups: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentGroupResponseDto>> getById(
            @PathVariable @NotNull(message = "Group ID is required") Long id) {
        log.info("Inside @class StudentGroupControllerImpl @method: getById");
        try {
            StudentGroupResponseDto group = studentGroupService.getById(id);
            return ResponseEntity.ok(new ResponseDto<>(group, HttpStatus.OK.value(), "Student group retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student group: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentGroupResponseDto>> updateGroup(
            @PathVariable @NotNull(message = "Group ID is required") Long id,
            @RequestBody @Valid @NotNull(message = "Request cannot be null") CreateStudentGroupRequest request) {
        log.info("Inside @class StudentGroupControllerImpl @method: updateGroup");
        try {
            StudentGroupResponseDto group = studentGroupService.updateGroup(id, request);
            return ResponseEntity.ok(new ResponseDto<>(group, HttpStatus.OK.value(), "Student group updated successfully"));
        } catch (Exception e) {
            log.error("Error updating student group: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> deleteGroup(
            @PathVariable @NotNull(message = "Group ID is required") Long id) {
        log.info("Inside @class StudentGroupControllerImpl @method: deleteGroup");
        try {
            studentGroupService.deleteGroup(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Student group deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting student group: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> leaveGroup(
            @PathVariable @NotNull(message = "Group ID is required") Long groupId,
            @PathVariable @NotNull(message = "Student ID is required") Long studentId) {
        log.info("Inside @class StudentGroupControllerImpl @method: leaveGroup");
        try {
            studentGroupService.leaveGroup(groupId, studentId);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Left student group successfully"));
        } catch (Exception e) {
            log.error("Error leaving student group: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> getAllStudents(
            @PathVariable("institutionId") @NotNull(message = "Institution ID is required") Long institutionId) {
        log.info("Inside @class StudentGroupControllerImpl @method: getAllStudents");
        try {
            List<StudentResponseDto> students = studentGroupService.getAllStudents(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(students, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
