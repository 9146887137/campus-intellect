/**
 * Builds FIQL filters for the campus API.
 *
 * The server takes one filter language across every list, which is a good
 * deal for the server and an awkward one for a screen with a search box and a
 * dropdown. This turns those back into a filter, in one place, so no page
 * writes string concatenation of its own - and so the escaping is done right
 * once rather than forgotten four times.
 */

/** One condition. A null or empty value means "no condition", and is dropped. */
export interface FiqlTerm {
  field: string;
  operator?: '==' | '!=' | '=gt=' | '=ge=' | '=lt=' | '=le=';
  value: string | number | null | undefined;
  /** Wraps the value in asterisks, for a "contains" match on text. */
  contains?: boolean;
}

/**
 * Quotes a value when it needs it.
 *
 * A value with a space, a semicolon or a comma in it would otherwise end the
 * term early and the rest would be read as another condition - which at best
 * fails and at worst filters on something nobody asked for.
 */
function quote(value: string): string {
  if (!/[\s;,()'"]/.test(value)) {
    return value;
  }
  return `'${value.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}'`;
}

/** One term as text, or null when there is nothing to filter on. */
function toText(term: FiqlTerm): string | null {
  if (term.value === null || term.value === undefined || term.value === '') {
    return null;
  }
  const operator = term.operator ?? '==';
  const raw = String(term.value).trim();
  if (raw === '') {
    return null;
  }

  const value = term.contains ? `*${raw}*` : raw;
  return `${term.field}${operator}${quote(value)}`;
}

/**
 * Joins the terms that have values with AND.
 *
 * @param terms the conditions, any of which may be empty
 * @returns the filter, or undefined when nothing was given - which the API
 *          reads as "no restriction beyond the institute"
 */
export function fiqlAnd(...terms: FiqlTerm[]): string | undefined {
  const parts = terms.map(toText).filter((part): part is string => part !== null);
  return parts.length === 0 ? undefined : parts.join(';');
}

/**
 * Joins the terms that have values with OR, bracketed so it can be ANDed with
 * something else without changing what it means.
 */
export function fiqlOr(...terms: FiqlTerm[]): string | undefined {
  const parts = terms.map(toText).filter((part): part is string => part !== null);
  if (parts.length === 0) {
    return undefined;
  }
  return parts.length === 1 ? parts[0] : `(${parts.join(',')})`;
}

/** Joins filters that are already built, dropping the empty ones. */
export function fiqlAll(...filters: (string | undefined)[]): string | undefined {
  const parts = filters.filter((part): part is string => !!part);
  return parts.length === 0 ? undefined : parts.join(';');
}
