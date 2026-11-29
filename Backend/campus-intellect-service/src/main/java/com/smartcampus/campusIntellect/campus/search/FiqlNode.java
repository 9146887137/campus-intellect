package com.smartcampus.campusIntellect.campus.search;

import java.util.List;

/**
 * A parsed filter, as a tree.
 *
 * <p>A tree rather than a flat list because FIQL has precedence and brackets:
 * {@code status==ACTIVE;(code==CS*,code==EE*)} means something different from the same terms in
 * a row, and flattening it would quietly change the question.
 *
 * <p>Sealed, so the translator that walks it cannot forget a case - adding a node type without
 * handling it is a compile error rather than a filter that silently matches everything.
 */
public sealed interface FiqlNode {

    /** Every part must match. */
    record And(List<FiqlNode> parts) implements FiqlNode {
    }

    /** Any part may match. */
    record Or(List<FiqlNode> parts) implements FiqlNode {
    }

    /**
     * One comparison: a field, an operator, and what to compare against.
     *
     * @param selector the field as the caller named it, before the allow-list maps it
     * @param operator what to do with the values
     * @param values   one value, or several for {@code =in=} and {@code =out=}
     */
    record Comparison(String selector, FiqlOperator operator, List<String> values) implements FiqlNode {
    }
}
