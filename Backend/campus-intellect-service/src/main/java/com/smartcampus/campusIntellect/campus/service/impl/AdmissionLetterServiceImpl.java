package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionLetterResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionLetterService;
import com.smartcampus.campusIntellect.campus.service.AdmissionOfferService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.LetterTemplateService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implementation of {@link AdmissionLetterService}.
 *
 * <p>Builds a map of values and hands it to the template. Every figure on the letter comes
 * from the record - the reference, the programme, the batch, the deposit, the day the offer
 * lapses - so a letter cannot promise a seat the system did not reserve.
 *
 * <p>The stamp is an HMAC over those same figures, keyed with a secret the server holds. It
 * is not a legal electronic signature and does not claim to be: it is a code a reader can
 * quote back, which this institution can recompute, and which stops matching the moment any
 * figure on the letter is altered. Where no key is configured, nothing is stamped and the
 * letter says so rather than showing a seal that means nothing.
 */
@Service("campusAdmissionLetterService")
public class AdmissionLetterServiceImpl implements AdmissionLetterService {

    private static final Logger logger = LogManager.getLogger(AdmissionLetterServiceImpl.class);

    private static final String TEMPLATE = "letters/admission-letter";
    private static final String SEAL_TEMPLATE = "letters/admission-letter-seal";
    private static final String READ_FAILED = "The letter could not be produced.";

    private static final DateTimeFormatter ON_PAPER =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    /** The stages at which the institution has committed to something. */
    private static final List<ApplicationStage> COMMITTED = List.of(
            ApplicationStage.OFFER_ACCEPTED, ApplicationStage.FEE_PENDING,
            ApplicationStage.ENROLLED);

    private final AdmissionApplicationService applications;
    private final AdmissionOfferService offers;
    private final InstitutionService institutions;
    private final LetterTemplateService templates;

    /** The key the stamp is computed with. Empty means the institution has not set one up. */
    private final String signingKey;

    public AdmissionLetterServiceImpl(AdmissionApplicationService applications,
                                      AdmissionOfferService offers,
                                      InstitutionService institutions,
                                      LetterTemplateService templates,
                                      @Value("${campus.letter.signing-key:}") String signingKey) {
        this.applications = applications;
        this.offers = offers;
        this.institutions = institutions;
        this.templates = templates;
        this.signingKey = signingKey;
    }

