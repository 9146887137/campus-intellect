package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.SubjectController;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.dto.SubjectRequestDto;
import com.smartcampus.campusIntellect.dto.SubjectResponseDto;
import com.smartcampus.campusIntellect.service.SubjectService;

@RestController
public class SubjectControllerImpl implements SubjectController {

    @Autowired
    private SubjectService subjectService;

    @Override
    public ResponseEntity<ResponseDto<SubjectResponseDto>> create(SubjectRequestDto request) {
        SubjectResponseDto response = subjectService.create(request);
        ResponseDto<SubjectResponseDto> responseDto = new ResponseDto<>(
            response, 
            HttpStatus.CREATED.value(), 
            "Subject created successfully"
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<SubjectResponseDto>> update(Long id, SubjectRequestDto request) {
        SubjectResponseDto response = subjectService.update(id, request);
        ResponseDto<SubjectResponseDto> responseDto = new ResponseDto<>(
            response, 
            HttpStatus.OK.value(), 
            "Subject updated successfully"
        );
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<SubjectResponseDto>> findById(Long id) {
        SubjectResponseDto response = subjectService.findById(id);
        ResponseDto<SubjectResponseDto> responseDto = new ResponseDto<>(
            response, 
            HttpStatus.OK.value(), 
            "Subject retrieved successfully"
        );
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<List<SubjectResponseDto>>> findAllByClassId(Long classId) {
        List<SubjectResponseDto> response = subjectService.findAllByClassId(classId);
        ResponseDto<List<SubjectResponseDto>> responseDto = new ResponseDto<>(
            response, 
            HttpStatus.OK.value(), 
            "Subjects retrieved successfully"
        );
        return ResponseEntity.ok(responseDto);
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> delete(Long id) {
        subjectService.delete(id);
        ResponseDto<Void> responseDto = new ResponseDto<>(
            null, 
            HttpStatus.OK.value(), 
            "Subject deleted successfully"
        );
        return ResponseEntity.ok(responseDto);
    }
}
