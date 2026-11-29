package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.mapper.AddressMapper;
import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;
import com.smartcampus.campusIntellect.campus.model.AddressType;
import com.smartcampus.campusIntellect.campus.model.PersonAddress;
import com.smartcampus.campusIntellect.campus.repository.PersonAddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PersonAddressServiceImpl}.
 *
 * <p>What matters here is what a replace does to what was already there: it is the operation
 * that can lose something, and losing a resolved location or somebody's primary address to an
 * edit of a postcode is the failure worth guarding.
 */
@ExtendWith(MockitoExtension.class)
class PersonAddressServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;
    private static final Long STAFF_ID = 2L;
    private static final Long INSTITUTION_ID = 1L;

    private static final CallerContext CALLER = new CallerContext(USER_ID, INSTITUTE_ID);

    @Mock
    private PersonAddressRepository repository;

    private PersonAddressServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PersonAddressServiceImpl(repository, new AddressMapper());
    }

    private AddressRequest request(AddressType type, String line1, String city) {
        AddressRequest request = new AddressRequest();
        request.setAddressType(type);
        request.setAddressLine1(line1);
        request.setCity(city);
        request.setState("Maharashtra");
        return request;
    }

    private PersonAddress stored(AddressType type, String line1, String city,
                                 BigDecimal latitude, BigDecimal longitude) {
        PersonAddress address = new PersonAddress();
        address.setAddressType(type);
        address.setAddressLine1(line1);
        address.setCity(city);
        address.setState("Maharashtra");
        address.setLatitude(latitude);
        address.setLongitude(longitude);
        return address;
    }

    @SuppressWarnings("unchecked")
    private List<PersonAddress> saved() {
        ArgumentCaptor<List<PersonAddress>> rows = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(rows.capture());
        return rows.getValue();
    }

    @Test
    @DisplayName("an edit that does not mention coordinates keeps the ones already resolved")
    void keepsResolvedCoordinates() {
        when(repository.findByCustomerIdAndOwnerTypeAndOwnerId(INSTITUTE_ID, AddressOwnerType.STAFF, STAFF_ID))
                .thenReturn(List.of(stored(AddressType.CURRENT, "House 202", "Pune",
                        new BigDecimal("18.5204000"), new BigDecimal("73.8567000"))));
        when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        service.replaceAddresses(AddressOwnerType.STAFF, STAFF_ID, INSTITUTION_ID,
                List.of(request(AddressType.CURRENT, "House 202", "Pune")), CALLER);

        PersonAddress written = saved().get(0);
        assertThat(written.getLatitude()).isEqualByComparingTo("18.5204000");
        assertThat(written.getLongitude()).isEqualByComparingTo("73.8567000");
    }

    @Test
    @DisplayName("an address moved somewhere else does not keep the old pin")
    void dropsCoordinatesWhenThePlaceChanges() {
        when(repository.findByCustomerIdAndOwnerTypeAndOwnerId(INSTITUTE_ID, AddressOwnerType.STAFF, STAFF_ID))
                .thenReturn(List.of(stored(AddressType.CURRENT, "House 202", "Pune",
                        new BigDecimal("18.5204000"), new BigDecimal("73.8567000"))));
        when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        service.replaceAddresses(AddressOwnerType.STAFF, STAFF_ID, INSTITUTION_ID,
                List.of(request(AddressType.CURRENT, "12 Station Road", "Nashik")), CALLER);

        assertThat(saved().get(0).getLatitude()).isNull();
    }

    @Test
    @DisplayName("exactly one address is the primary one, whatever the caller said")
    void settlesOnOnePrimary() {
        when(repository.findByCustomerIdAndOwnerTypeAndOwnerId(anyLong(), any(), anyLong()))
                .thenReturn(List.of());
        when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        service.replaceAddresses(AddressOwnerType.STAFF, STAFF_ID, INSTITUTION_ID,
                List.of(request(AddressType.CURRENT, "House 202", "Pune"),
                        request(AddressType.PERMANENT, "Flat 12", "Pune")), CALLER);

        assertThat(saved().stream().filter(row -> Boolean.TRUE.equals(row.getPrimaryAddress())))
                .hasSize(1);
    }

    @Test
    @DisplayName("two addresses of the same kind are refused, naming the kind")
    void refusesTwoOfAKind() {
        assertThatThrownBy(() -> service.replaceAddresses(AddressOwnerType.STAFF, STAFF_ID,
                INSTITUTION_ID,
                List.of(request(AddressType.CURRENT, "House 202", "Pune"),
                        request(AddressType.CURRENT, "Flat 12", "Pune")), CALLER))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("CURRENT");

        verify(repository, never()).saveAll(any());
    }

    @Test
    @DisplayName("saying nothing about addresses leaves what is on file alone")
    void nullMeansNoChange() {
        when(repository.findByCustomerIdAndOwnerTypeAndOwnerId(INSTITUTE_ID, AddressOwnerType.STAFF, STAFF_ID))
                .thenReturn(List.of(stored(AddressType.CURRENT, "House 202", "Pune", null, null)));

        List<AddressResponse> addresses = service.replaceAddresses(
                AddressOwnerType.STAFF, STAFF_ID, INSTITUTION_ID, null, CALLER);

        assertThat(addresses).hasSize(1);
        verify(repository, never()).deleteByCustomerIdAndOwnerTypeAndOwnerId(anyLong(), any(), anyLong());
        verify(repository, never()).saveAll(any());
    }

    @Test
    @DisplayName("an address is written as one line, with the parts that are there")
    void formatsTheWholeAddress() {
        when(repository.findByCustomerIdAndOwnerTypeAndOwnerId(anyLong(), any(), anyLong()))
                .thenReturn(List.of());
        when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        AddressRequest request = request(AddressType.CURRENT, "House 202", "Pune");
        request.setPostcode("411048");

        List<AddressResponse> addresses = service.replaceAddresses(
                AddressOwnerType.STAFF, STAFF_ID, INSTITUTION_ID, List.of(request), CALLER);

        assertThat(addresses.get(0).getFormatted())
                .isEqualTo("House 202, Pune, Maharashtra, 411048, India");
    }
}
