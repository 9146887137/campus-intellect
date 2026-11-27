package com.smartcampus.campusIntellect.service;

import java.time.LocalDate;
import java.util.List;

import com.smartcampus.campusIntellect.dto.MeetingEventRequestDto;
import com.smartcampus.campusIntellect.dto.MeetingEventResponseDto;

public interface MeetingEventService {

    MeetingEventResponseDto create(MeetingEventRequestDto request);

    MeetingEventResponseDto update(Long id, MeetingEventRequestDto request);

    MeetingEventResponseDto getById(Long id);

    List<MeetingEventResponseDto> getAllByInstitutionId(Long institutionId);

    List<MeetingEventResponseDto> getByDateRange(Long institutionId, LocalDate startDate, LocalDate endDate);

    MeetingEventResponseDto publish(Long id);

    MeetingEventResponseDto cancel(Long id);

    void delete(Long id);
}
