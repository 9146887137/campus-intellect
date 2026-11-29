package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.service.LetterTemplateService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementation of {@link LetterTemplateService}.
 *
 * <p>Reads a file, replaces {@code ${name}} with what the caller gave, and stops. Deliberately
 * not a template engine: the files under {@code letters/} are documents an institution puts
 * its name to, and the day one of them can run an expression is the day nobody can say for
 * certain what an applicant received.
 *
 * <p>Templates are read once and kept. They ship inside the jar, so they cannot change while
 * the application is running, and re-reading them per letter would be work for nothing.
 */
@Service("campusLetterTemplateService")
public class LetterTemplateServiceImpl implements LetterTemplateService {

    private static final Logger logger = LogManager.getLogger(LetterTemplateServiceImpl.class);

    private static final String READ_FAILED = "The letter template %s could not be read.";

    /** {@code ${name}} and nothing else. A name is letters, digits and underscores. */
    private static final Pattern VARIABLE = Pattern.compile("\\$\\{([A-Za-z0-9_]+)}");

    /**
     * The notes in the file, which are for whoever edits it.
     *
     * <p>Dropped on the way out. A comment explaining how the template works has no business
     * travelling inside a letter sent to an applicant, where anybody who views the source of
     * the email can read it.
     */
    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->\\s*");

    /**
     * One slot filled with markup rather than text.
     *
     * <p>Named rather than guessed: these are the only values this service does not escape,
     * and every one of them is produced by this application from another template in the same
     * folder. Nothing a caller typed is ever put through them.
     */
    private static final java.util.Set<String> MARKUP_SLOTS =
            java.util.Set.of("conditions", "seal");

    /**
     * The naming rule for the rest of them.
     *
     * <p>A slot whose name ends in {@code Rows} holds rows this application built from
     * another template or from its own escaped helper. Making it a naming rule rather than a
     * growing list means a new card cannot quietly add an unescaped hole: the name has to say
     * so, in the template, where a reviewer sees it.
     */
    private static final String MARKUP_SUFFIX = "Rows";

    private final Map<String, String> templates = new ConcurrentHashMap<>();

    @Override
    public String render(String name, Map<String, String> variables) {
        return renderFile(name + ".html", variables);
    }

    @Override
    public String renderFile(String path, Map<String, String> variables) {
        String template = load(path);
        Map<String, String> values = variables == null ? Map.of() : variables;

        Matcher matcher = VARIABLE.matcher(template);
        StringBuilder filled = new StringBuilder();

        while (matcher.find()) {
            String variable = matcher.group(1);
            String value = values.getOrDefault(variable, "");
            boolean markup = MARKUP_SLOTS.contains(variable) || variable.endsWith(MARKUP_SUFFIX);
            String safe = markup ? value : escape(value);
            matcher.appendReplacement(filled, Matcher.quoteReplacement(safe));
        }
        matcher.appendTail(filled);

        return filled.toString();
    }

    @Override
    public String stylesheet(String path) {
        return load(path);
    }

    /** One template, read the first time it is asked for and kept thereafter. */
    private String load(String file) {
        return templates.computeIfAbsent(file, path -> {
            ClassPathResource resource = new ClassPathResource(path);
            if (!resource.exists()) {
                logger.error("No template at {}", path);
                throw new CampusDataAccessException(String.format(READ_FAILED, path),
                        new java.io.FileNotFoundException(path));
            }
            try (InputStream stream = resource.getInputStream()) {
                String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                return path.endsWith(".css") ? text : COMMENT.matcher(text).replaceAll("");
            } catch (IOException unreadable) {
                logger.error("Failed to read the template {}", path, unreadable);
                throw new CampusDataAccessException(String.format(READ_FAILED, path), unreadable);
            }
        });
    }

    /**
     * A value as text rather than as markup.
     *
     * <p>An applicant writes their own name, and a name is printed on a letter. Everything
     * that can close a tag or open one is turned back into the character it was.
     */
    private String escape(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
