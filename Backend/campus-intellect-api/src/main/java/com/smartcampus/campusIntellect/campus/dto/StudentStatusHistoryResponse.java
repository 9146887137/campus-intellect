package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One change in what a student is, as the trail keeps it. */
@Getter
@Setter
public class StudentStatusHistoryResponse {

    /** What they were. Null on the first line: before it, they were not a student. */
    private StudentStatus fromStatus;

    private StudentStatus toStatus;
    private LocalDate effectiveDate;
    private String reason;

    /** Who made the change, resolved from campus-core. */
    private String changedByName;

    private LocalDateTime recordedAt;
}
