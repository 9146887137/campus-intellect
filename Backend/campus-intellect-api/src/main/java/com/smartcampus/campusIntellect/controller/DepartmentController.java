package com.smartcampus.campusIntellect.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.smartcampus.campusIntellect.dto.DepartmentUpdateWrapper;


import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.Department;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/department")
public interface DepartmentController {

    @PostMapping(path = "/create")
    ResponseEntity<ResponseDto<Department>> create(@RequestBody @NotNull(message = "department cannot be null") Department department);
    
    @PostMapping(path = "/create-with-details")
    ResponseEntity<ResponseDto<Department>> createWithDetails(@RequestBody @Valid @NotNull com.smartcampus.campusIntellect.dto.CreateDepartmentRequestDto request);

    @PostMapping(path = "/update")
    ResponseEntity<ResponseDto<Department>> update(@RequestBody @NotNull(message = "department cannot be null") DepartmentUpdateWrapper wrapper);
    

    @PostMapping(path = "/import", consumes = "multipart/form-data")
    ResponseEntity<ResponseDto<String>> importDepartmenst(@RequestParam("file") MultipartFile file, @RequestParam("uniqueId") String uniqueId);

    @GetMapping(path = "/export", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ResponseEntity<byte[]> exportDepartments(@RequestParam("uniqueId") String uniqueId);

    @GetMapping(path = "/institution/{uniqueId}")
    ResponseEntity<ResponseDto<List<Department>>> findAllByInstituteUniqueId(@PathVariable("uniqueId") String uniqueId);

    @GetMapping(path = "/institution/id/{institutionId}")
    ResponseEntity<ResponseDto<List<Department>>> findAllByInstitutionId(@PathVariable("institutionId") @NotNull Long institutionId);

    @GetMapping(path = "/uniqueId/{uniqueId}")
    ResponseEntity<ResponseDto<Department>> findByUniqueId(@PathVariable("uniqueId") String uniqueId);
    
    @PostMapping(path = "/assign-teachers")
    ResponseEntity<ResponseDto<Department>> assignTeachersToDepartment(
        @RequestBody @Valid @NotNull com.smartcampus.campusIntellect.dto.AssignTeacherToDepartmentRequest request);
    
    @GetMapping(path = "/{departmentId}/teachers")
    ResponseEntity<ResponseDto<List<com.smartcampus.campusIntellect.model.Teacher>>> getDepartmentTeachers(
        @PathVariable("departmentId") @NotNull Long departmentId);
    
    @PostMapping(path = "/generateDepartmentCode")
    ResponseEntity<ResponseDto<String>> generateDepartmentCode(
        @RequestBody @Valid @NotNull com.smartcampus.campusIntellect.dto.GenerateDepartmentCodeRequest request);
    
    @DeleteMapping(path = "/{uniqueId}")
    ResponseEntity<ResponseDto<Void>> deleteDepartmentByUniqueId(
        @PathVariable("uniqueId") @NotNull String uniqueId);
}
