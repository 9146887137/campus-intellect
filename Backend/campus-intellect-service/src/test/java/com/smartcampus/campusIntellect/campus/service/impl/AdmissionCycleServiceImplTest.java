package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.AdmissionMapper;
import com.smartcampus.campusIntellect.campus.repository.AdmissionApplicationRepository;
import com.smartcampus.campusIntellect.campus.repository.AdmissionCycleRepository;
import com.smartcampus.campusIntellect.campus.repository.AdmissionLookupDao;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the intake code {@link AdmissionCycleServiceImpl} proposes.
 *
 * <p>What these pin down is that a suggestion is a suggestion: it skips what is taken, it
 * counts how many it skipped, and it writes nothing - so opening the dialog and closing it
 * again has not consumed a code.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdmissionCycleServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final CallerContext CALLER = new CallerContext(108L, INSTITUTE_ID);

    @Mock
    private AdmissionCycleRepository repository;

    @Mock
    private AdmissionApplicationRepository applications;

    @Mock
    private AdmissionLookupDao lookups;

    @Mock
    private AdmissionMapper mapper;

    @Mock
    private CoreUserIntegrationService coreUsers;

    @Mock
    private CoreUserDirectoryService userNames;

    @Mock
    private InstitutionService institutions;

    private AdmissionCycleServiceImpl service;

    private String thisYear;

    @BeforeEach
    void setUp() {
        service = new AdmissionCycleServiceImpl(repository, applications, lookups, mapper,
                coreUsers, userNames, institutions);

        when(coreUsers.resolveCaller()).thenReturn(CALLER);
        thisYear = "ADM-" + LocalDate.now().getYear();
    }

    @Test
    @DisplayName("the first intake of the year is offered the year's own code")
    void firstIntakeTakesThePlainCode() {
        when(repository.existsByCodeAndCustomerId(anyString(), eq(INSTITUTE_ID))).thenReturn(false);

        CodeSuggestionResponse suggestion = service.suggestCode();

        assertThat(suggestion.getCode()).isEqualTo(thisYear);
        assertThat(suggestion.getAttemptsTried()).isZero();
    }

    @Test
    @DisplayName("a second intake in the same year is counted, not clashed")
    void secondIntakeIsNumbered() {
        when(repository.existsByCodeAndCustomerId(anyString(), eq(INSTITUTE_ID))).thenReturn(false);
        when(repository.existsByCodeAndCustomerId(eq(thisYear), eq(INSTITUTE_ID))).thenReturn(true);

        CodeSuggestionResponse suggestion = service.suggestCode();

        assertThat(suggestion.getCode()).isEqualTo(thisYear + "-2");
        assertThat(suggestion.getAttemptsTried()).isEqualTo(1);
    }

    @Test
    @DisplayName("it keeps counting past the ones already taken")
    void itSkipsEveryCodeInUse() {
        when(repository.existsByCodeAndCustomerId(anyString(), eq(INSTITUTE_ID))).thenReturn(false);
        when(repository.existsByCodeAndCustomerId(eq(thisYear), eq(INSTITUTE_ID))).thenReturn(true);
        when(repository.existsByCodeAndCustomerId(eq(thisYear + "-2"), eq(INSTITUTE_ID)))
                .thenReturn(true);
        when(repository.existsByCodeAndCustomerId(eq(thisYear + "-3"), eq(INSTITUTE_ID)))
                .thenReturn(true);

        CodeSuggestionResponse suggestion = service.suggestCode();

        assertThat(suggestion.getCode()).isEqualTo(thisYear + "-4");
        assertThat(suggestion.getAttemptsTried()).isEqualTo(3);
    }

    @Test
    @DisplayName("a suggestion reserves nothing, so nothing is written")
    void suggestingWritesNothing() {
        when(repository.existsByCodeAndCustomerId(anyString(), eq(INSTITUTE_ID))).thenReturn(false);

        service.suggestCode();

        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("with every candidate taken it asks the caller to choose rather than clashing")
    void itGivesUpRatherThanProposeADuplicate() {
        when(repository.existsByCodeAndCustomerId(anyString(), eq(INSTITUTE_ID))).thenReturn(true);

        assertThatThrownBy(() -> service.suggestCode())
                .isInstanceOf(DuplicateResourceException.class);
    }
}
