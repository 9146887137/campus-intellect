package com.smartcampus.campusIntellect.campus.search;

/**
 * The comparisons a filter may use.
 *
 * <p>FIQL spells its operators between equals signs - {@code =gt=} rather than {@code >} - so
 * that a filter survives being put in a URL without escaping. The plain symbols are accepted as
 * well, because people type them.
 */
public enum FiqlOperator {

    /** Equal. A value containing {@code *} becomes a LIKE, so {@code name==*science*} works. */
    EQUAL("=="),

    NOT_EQUAL("!="),

    GREATER_THAN("=gt="),

    GREATER_OR_EQUAL("=ge="),

    LESS_THAN("=lt="),

    LESS_OR_EQUAL("=le="),

    /** One of a list: {@code status=in=(ACTIVE,INACTIVE)}. */
    IN("=in="),

    /** None of a list. */
    NOT_IN("=out="),

    /** {@code hodStaffId=isnull=true}, or false for the opposite. */
    IS_NULL("=isnull=");

    private final String symbol;

    FiqlOperator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }
}
