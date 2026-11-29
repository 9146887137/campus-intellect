package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A written summary of how one member of staff's term has gone.
 *
 * <p>The same figures the performance tab draws, read back as prose by the assistant: what they
 * carry, what students said, how their courses did, and one thing to do next. It is meant to be
 * the opening page of a performance report rather than a judgement in itself - a head of
 * department reads it beside the charts it was written from.
 *
 * <p>Split into labelled parts rather than one block of text. A report template needs to place
 * each paragraph somewhere, and a single string would leave whoever builds it parsing prose.
 *
 * <p>Carries the prompt it came from and the evidence it rests on, so a reader can tell which
 * wording produced it and check every claim against rows on the same screen.
 */
@Getter
@Setter
public class StaffPerformanceSummaryResponse {

    private String staffPublicId;

    /** Two sentences on how the term has gone. */
    private String summary;

    /** One sentence on the teaching they carry and how it is spread. */
    private String teaching;

    /** One sentence on what the student feedback says. */
    private String students;

    /** One sentence on how their courses did. */
    private String results;

    /** One sentence naming one thing to do next. */
    private String recommendation;

    /**
     * The figures the summary was written from.
     *
     * <p>Built here from the records, never taken from the model: evidence a model wrote is
     * evidence a model could invent, and the point of showing it is that it comes from the
     * same rows as the rest of the page.
     */
    private List<String> evidence;

    /** When it was written, so a report can say how current it is. */
    private LocalDateTime generatedAt;

    /** Which prompt produced it. */
    private String promptName;
}
