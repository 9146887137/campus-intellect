package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.model.PersonAddress;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Converts between the address entity and the shapes the API speaks.
 *
 * <p>Also the one place an address is turned into a line of text. Every screen that shows one
 * shows it the same way, and five clients joining the same six fields would join them five
 * slightly different ways.
 */
@Component("campusAddressMapper")
public class AddressMapper {

    private static final String DEFAULT_COUNTRY = "India";

    /**
     * Builds a new entity from a request.
     *
     * <p>The tenant, the institution, the owner and the audit columns are not taken from the
     * request - they are the service's to set.
     *
     * @param request what the caller sent
     * @return a detached entity, not yet owned by anybody
     */
    public PersonAddress toNewEntity(AddressRequest request) {
        PersonAddress address = new PersonAddress();
        address.setAddressType(request.getAddressType());
        address.setAddressLine1(trim(request.getAddressLine1()));
        address.setAddressLine2(blankToNull(request.getAddressLine2()));
        address.setLandmark(blankToNull(request.getLandmark()));
        address.setCity(trim(request.getCity()));
        address.setDistrict(blankToNull(request.getDistrict()));
        address.setState(trim(request.getState()));
        address.setCountry(request.getCountry() == null || request.getCountry().isBlank()
                ? DEFAULT_COUNTRY : request.getCountry().trim());
        address.setPostcode(blankToNull(request.getPostcode()));

        // Both or neither: half a coordinate points nowhere.
        if (request.getLatitude() != null && request.getLongitude() != null) {
            address.setLatitude(request.getLatitude());
            address.setLongitude(request.getLongitude());
        }

        address.setPrimaryAddress(Boolean.TRUE.equals(request.getPrimaryAddress()));
        return address;
    }

    /**
     * One address as the API returns it.
     *
     * @param address the row
     * @return the response, with the one-line form filled in
     */
    public AddressResponse toResponse(PersonAddress address) {
        AddressResponse response = new AddressResponse();
        response.setPublicId(address.getPublicId());
        response.setAddressType(address.getAddressType());
        response.setAddressLine1(address.getAddressLine1());
        response.setAddressLine2(address.getAddressLine2());
        response.setLandmark(address.getLandmark());
        response.setCity(address.getCity());
        response.setDistrict(address.getDistrict());
        response.setState(address.getState());
        response.setCountry(address.getCountry());
        response.setPostcode(address.getPostcode());
        response.setLatitude(address.getLatitude());
        response.setLongitude(address.getLongitude());
        response.setPrimaryAddress(Boolean.TRUE.equals(address.getPrimaryAddress()));
        response.setFormatted(formatted(address));
        return response;
    }

    /**
     * A list of them, primary first.
     *
     * @param addresses the rows
     * @return the responses, with the primary address at the front
     */
    public List<AddressResponse> toResponses(List<PersonAddress> addresses) {
        List<AddressResponse> responses = new ArrayList<>(addresses.size());
        addresses.stream()
                .sorted((left, right) -> Boolean.compare(
                        Boolean.TRUE.equals(right.getPrimaryAddress()),
                        Boolean.TRUE.equals(left.getPrimaryAddress())))
                .forEach(address -> responses.add(toResponse(address)));
        return responses;
    }

    /** The parts that are there, separated by commas. */
    private String formatted(PersonAddress address) {
        return Stream.of(
                        address.getAddressLine1(),
                        address.getAddressLine2(),
                        address.getLandmark(),
                        address.getCity(),
                        address.getDistrict(),
                        address.getState(),
                        address.getPostcode(),
                        address.getCountry())
                .filter(part -> part != null && !part.isBlank())
                .map(String::trim)
                .reduce((left, right) -> left + ", " + right)
                .orElse("");
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
