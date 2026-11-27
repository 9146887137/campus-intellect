package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestBody;


import com.smartcampus.campusIntellect.controller.DepartmentController;
import com.smartcampus.campusIntellect.dto.AssignTeacherToDepartmentRequest;
import com.smartcampus.campusIntellect.dto.DepartmentUpdateWrapper;
import com.smartcampus.campusIntellect.dto.GenerateDepartmentCodeRequest;
import com.smartcampus.campusIntellect.dto.CreateDepartmentRequestDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.service.DepartmentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;


@RestController("departmentController")
// @Slf4j
public class DepartmentControllerImpl implements DepartmentController{

    private final static String INSIDE_CLASS_METHOD="Inside @class DepartmentControllerImpl @method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DepartmentControllerImpl.class);

    

    @Autowired
    private DepartmentService departmentService;

    @Override
    public ResponseEntity<ResponseDto<Department>> create(@RequestBody Department department) {
        log.info(INSIDE_CLASS_METHOD,"create");
        Department dbDepartment=departmentService.create(department);
        ResponseDto<Department> responseDto = new ResponseDto<>(dbDepartment, 200, "Department created successfully");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<String>> importDepartmenst(MultipartFile file,String uniqueId){
        log.info(INSIDE_CLASS_METHOD,"importDepartmenst");
        String response=departmentService.importDepartments(file, uniqueId);
        ResponseDto<String> responseDto = new ResponseDto<>(response, 200, "Department imported successfully");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<byte[]> exportDepartments(String uniqueId) {
        log.info(INSIDE_CLASS_METHOD, "exportDepartments");
        byte[] excelBytes=departmentService.exportDepartment(uniqueId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
            ContentDisposition.builder("attachment")
                .filename("departments("+uniqueId+").xlsx")
                .build()
        );
        return ResponseEntity.ok()
                .headers(headers)
                .body(excelBytes);
    }

    @Override
    public ResponseEntity<ResponseDto<List<Department>>> findAllByInstituteUniqueId(@PathVariable("uniqueId") String uniqueId) {
       log.info(INSIDE_CLASS_METHOD,"findAllByInstituteUniqueId");
       List<Department> departments=departmentService.findAllDepartmentsByInstitute(uniqueId);
       ResponseDto<List<Department>> responseDto = new ResponseDto<>(departments, 200, "success");
       return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<Department>>> findAllByInstitutionId(@PathVariable("institutionId") Long institutionId) {
       log.info(INSIDE_CLASS_METHOD,"findAllByInstitutionId");
       List<Department> departments = departmentService.findAllByInstitutionId(institutionId);
       
       for (Department dept : departments) {
           dept.setInstitution(null);
           dept.setHod(null);
           dept.setTeachers(null);
           dept.setClasses(null);
           if (dept.getCreator() != null) {
               dept.setCreator(null);
           }
           if (dept.getLastModifier() != null) {
               dept.setLastModifier(null);
           }
       }
       
       ResponseDto<List<Department>> responseDto = new ResponseDto<>(departments, 200, "Departments retrieved successfully");
       return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<Department>> findByUniqueId(@PathVariable("uniqueId") String uniqueId) {
        log.info(INSIDE_CLASS_METHOD, "findByUniqueId");
        Department department = departmentService.findByUniqueId(uniqueId);
        ResponseDto<Department> responseDto = new ResponseDto<>(department, 200, "success");
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<Department>> update(@RequestBody DepartmentUpdateWrapper wrapper) {
        log.info(INSIDE_CLASS_METHOD, "update");
        Department updatedDepartment = departmentService.update(wrapper);
        ResponseDto<Department> responseDto = new ResponseDto<>(updatedDepartment, 200, "Department updated successfully");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<Department>> assignTeachersToDepartment(
            @RequestBody @Valid @NotNull AssignTeacherToDepartmentRequest request) {
        log.info(INSIDE_CLASS_METHOD, "assignTeachersToDepartment");
        Department department = departmentService.assignTeachersToDepartment(
            request.getDepartmentId(), request.getTeacherIds(), request.getHodId());
        ResponseDto<Department> responseDto = new ResponseDto<>(department, 200, "Teachers assigned to department successfully");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<List<Teacher>>> getDepartmentTeachers(
            @PathVariable("departmentId") @NotNull Long departmentId) {
        log.info(INSIDE_CLASS_METHOD, "getDepartmentTeachers");
        List<Teacher> teachers = departmentService.getDepartmentTeachers(departmentId);
        ResponseDto<List<Teacher>> responseDto = new ResponseDto<>(teachers, 200, "Department teachers retrieved successfully");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<String>> generateDepartmentCode(
            @RequestBody @Valid @NotNull GenerateDepartmentCodeRequest request) {
        log.info(INSIDE_CLASS_METHOD, "generateDepartmentCode");
        String departmentCode = departmentService.generateDepartmentCode(request.getDepartmentName(), request.getInstitutionId());
        ResponseDto<String> responseDto = new ResponseDto<>(departmentCode, 200, "Department code generated successfully");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<Department>> createWithDetails(
            @RequestBody @Valid @NotNull CreateDepartmentRequestDto request) {
        log.info(INSIDE_CLASS_METHOD, "createWithDetails");
        Department department = departmentService.createWithDetails(request);
        ResponseDto<Department> responseDto = new ResponseDto<>(department, 200, "Department created successfully with teachers and classes");
        return ResponseEntity.ok(responseDto);
    }
    
    @Override
    public ResponseEntity<ResponseDto<Void>> deleteDepartmentByUniqueId(@PathVariable("uniqueId") @NotNull String uniqueId) {
        log.info(INSIDE_CLASS_METHOD, "deleteDepartmentByUniqueId");
        try {
            departmentService.deleteDepartmentByUniqueId(uniqueId);
            ResponseDto<Void> responseDto = new ResponseDto<>(null, HttpStatus.OK.value(), "Department deleted successfully");
            return ResponseEntity.ok(responseDto);
        } catch (Exception e) {
            log.error("Error deleting department with uniqueId {}: {}", uniqueId, e.getMessage());
            ResponseDto<Void> responseDto = new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(responseDto);
        }
    }
}
