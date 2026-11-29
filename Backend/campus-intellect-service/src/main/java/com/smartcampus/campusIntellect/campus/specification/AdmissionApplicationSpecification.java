package com.smartcampus.campusIntellect.campus.specification;

import com.smartcampus.campusIntellect.campus.model.AdmissionApplication;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.search.SearchableFields;
import org.springframework.data.jpa.domain.Specification;

import java.util.Map;

/**
 * What is true of every application this service returns, and what a caller may ask about.
 *
 * <p>Same split as the other specifications here: the conditions nobody may choose are methods,
 * and everything a caller can ask for goes through the FIQL allow-list.
 */
public final class AdmissionApplicationSpecification {

    /**
     * The fields a FIQL filter may name, mapped to entity properties.
     *
     * <p>{@code customerId} is absent and must stay absent - the institute comes from the
     * signed-in user. {@code cycleId}, {@code programId} and {@code enrolledStudentId} are
     * absent too: they are database ids, and a caller narrows by intake or programme with the
     * parameters the service resolves and checks.
     *
     * <p>The applicant's name, email and phone are here because an admissions clerk searches by
     * all three, and they are the application's own fields rather than somebody else's record.
     */
    public static final SearchableFields SEARCHABLE =
            SearchableFields.of("AdmissionApplication", Map.ofEntries(
                    Map.entry("publicId", "publicId"),
                    Map.entry("applicationNumber", "applicationNumber"),
                    Map.entry("applicantFirstName", "applicantFirstName"),
                    Map.entry("applicantLastName", "applicantLastName"),
                    Map.entry("applicantEmail", "applicantEmail"),
                    Map.entry("applicantPhone", "applicantPhone"),
                    Map.entry("stage", "stage"),
                    Map.entry("status", "status"),
                    Map.entry("source", "source"),
                    Map.entry("decision", "decision"),
                    Map.entry("entranceExamName", "entranceExamName"),
                    Map.entry("entranceScore", "entranceScore"),
                    Map.entry("entranceRank", "entranceRank"),
                    Map.entry("meritScore", "meritScore"),
                    Map.entry("meritRank", "meritRank"),
                    Map.entry("appliedQuota", "appliedQuota"),
                    Map.entry("submittedAt", "submittedAt"),
                    Map.entry("decidedAt", "decidedAt"),
                    Map.entry("createdTime", "createdTime"),
                    Map.entry("modifiedTime", "modifiedTime")));

    private AdmissionApplicationSpecification() {
        // Specifications only; nothing to construct.
    }

    /** Rows of one institute. Always applied. */
    public static Specification<AdmissionApplication> belongsTo(Long customerId) {
        return (root, query, builder) -> builder.equal(root.get("customerId"), customerId);
    }

    /**
     * Applications filed under one intake.
     *
     * <p>Null means no narrowing, so a caller that may or may not have been given a cycle can
     * combine this unconditionally.
     */
    public static Specification<AdmissionApplication> inCycle(Long cycleId) {
        if (cycleId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("cycleId"), cycleId);
    }

    /** Applications for one programme. */
    public static Specification<AdmissionApplication> forProgram(Long programId) {
        if (programId == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("programId"), programId);
    }

    /** Applications at one stage, for counting the funnel. */
    public static Specification<AdmissionApplication> atStage(ApplicationStage stage) {
        if (stage == null) {
            return null;
        }
        return (root, query, builder) -> builder.equal(root.get("stage"), stage);
    }
}
