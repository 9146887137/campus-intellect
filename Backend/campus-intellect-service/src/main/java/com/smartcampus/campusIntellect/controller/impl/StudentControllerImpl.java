package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.StudentController;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.StudentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;
import com.smartcampus.campusIntellect.service.StudentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController("studentController")
public class StudentControllerImpl implements StudentController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentControllerImpl.class);

    @Autowired
    private StudentService studentService;

    @Override
    public ResponseEntity<ResponseDto<StudentResponseDto>> create(@Valid @NotNull StudentRequestDto request) {
        log.info("Inside @class StudentControllerImpl @method: create");
        try {
            StudentResponseDto response = studentService.create(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student created successfully"));
        } catch (Exception e) {
            log.error("Error creating student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentResponseDto>> update(@PathVariable("id") @NotNull Long id, @Valid @NotNull StudentRequestDto request) {
        log.info("Inside @class StudentControllerImpl @method: update");
        try {
            StudentResponseDto response = studentService.update(id, request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student updated successfully"));
        } catch (Exception e) {
            log.error("Error updating student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentResponseDto>> findById(@PathVariable("id") @NotNull Long id) {
        log.info("Inside @class StudentControllerImpl @method: findById");
        try {
            StudentResponseDto response = studentService.findById(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentResponseDto>> findCurrentStudent() {
        log.info("Inside @class StudentControllerImpl @method: findCurrentStudent");
        try {
            StudentResponseDto response = studentService.findCurrentStudent();
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student profile retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving current student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<StudentResponseDto>> findByUniqueId(@NotNull String uniqueId) {
        log.info("Inside @class StudentControllerImpl @method: findByUniqueId");
        try {
            StudentResponseDto response = studentService.findByUniqueId(uniqueId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Student retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAll() {
        log.info("Inside @class StudentControllerImpl @method: findAll");
        try {
            List<StudentResponseDto> response = studentService.findAll();
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByInstitutionId(@PathVariable("institutionId") @NotNull Long institutionId) {
        log.info("Inside @class StudentControllerImpl @method: findAllByInstitutionId");
        try {
            List<StudentResponseDto> response = studentService.findAllByInstitutionId(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByClassId(@PathVariable("classId") @NotNull Long classId) {
        log.info("Inside @class StudentControllerImpl @method: findAllByClassId");
        try {
            List<StudentResponseDto> response = studentService.findAllByClassId(classId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> findAllByInstitutionIdAndDepartmentId(
            @PathVariable("institutionId") @NotNull Long institutionId, 
            @PathVariable("departmentId") @NotNull Long departmentId) {
        log.info("Inside @class StudentControllerImpl @method: findAllByInstitutionIdAndDepartmentId");
        try {
            List<StudentResponseDto> response = studentService.findAllByInstitutionIdAndDepartmentId(institutionId, departmentId);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error retrieving students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<StudentResponseDto>>> search(
            Map<String, Object> filter, String orderBy, int offset, int limit) {
        log.info("Inside @class StudentControllerImpl @method: search");
        try {
            List<StudentResponseDto> response = studentService.search(filter, orderBy, offset, limit);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Students retrieved successfully"));
        } catch (Exception e) {
            log.error("Error searching students: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> deleteById(@PathVariable("id") @NotNull Long id) {
        log.info("Inside @class StudentControllerImpl @method: deleteById");
        try {
            studentService.deleteById(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Student deleted successfully"));
        } catch (Exception e) {
            log.error("Error deleting student: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
