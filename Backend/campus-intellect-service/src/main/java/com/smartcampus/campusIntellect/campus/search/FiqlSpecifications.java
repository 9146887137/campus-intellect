package com.smartcampus.campusIntellect.campus.search;

import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a parsed filter into a {@link Specification}.
 *
 * <p>The value in a filter is always text; what it has to become depends on the column. The type
 * is taken from the criteria path rather than guessed from the text, so {@code status==ACTIVE}
 * becomes an enum, {@code establishedYear=gt=1990} a number, and {@code createdTime=ge=2026-01-01}
 * a date - and a value that cannot be converted is a 400 naming the field, not a database error.
 *
 * <p>Nothing here applies the tenant. That is the service's to add and a caller's never to name,
 * which is why {@code customerId} appears on no allow-list.
 */
public final class FiqlSpecifications {

    private FiqlSpecifications() {
        // Helpers only; nothing to construct.
    }

    /**
     * The specification for a filter.
     *
     * @param filter     the FIQL text; null or blank means no restriction
     * @param searchable the fields this list offers
     * @param <T>        the entity being searched
     * @return the specification, or null when the filter was empty
     * @throws InvalidFilterException if the filter cannot be parsed or names an unknown field
     */
    public static <T> Specification<T> from(String filter, SearchableFields searchable) {
        FiqlNode node = FiqlParser.parse(filter);
        if (node == null) {
            return null;
        }
        // Checked now, not when the query runs. A specification is a lambda, so an unknown field
        // inside one would otherwise surface halfway through a transaction - as a 500 from deep
        // in the persistence layer rather than a 400 naming the field the caller got wrong.
        checkSelectors(node, searchable);

        return (root, query, builder) -> toPredicate(node, root, builder, searchable);
    }

    /** Walks the tree and resolves every field name, so a bad one fails before the query is built. */
    private static void checkSelectors(FiqlNode node, SearchableFields searchable) {
        switch (node) {
            case FiqlNode.And and -> and.parts().forEach(part -> checkSelectors(part, searchable));
            case FiqlNode.Or or -> or.parts().forEach(part -> checkSelectors(part, searchable));
            case FiqlNode.Comparison comparison -> searchable.propertyFor(comparison.selector());
        }
    }

    private static <T> Predicate toPredicate(FiqlNode node, Root<T> root,
                                             CriteriaBuilder builder, SearchableFields searchable) {
        return switch (node) {
            case FiqlNode.And and -> builder.and(toPredicates(and.parts(), root, builder, searchable));
            case FiqlNode.Or or -> builder.or(toPredicates(or.parts(), root, builder, searchable));
            case FiqlNode.Comparison comparison -> toComparison(comparison, root, builder, searchable);
        };
    }

    private static <T> Predicate[] toPredicates(List<FiqlNode> parts, Root<T> root,
                                                CriteriaBuilder builder, SearchableFields searchable) {
        List<Predicate> predicates = new ArrayList<>(parts.size());
        for (FiqlNode part : parts) {
            predicates.add(toPredicate(part, root, builder, searchable));
        }
        return predicates.toArray(new Predicate[0]);
    }

    private static <T> Predicate toComparison(FiqlNode.Comparison comparison, Root<T> root,
                                              CriteriaBuilder builder, SearchableFields searchable) {
        Path<Object> path = pathTo(root, searchable.propertyFor(comparison.selector()));
        Class<?> type = path.getJavaType();
        String first = comparison.values().get(0);

        return switch (comparison.operator()) {
            case EQUAL -> equalOrLike(path, type, first, builder, comparison.selector(), false);
            case NOT_EQUAL -> equalOrLike(path, type, first, builder, comparison.selector(), true);
            case GREATER_THAN -> builder.greaterThan(comparable(path), comparableValue(type, first, comparison));
            case GREATER_OR_EQUAL -> builder.greaterThanOrEqualTo(comparable(path), comparableValue(type, first, comparison));
            case LESS_THAN -> builder.lessThan(comparable(path), comparableValue(type, first, comparison));
            case LESS_OR_EQUAL -> builder.lessThanOrEqualTo(comparable(path), comparableValue(type, first, comparison));
            case IN -> path.in(convertAll(type, comparison));
            case NOT_IN -> builder.not(path.in(convertAll(type, comparison)));
            case IS_NULL -> Boolean.parseBoolean(first) ? builder.isNull(path) : builder.isNotNull(path);
        };
    }

