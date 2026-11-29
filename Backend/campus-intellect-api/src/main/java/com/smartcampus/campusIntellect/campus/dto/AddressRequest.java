package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * One address, as a caller sends it.
 *
 * <p>Sent as part of a list: a person's addresses are replaced together rather than one at a
 * time, because "which ones are gone" is a question a partial update cannot answer.
 */
@Getter
@Setter
public class AddressRequest {

    /** PERMANENT, CURRENT or CORRESPONDENCE. One of each per person. */
    @NotNull(message = "addressType is required")
    private AddressType addressType;

    @NotBlank(message = "addressLine1 is required")
    @Size(max = 200, message = "addressLine1 must be at most 200 characters")
    private String addressLine1;

    @Size(max = 200, message = "addressLine2 must be at most 200 characters")
    private String addressLine2;

    @Size(max = 120, message = "landmark must be at most 120 characters")
    private String landmark;

    @NotBlank(message = "city is required")
    @Size(max = 100, message = "city must be at most 100 characters")
    private String city;

    @Size(max = 100, message = "district must be at most 100 characters")
    private String district;

    @NotBlank(message = "state is required")
    @Size(max = 100, message = "state must be at most 100 characters")
    private String state;

    @Size(max = 100, message = "country must be at most 100 characters")
    private String country;

    @Size(max = 16, message = "postcode must be at most 16 characters")
    private String postcode;

    /** Where it is, where that is known. Both or neither. */
    private BigDecimal latitude;
    private BigDecimal longitude;

    /** Whether this is the one to show where only one can be. */
    private Boolean primaryAddress;
}
