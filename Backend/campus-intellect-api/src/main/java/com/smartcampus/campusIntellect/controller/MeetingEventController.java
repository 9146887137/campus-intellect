package com.smartcampus.campusIntellect.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.MeetingEventRequestDto;
import com.smartcampus.campusIntellect.dto.MeetingEventResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/meeting-event")
public interface MeetingEventController {

    @PostMapping("/create")
    ResponseEntity<ResponseDto<MeetingEventResponseDto>> create(@RequestBody @Valid MeetingEventRequestDto request);

    @PutMapping("/{id}")
    ResponseEntity<ResponseDto<MeetingEventResponseDto>> update(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid MeetingEventRequestDto request);

    @GetMapping("/{id}")
    ResponseEntity<ResponseDto<MeetingEventResponseDto>> getById(@PathVariable @NotNull Long id);

    @GetMapping("/institution/{institutionId}")
    ResponseEntity<ResponseDto<List<MeetingEventResponseDto>>> getAllByInstitution(
            @PathVariable @NotNull Long institutionId);

    @GetMapping("/calendar")
    ResponseEntity<ResponseDto<List<MeetingEventResponseDto>>> getByDateRange(
            @RequestParam @NotNull Long institutionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate);

    @PostMapping("/{id}/publish")
    ResponseEntity<ResponseDto<MeetingEventResponseDto>> publish(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/cancel")
    ResponseEntity<ResponseDto<MeetingEventResponseDto>> cancel(@PathVariable @NotNull Long id);

    @DeleteMapping("/{id}")
    ResponseEntity<ResponseDto<Void>> delete(@PathVariable @NotNull Long id);
}
