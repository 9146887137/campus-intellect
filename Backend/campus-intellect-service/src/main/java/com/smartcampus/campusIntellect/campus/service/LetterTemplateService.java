package com.smartcampus.campusIntellect.campus.service;

import java.util.Map;

/**
 * Letters, as files on the classpath with holes in them.
 *
 * <p>A template is read from {@code resources/letters} and its variables are filled in. That
 * is the whole contract: no loops, no conditions, no expression language. A document an
 * institution sends to an applicant is a legal-ish thing, and the only safe template is one a
 * person can read and predict without running it.
 */
public interface LetterTemplateService {

    /**
     * One template with its variables filled in.
     *
     * <p>Every value is HTML-escaped on the way in, so an applicant called
     * {@code <script>} is printed rather than executed. A variable the caller did not supply
     * is replaced with an empty string rather than left as {@code ${name}} on the page: a
     * reader should never see the machinery.
     *
     * @param name      the file under {@code letters/}, without its extension
     * @param variables what to put in the holes
     * @return the filled-in template
     * @throws com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException
     *         if the template cannot be read
     */
    String render(String name, Map<String, String> variables);

    /**
     * One template with its variables filled in, named by its full file name.
     *
     * <p>The same rules as {@link #render}, for a template that is not HTML - the OpenUI
     * source a tool answers with, for instance, which is a program rather than a page.
     *
     * @param path      the file under {@code resources}, with its extension
     * @param variables what to put in the holes
     * @return the filled-in template
     */
    String renderFile(String path, Map<String, String> variables);

    /**
     * A stylesheet shipped beside the templates.
     *
     * <p>Read through the same cache, because a card rendered in another client has to carry
     * its own styling: it is shown in a frame of its own, where the host's stylesheet does
     * not reach.
     *
     * @param path the file under {@code resources}, such as {@code letters/admission-letter.css}
     * @return its contents
     */
    String stylesheet(String path);
}
