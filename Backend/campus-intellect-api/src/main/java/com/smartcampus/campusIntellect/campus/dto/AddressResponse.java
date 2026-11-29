package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AddressType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One address, as the API returns it. */
@Getter
@Setter
public class AddressResponse {

    private String publicId;
    private AddressType addressType;

    private String addressLine1;
    private String addressLine2;
    private String landmark;
    private String city;
    private String district;
    private String state;
    private String country;
    private String postcode;

    private BigDecimal latitude;
    private BigDecimal longitude;

    private boolean primaryAddress;

    /**
     * The address on one line, assembled by the service.
     *
     * <p>Here rather than in each screen: every caller that shows an address shows it the same
     * way, and five clients joining the same six fields would join them five slightly different
     * ways.
     */
    private String formatted;
}
