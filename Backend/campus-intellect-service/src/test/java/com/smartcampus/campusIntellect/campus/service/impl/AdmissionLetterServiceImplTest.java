package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionLetterResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import com.smartcampus.campusIntellect.campus.model.OfferType;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionOfferService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AdmissionLetterServiceImpl}.
 *
 * <p>Two rules matter here and both are about honesty. The letter an applicant receives is
 * chosen by what the institution has actually done, not by what somebody picked from a list;
 * and the stamp appears only once the institution has committed to a place, because a stamp
 * on an undecided application is a signature on a promise nobody made.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdmissionLetterServiceImplTest {

    private static final String APPLICATION = "appl00000000000000000001";

    @Mock
    private AdmissionApplicationService applications;

    @Mock
    private AdmissionOfferService offers;

    @Mock
    private InstitutionService institutions;

    private AdmissionLetterServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdmissionLetterServiceImpl(applications, offers, institutions,
                new LetterTemplateServiceImpl(), "a-local-signing-key");

        InstitutionResponse institution = new InstitutionResponse();
        institution.setName("Demo Institute of Technology");
        institution.setCode("DIT-PUNE");
        when(institutions.requireCurrent()).thenReturn(institution);
        when(offers.forApplication(APPLICATION)).thenReturn(List.of());
    }

    @Test
    @DisplayName("an application still being looked at gets an acknowledgement, not an offer")
    void anUndecidedApplicationIsOnlyAcknowledged() {
        given(ApplicationStage.UNDER_VERIFICATION);

        AdmissionLetterResponse letter = service.forApplication(APPLICATION);

        assertThat(letter.getKind()).isEqualTo("ACKNOWLEDGEMENT");
        assertThat(letter.getTitle()).isEqualTo("Acknowledgement of application");
        assertThat(letter.isStamped()).isFalse();
        assertThat(letter.getStampCode()).isNull();
        /* No conditions, because nothing has been promised to attach them to. */
        assertThat(letter.getHtml()).doesNotContain("provisional");
    }

    @Test
    @DisplayName("an issued offer gets the offer letter, with its terms and no stamp yet")
    void anIssuedOfferIsNotYetStamped() {
        given(ApplicationStage.OFFER_ISSUED);
        when(offers.forApplication(APPLICATION)).thenReturn(List.of(offer(OfferStatus.ISSUED)));

        AdmissionLetterResponse letter = service.forApplication(APPLICATION);

        assertThat(letter.getKind()).isEqualTo("OFFER");
        assertThat(letter.getReference()).isEqualTo("OFR-2026-00001");
        assertThat(letter.getHtml()).contains("Reply by").contains("Deposit to confirm the seat");
        /* Offered is not accepted: the institution has not committed yet. */
        assertThat(letter.isStamped()).isFalse();
    }

    @Test
    @DisplayName("an accepted offer is stamped, with a code the letter carries")
    void anAcceptedOfferIsStamped() {
        given(ApplicationStage.OFFER_ACCEPTED);
        when(offers.forApplication(APPLICATION)).thenReturn(List.of(offer(OfferStatus.ACCEPTED)));

        AdmissionLetterResponse letter = service.forApplication(APPLICATION);

        assertThat(letter.isStamped()).isTrue();
        assertThat(letter.getStampCode()).hasSize(16).matches("[0-9A-F]+");
        assertThat(letter.getHtml()).contains(letter.getStampCode());
        assertThat(letter.getHtml()).contains("seal-code");
    }

    @Test
    @DisplayName("an enrolled student gets the confirmation, carrying their student code")
    void anEnrolledApplicationIsConfirmed() {
        AdmissionApplicationResponse application = given(ApplicationStage.ENROLLED);
        application.setAdmissionNumber("DIT-STU-0014");
        when(offers.forApplication(APPLICATION)).thenReturn(List.of(offer(OfferStatus.ACCEPTED)));

        AdmissionLetterResponse letter = service.forApplication(APPLICATION);

        assertThat(letter.getKind()).isEqualTo("CONFIRMATION");
        assertThat(letter.getHtml()).contains("DIT-STU-0014").contains("Student code");
        assertThat(letter.isStamped()).isTrue();
    }

    @Test
    @DisplayName("change a figure and the stamp no longer matches the one printed before")
    void theStampFollowsTheFigures() {
        given(ApplicationStage.OFFER_ACCEPTED);
        when(offers.forApplication(APPLICATION)).thenReturn(List.of(offer(OfferStatus.ACCEPTED)));
        String before = service.forApplication(APPLICATION).getStampCode();

        AdmissionApplicationResponse altered = given(ApplicationStage.OFFER_ACCEPTED);
        altered.setProgramName("B.Tech Civil Engineering");
        String after = service.forApplication(APPLICATION).getStampCode();

        assertThat(after).isNotEqualTo(before);
    }

    @Test
    @DisplayName("with no key configured nothing is stamped, and the letter says so")
    void withoutAKeyNothingIsStamped() {
        service = new AdmissionLetterServiceImpl(applications, offers, institutions,
                new LetterTemplateServiceImpl(), "");
        given(ApplicationStage.ENROLLED);
        when(offers.forApplication(APPLICATION)).thenReturn(List.of(offer(OfferStatus.ACCEPTED)));

        AdmissionLetterResponse letter = service.forApplication(APPLICATION);

        assertThat(letter.isStamped()).isFalse();
        assertThat(letter.getHtml()).contains("It is not stamped");
    }

    // ---- Rows ---------------------------------------------------------------

    private AdmissionApplicationResponse given(ApplicationStage stage) {
        AdmissionApplicationResponse application = new AdmissionApplicationResponse();
        application.setPublicId(APPLICATION);
        application.setApplicationNumber("ADM-2026-0001");
        application.setApplicantName("Rahul Deshmukh");
        application.setProgramName("B.Tech Artificial Intelligence");
        application.setCycleName("Admissions 2026");
        application.setStage(stage);

        when(applications.findByPublicId(APPLICATION)).thenReturn(application);
        return application;
    }

    private AdmissionOfferResponse offer(OfferStatus status) {
        AdmissionOfferResponse offer = new AdmissionOfferResponse();
        offer.setOfferNumber("OFR-2026-00001");
        offer.setOfferType(OfferType.PROVISIONAL);
        offer.setStatus(status);
        offer.setBatchName("AI 2026 intake");
        offer.setTokenAmount(new BigDecimal("10000"));
        offer.setExpiresAt(LocalDateTime.of(2026, 12, 13, 2, 4));
        offer.setLive(status == OfferStatus.ISSUED);
        return offer;
    }
}
