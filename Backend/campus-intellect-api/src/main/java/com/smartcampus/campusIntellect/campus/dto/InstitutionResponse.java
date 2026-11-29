package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.InstitutionStatus;
import lombok.Getter;
import lombok.Setter;

/**
 * One institution, as a caller choosing between them needs it.
 *
 * <p>Read-only, and scoped to the caller's own institute. Nothing is filed under an institution
 * by naming it in a payload - the service settles that from the signed-in user - so this exists
 * to show people which institution they are working in, not to let them choose another.
 */
@Getter
@Setter
public class InstitutionResponse {

    /**
     * The registry id this institution is known by.
     *
     * <p>Shown because the ids come from the registry and are quoted in support conversations,
     * not because a caller may send one back: no write endpoint accepts an institution.
     */
    private Long id;

    private String publicId;

    private String code;

    private String name;

    /** The short form, or null when the institution has none. */
    private String shortName;

    private InstitutionStatus status;
}