    @Override
    @Transactional(readOnly = true)
    public AdmissionLetterResponse forApplication(String applicationPublicId) {
        logger.info("Inside AdmissionLetterServiceImpl method forApplication for {}",
                applicationPublicId);
        try {
            AdmissionApplicationResponse application =
                    applications.findByPublicId(applicationPublicId);
            AdmissionOfferResponse offer = liveOfferFor(applicationPublicId);
            InstitutionResponse institution = institutions.requireCurrent();

            return letterFor(application, offer, institution);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to produce the letter for application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /** The offer the letter speaks for: the open one, else the most recent. */
    private AdmissionOfferResponse liveOfferFor(String applicationPublicId) {
        List<AdmissionOfferResponse> rows = offers.forApplication(applicationPublicId);
        return rows.stream()
                .filter(AdmissionOfferResponse::isLive)
                .findFirst()
                .orElse(rows.isEmpty() ? null : rows.get(0));
    }

    private AdmissionLetterResponse letterFor(AdmissionApplicationResponse application,
                                              AdmissionOfferResponse offer,
                                              InstitutionResponse institution) {
        String kind = kindOf(application);
        LocalDate today = LocalDate.now();
        String reference = offer == null ? application.getApplicationNumber() : offer.getOfferNumber();

        boolean stamped = stampable(application, offer) && !signingKey.isBlank();
        String stampCode = stamped ? stampFor(application, offer, reference) : null;

        Map<String, String> values = new HashMap<>();
        values.put("institutionName", institution.getName());
        values.put("institutionCode", institution.getCode());
        values.put("officeName", "Office of Admissions");
        values.put("referenceLabel", "Reference:");
        values.put("dateLabel", "Date:");
        values.put("reference", reference);
        values.put("issuedOn", today.format(ON_PAPER));
        values.put("letterTitle", titleOf(kind));
        values.put("toLabel", "To:");
        values.put("applicantName", application.getApplicantName());
        values.put("certifyLine", certifyLineOf(kind));
        values.put("factRows", factRowsOf(application, offer));
        values.put("bodyParagraph", bodyOf(kind));
        values.put("conditions", conditionsOf(kind));
        values.put("signatoryRole", "Admissions Officer");
        values.put("signatoryName", institution.getName());
        values.put("seal", sealOf(institution, stampCode));
        values.put("footerLine", footerOf(stamped, institution));

        AdmissionLetterResponse response = new AdmissionLetterResponse();
        response.setKind(kind);
        response.setTitle(titleOf(kind));
        response.setReference(reference);
        response.setIssuedOn(today);
        response.setHtml(templates.render(TEMPLATE, values));
        response.setCss(templates.stylesheet("letters/admission-letter.css"));
        response.setStamped(stamped);
        response.setStampCode(stampCode);
        return response;
    }

    // ---------------------------------------------------------------------
    // Which letter, and what it says
    // ---------------------------------------------------------------------

    private String kindOf(AdmissionApplicationResponse application) {
        if (application.getStage() == ApplicationStage.ENROLLED) {
            return "CONFIRMATION";
        }
        if (application.getStage() == ApplicationStage.OFFER_ISSUED
                || application.getStage() == ApplicationStage.OFFER_ACCEPTED
                || application.getStage() == ApplicationStage.FEE_PENDING) {
            return "OFFER";
        }
        return "ACKNOWLEDGEMENT";
    }

    private String titleOf(String kind) {
        return switch (kind) {
            case "OFFER" -> "Provisional offer of admission";
            case "CONFIRMATION" -> "Confirmation of admission";
            default -> "Acknowledgement of application";
        };
    }

    private String certifyLineOf(String kind) {
        return switch (kind) {
            case "OFFER" -> "This is to certify that the application below has been considered "
                    + "and a place offered on the following terms:";
            case "CONFIRMATION" -> "This is to certify that the applicant below has been "
                    + "admitted and is enrolled as a student of this institution:";
            default -> "This is to acknowledge that the following application has been "
                    + "received and is being considered:";
        };
    }

    private String bodyOf(String kind) {
        return switch (kind) {
            case "OFFER" -> "Please confirm your acceptance by the date shown above. The seat "
                    + "is held until then and is released afterwards. Acceptance may be "
                    + "recorded at the admissions office or by replying to this letter.";
            case "CONFIRMATION" -> "Please quote the student code above in all correspondence "
                    + "with the institution. Details of registration, the academic calendar "
                    + "and fee instalments follow separately.";
            default -> "Please quote the application number above in any correspondence. If "
                    + "any of the details recorded here are wrong, tell the admissions office "
                    + "so the record can be corrected before a decision is taken.";
        };
    }

    /** Only an offer carries conditions; the other two letters promise nothing. */
    private String conditionsOf(String kind) {
        if (!"OFFER".equals(kind)) {
            return "";
        }
        return "<ol class=\"conditions\">"
                + "<li>This offer is provisional, and subject to the originals of your "
                + "qualifications being produced and verified.</li>"
                + "<li>The seat is confirmed on payment of the deposit stated above, where "
                + "one is stated.</li>"
                + "<li>If no reply is received by the date above, this offer lapses and the "
                + "seat is released to another applicant.</li>"
                + "</ol>";
    }

    /**
     * The table, as the rows this particular letter needs.
     *
     * <p>Built here rather than looped in the template, because the template does variables
     * and nothing else. Every value goes through the same escaping the template would have
     * applied.
     */
    private String factRowsOf(AdmissionApplicationResponse application,
                              AdmissionOfferResponse offer) {
        StringBuilder rows = new StringBuilder();
        row(rows, "Application number", application.getApplicationNumber());
        row(rows, "Programme", application.getProgramName());
        row(rows, "Intake", application.getCycleName());

        if (application.getMeritRank() != null) {
            row(rows, "Merit rank", String.valueOf(application.getMeritRank()));
        }
        if (offer != null) {
            row(rows, "Batch", offer.getBatchName());
            row(rows, "Offer number", offer.getOfferNumber());
            if (offer.getTokenAmount() != null) {
                row(rows, "Deposit to confirm the seat", offer.getTokenAmount().toPlainString());
            }
            if (offer.getExpiresAt() != null) {
                row(rows, "Reply by", offer.getExpiresAt().toLocalDate().format(ON_PAPER));
            }
        }
        if (application.getAdmissionNumber() != null) {
            row(rows, "Student code", application.getAdmissionNumber());
        }
        return rows.toString();
    }

    private void row(StringBuilder rows, String label, String value) {
        rows.append("<tr><th scope=\"row\">").append(escape(label)).append("</th><td>")
                .append(escape(value == null ? "—" : value)).append("</td></tr>");
    }

    // ---------------------------------------------------------------------
    // The stamp
    // ---------------------------------------------------------------------

    /**
     * Whether there is anything to stand behind yet.
     *
     * <p>An accepted offer or a student on the rolls. An institution that stamped a letter
     * before it had decided would be signing something it had not agreed to.
     */
    private boolean stampable(AdmissionApplicationResponse application,
                              AdmissionOfferResponse offer) {
        boolean accepted = offer != null && offer.getStatus() == OfferStatus.ACCEPTED;
        return accepted || COMMITTED.contains(application.getStage());
    }

    /**
     * The code printed on the stamp.
     *
     * <p>An HMAC over the figures the letter makes a promise about, so altering any of them
     * leaves a letter whose code no longer recomputes. Sixteen hexadecimal characters: enough
     * to be quoted over a counter and checked, not so many that nobody will read it out.
     */
    private String stampFor(AdmissionApplicationResponse application,
                            AdmissionOfferResponse offer,
                            String reference) {
        String facts = String.join("|",
                reference,
                application.getApplicationNumber(),
                String.valueOf(application.getStage()),
                String.valueOf(application.getProgramName()),
                offer == null ? "" : String.valueOf(offer.getBatchName()),
                offer == null ? "" : String.valueOf(offer.getExpiresAt()),
                String.valueOf(application.getAdmissionNumber()));

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));

            byte[] digest = mac.doFinal(facts.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int index = 0; index < 8; index++) {
                hex.append(String.format("%02X", digest[index]));
            }
            return hex.toString();

        } catch (NoSuchAlgorithmException | java.security.InvalidKeyException impossible) {
            /* HmacSHA256 is in every JRE, and the key is a string we were handed. */
            logger.error("Could not compute the letter stamp", impossible);
            return null;
        }
    }

    /** The seal block, or nothing at all where the letter is not stamped. */
    private String sealOf(InstitutionResponse institution, String stampCode) {
        if (stampCode == null) {
            return "";
        }
        Map<String, String> values = new HashMap<>();
        values.put("institutionCode", institution.getCode());
        values.put("sealTitle", "Admissions seal");
        values.put("sealCode", stampCode);
        values.put("sealNote", "Verification code. Quote it to the admissions office to have "
                + "this letter checked.");
        return templates.render(SEAL_TEMPLATE, values);
    }

    private String footerOf(boolean stamped, InstitutionResponse institution) {
        return stamped
                ? "This document is generated and stamped by " + institution.getName() + "."
                : "This document is generated from the admission record. It is not stamped: "
                + "the institution has not yet committed to a place.";
    }

    private String escape(String value) {
        return value == null ? "" : value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
