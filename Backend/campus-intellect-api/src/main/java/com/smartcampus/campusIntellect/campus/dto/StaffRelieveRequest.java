package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * What a caller sends to end somebody's employment.
 *
 * <p>A member of staff is never deleted. Their marks, their classes and their signature on a
 * document all point at them, and those references have to keep resolving; what changes is that
 * they have left, which the status and the relieving date record together.
 *
 * <p>The status is asked for rather than assumed, because resigned, retired and dismissed are
 * not the same thing to anybody reading the record afterwards.
 */
@Getter
@Setter
public class StaffRelieveRequest {

    /** RESIGNED, RETIRED or TERMINATED. The service refuses any other value. */
    @NotNull(message = "status is required")
    private StaffStatus status;

    /** Their last day. Must not be before the joining date; the service checks that. */
    @NotNull(message = "relievingDate is required")
    private LocalDate relievingDate;
}
