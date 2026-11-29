package com.smartcampus.campusIntellect.campus.search;

import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a FIQL filter into a {@link FiqlNode} tree.
 *
 * <p>Recursive descent over the string, which is the shape of the grammar:
 *
 * <pre>
 *   expression := orGroup
 *   orGroup    := andGroup ( ',' andGroup )*
 *   andGroup   := term ( ';' term )*
 *   term       := '(' expression ')' | comparison
 *   comparison := selector operator ( '(' value (',' value)* ')' | value )
 * </pre>
 *
 * <p>Comma binds looser than semicolon, as FIQL says: {@code a==1;b==2,c==3} is "(a and b) or
 * c". Brackets override that.
 *
 * <p>Hand-written rather than pulled in: the grammar is a page long, and a parser in the build
 * is one fewer dependency to keep current in a service that already pins three for their
 * transitive conflicts.
 *
 * <p>This stage knows nothing about entities. It turns text into a tree and rejects text that is
 * not a tree; whether {@code name} is a field anyone may filter on is the next stage's business.
 */
public final class FiqlParser {

    private final String input;
    private int position;

    private FiqlParser(String input) {
        this.input = input;
        this.position = 0;
    }

    /**
     * Parses a filter.
     *
     * @param filter the FIQL text; null or blank means no filter
     * @return the tree, or null when there was nothing to parse
     * @throws InvalidFilterException if the text is not valid FIQL
     */
    public static FiqlNode parse(String filter) {
        if (filter == null || filter.isBlank()) {
            return null;
        }
        FiqlParser parser = new FiqlParser(filter.trim());
        FiqlNode node = parser.expression();
        parser.expectEnd();
        return node;
    }

    private FiqlNode expression() {
        List<FiqlNode> parts = new ArrayList<>();
        parts.add(andGroup());

        while (consumeIf(',')) {
            parts.add(andGroup());
        }
        return parts.size() == 1 ? parts.get(0) : new FiqlNode.Or(parts);
    }

    private FiqlNode andGroup() {
        List<FiqlNode> parts = new ArrayList<>();
        parts.add(term());

        while (consumeIf(';')) {
            parts.add(term());
        }
        return parts.size() == 1 ? parts.get(0) : new FiqlNode.And(parts);
    }

    private FiqlNode term() {
        skipSpace();
        if (consumeIf('(')) {
            FiqlNode inner = expression();
            expect(')');
            return inner;
        }
        return comparison();
    }

    private FiqlNode comparison() {
        String selector = selector();
        FiqlOperator operator = operator();
        List<String> values = values(operator);
        return new FiqlNode.Comparison(selector, operator, values);
    }

    /** A field name: letters, digits, underscores and dots for a nested one. */
    private String selector() {
        skipSpace();
        int start = position;

        while (position < input.length() && isSelectorCharacter(input.charAt(position))) {
            position++;
        }
        if (position == start) {
            throw new InvalidFilterException(
                    "Expected a field name at position " + start + " of the filter.");
        }
        return input.substring(start, position);
    }

    /** The longest operator that matches here, so {@code =ge=} is not read as {@code =}. */
    private FiqlOperator operator() {
        skipSpace();
        for (FiqlOperator candidate : LONGEST_FIRST) {
            if (input.startsWith(candidate.symbol(), position)) {
                position += candidate.symbol().length();
                return candidate;
            }
        }
        for (var alias : ALIASES) {
            if (input.startsWith(alias.text(), position)) {
                position += alias.text().length();
                return alias.operator();
            }
        }
        throw new InvalidFilterException(
                "Expected a comparison such as == or =gt= at position " + position + " of the filter.");
    }

    /** One value, or a bracketed list for the set operators. */
    private List<String> values(FiqlOperator operator) {
        skipSpace();
        if (consumeIf('(')) {
            List<String> values = new ArrayList<>();
            do {
                values.add(value());
            } while (consumeIf(','));
            expect(')');
            return values;
        }

        if (operator == FiqlOperator.IN || operator == FiqlOperator.NOT_IN) {
            throw new InvalidFilterException(
                    operator.symbol() + " needs a bracketed list, such as status=in=(ACTIVE,INACTIVE).");
        }
        return List.of(value());
    }

    /**
     * One value.
     *
     * <p>Quoted when it contains a separator: {@code name=='Computer Science, Part 1'}. Unquoted
     * values run to the next separator, bracket or end.
     */
    private String value() {
        skipSpace();
        if (position < input.length() && (input.charAt(position) == '\'' || input.charAt(position) == '"')) {
            return quotedValue(input.charAt(position));
        }

        int start = position;
        while (position < input.length() && !isSeparator(input.charAt(position))) {
            position++;
        }
        String value = input.substring(start, position).trim();

        if (value.isEmpty()) {
            throw new InvalidFilterException("Expected a value at position " + start + " of the filter.");
        }
        return value;
    }

    private String quotedValue(char quote) {
        position++;
        StringBuilder value = new StringBuilder();

        while (position < input.length() && input.charAt(position) != quote) {
            // A backslash escapes the next character, so a quote can appear inside a value.
            if (input.charAt(position) == '\\' && position + 1 < input.length()) {
                position++;
            }
            value.append(input.charAt(position));
            position++;
        }

        if (position >= input.length()) {
            throw new InvalidFilterException("A quoted value in the filter was never closed.");
        }
        position++;
        return value.toString();
    }

    private boolean isSelectorCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_' || character == '.';
    }

    private boolean isSeparator(char character) {
        return character == ';' || character == ',' || character == ')' || character == '(';
    }

    private boolean consumeIf(char expected) {
        skipSpace();
        if (position < input.length() && input.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(char expected) {
        if (!consumeIf(expected)) {
            throw new InvalidFilterException(
                    "Expected '" + expected + "' at position " + position + " of the filter.");
        }
    }

    private void expectEnd() {
        skipSpace();
        if (position < input.length()) {
            throw new InvalidFilterException(
                    "The filter has unexpected text from position " + position + ".");
        }
    }

    private void skipSpace() {
        while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
            position++;
        }
    }

    /**
     * The FIQL operators, longest symbol first.
     *
     * <p>Order matters: {@code ==} would otherwise swallow the start of nothing, but {@code =in=}
     * and {@code =isnull=} share a prefix, and a shorter match would leave the rest as a value.
     */
    private static final FiqlOperator[] LONGEST_FIRST = {
        FiqlOperator.IS_NULL, FiqlOperator.NOT_IN, FiqlOperator.IN,
        FiqlOperator.GREATER_OR_EQUAL, FiqlOperator.LESS_OR_EQUAL,
        FiqlOperator.GREATER_THAN, FiqlOperator.LESS_THAN,
        FiqlOperator.NOT_EQUAL, FiqlOperator.EQUAL,
    };

    /** The plain symbols people type, mapped to the FIQL ones. */
    private record Alias(String text, FiqlOperator operator) {
    }

    private static final Alias[] ALIASES = {
        new Alias(">=", FiqlOperator.GREATER_OR_EQUAL),
        new Alias("<=", FiqlOperator.LESS_OR_EQUAL),
        new Alias(">", FiqlOperator.GREATER_THAN),
        new Alias("<", FiqlOperator.LESS_THAN),
    };
}
