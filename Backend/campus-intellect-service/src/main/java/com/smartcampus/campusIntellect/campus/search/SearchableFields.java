package com.smartcampus.campusIntellect.campus.search;

import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;

import java.util.Map;

/**
 * Which field names a list lets a caller filter and sort on, and what each one maps to.
 *
 * <p>An allow-list, not a convenience. Without one, a filter is a way to read any property the
 * entity happens to have - the tenant column included - and to walk associations into tables the
 * endpoint never meant to expose. Everything a caller may name is listed by hand.
 *
 * <p>The name a caller uses and the property it maps to are kept apart on purpose: the API can
 * offer {@code department} while the entity calls it {@code departmentId}, and renaming a column
 * does not break every saved filter.
 */
public final class SearchableFields {

    private final String entity;
    private final Map<String, String> propertyBySelector;

    private SearchableFields(String entity, Map<String, String> propertyBySelector) {
        this.entity = entity;
        this.propertyBySelector = propertyBySelector;
    }

    /**
     * Declares the fields one list offers.
     *
     * @param entity             what to call this list in an error message
     * @param propertyBySelector the field names a caller may use, mapped to entity properties
     * @return the allow-list
     */
    public static SearchableFields of(String entity, Map<String, String> propertyBySelector) {
        return new SearchableFields(entity, Map.copyOf(propertyBySelector));
    }

    /**
     * The entity property behind a field name.
     *
     * @param selector the name the caller used
     * @return the property to read
     * @throws InvalidFilterException if the list does not offer that field
     */
    public String propertyFor(String selector) {
        String property = propertyBySelector.get(selector);
        if (property == null) {
            throw new InvalidFilterException(
                    entity + " cannot be filtered on '" + selector + "'. Available: " + available() + ".");
        }
        return property;
    }

    /** Whether a caller may order by this field. The same list serves both. */
    public boolean canSortBy(String selector) {
        return propertyBySelector.containsKey(selector);
    }

    /** The field names, in order, for an error message that tells the caller what to use. */
    public String available() {
        return String.join(", ", propertyBySelector.keySet().stream().sorted().toList());
    }
}
