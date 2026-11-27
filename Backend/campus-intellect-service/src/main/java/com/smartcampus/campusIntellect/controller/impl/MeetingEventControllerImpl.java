package com.smartcampus.campusIntellect.controller.impl;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.MeetingEventController;
import com.smartcampus.campusIntellect.dto.MeetingEventRequestDto;
import com.smartcampus.campusIntellect.dto.MeetingEventResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.MeetingEventService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;

@RestController("meetingEventController")
@RequestMapping("/meeting-event")
public class MeetingEventControllerImpl implements MeetingEventController {

    @Autowired
    private MeetingEventService meetingEventService;

    @Override
    public ResponseEntity<ResponseDto<MeetingEventResponseDto>> create(@RequestBody @Valid MeetingEventRequestDto request) {
        try {
            MeetingEventResponseDto response = meetingEventService.create(request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Meeting event created successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<MeetingEventResponseDto>> update(
            @PathVariable @NotNull Long id,
            @RequestBody @Valid MeetingEventRequestDto request) {
        try {
            MeetingEventResponseDto response = meetingEventService.update(id, request);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Meeting event updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<MeetingEventResponseDto>> getById(@PathVariable @NotNull Long id) {
        try {
            MeetingEventResponseDto response = meetingEventService.getById(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Meeting event retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<MeetingEventResponseDto>>> getAllByInstitution(
            @PathVariable @NotNull Long institutionId) {
        try {
            List<MeetingEventResponseDto> events = meetingEventService.getAllByInstitutionId(institutionId);
            return ResponseEntity.ok(new ResponseDto<>(events, HttpStatus.OK.value(), "Events retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<List<MeetingEventResponseDto>>> getByDateRange(
            @RequestParam @NotNull Long institutionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        try {
            List<MeetingEventResponseDto> events = meetingEventService.getByDateRange(institutionId, startDate, endDate);
            return ResponseEntity.ok(new ResponseDto<>(events, HttpStatus.OK.value(), "Events retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<MeetingEventResponseDto>> publish(@PathVariable @NotNull Long id) {
        try {
            MeetingEventResponseDto response = meetingEventService.publish(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Event published successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<MeetingEventResponseDto>> cancel(@PathVariable @NotNull Long id) {
        try {
            MeetingEventResponseDto response = meetingEventService.cancel(id);
            return ResponseEntity.ok(new ResponseDto<>(response, HttpStatus.OK.value(), "Event cancelled successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> delete(@PathVariable @NotNull Long id) {
        try {
            meetingEventService.delete(id);
            return ResponseEntity.ok(new ResponseDto<>(null, HttpStatus.OK.value(), "Event deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseDto<>(null, HttpStatus.BAD_REQUEST.value(), e.getMessage()));
        }
    }
}