    /**
     * Equality, or a LIKE when the caller used a wildcard.
     *
     * <p>{@code name==*science*} is how FIQL says "contains", and a list that cannot do that is
     * a list people stop using. The match is case-insensitive, as a person searching a name
     * expects; an exact comparison is left to the database's own collation.
     */
    private static Predicate equalOrLike(Path<Object> path, Class<?> type, String value,
                                         CriteriaBuilder builder, String selector, boolean negated) {
        if (type == String.class && value.indexOf('*') >= 0) {
            Expression<String> lower = builder.lower(path.as(String.class));
            String pattern = value.replace('*', '%').toLowerCase();
            return negated ? builder.notLike(lower, pattern) : builder.like(lower, pattern);
        }

        Object converted = convert(type, value, selector);
        return negated ? builder.notEqual(path, converted) : builder.equal(path, converted);
    }

    /** Every value of a set operator, converted to the column's type. */
    private static List<Object> convertAll(Class<?> type, FiqlNode.Comparison comparison) {
        List<Object> values = new ArrayList<>(comparison.values().size());
        for (String value : comparison.values()) {
            values.add(convert(type, value, comparison.selector()));
        }
        return values;
    }

    /**
     * The value as the column's own type.
     *
     * <p>Every failure is reported against the field the caller named, because "ACTVIE is not a
     * status" is something they can fix and a constraint violation is not.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Class<?> type, String value, String selector) {
        try {
            if (type == String.class) {
                return value;
            }
            if (type.isEnum()) {
                return Enum.valueOf((Class<Enum>) type, value.toUpperCase());
            }
            if (type == Long.class || type == long.class) {
                return Long.valueOf(value);
            }
            if (type == Integer.class || type == int.class) {
                return Integer.valueOf(value);
            }
            if (type == Double.class || type == double.class) {
                return Double.valueOf(value);
            }
            if (type == BigDecimal.class) {
                return new BigDecimal(value);
            }
            if (type == Boolean.class || type == boolean.class) {
                return Boolean.valueOf(value);
            }
            if (type == LocalDate.class) {
                return LocalDate.parse(value);
            }
            if (type == LocalDateTime.class) {
                return toDateTime(value);
            }
        } catch (IllegalArgumentException | DateTimeParseException invalid) {
            throw new InvalidFilterException(
                    "'" + value + "' is not a valid value for " + selector + ".");
        }
        throw new InvalidFilterException(selector + " cannot be compared in a filter.");
    }

    /** A date on its own means the start of that day, so {@code =ge=2026-01-01} works. */
    private static LocalDateTime toDateTime(String value) {
        return value.length() == 10 ? LocalDate.parse(value).atStartOfDay() : LocalDateTime.parse(value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Expression<Comparable> comparable(Path<Object> path) {
        return (Expression<Comparable>) (Expression<?>) path;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Comparable comparableValue(Class<?> type, String value, FiqlNode.Comparison comparison) {
        Object converted = convert(type, value, comparison.selector());
        if (converted instanceof Comparable comparable) {
            return comparable;
        }
        throw new InvalidFilterException(comparison.selector() + " cannot be used with "
                + comparison.operator().symbol() + ".");
    }

    /**
     * The path to a property, following dots for a nested one.
     *
     * <p>Only properties the allow-list already approved reach here, so a dotted path cannot be
     * used to wander into an association the list does not offer.
     */
    private static <T> Path<Object> pathTo(Root<T> root, String property) {
        Path<Object> path = null;
        for (String part : property.split("\\.")) {
            path = path == null ? root.get(part) : path.get(part);
        }
        return path;
    }
}
