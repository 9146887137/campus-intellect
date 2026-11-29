/**
 * Parser for OpenUI Lang — the statement language an agent emits when generative UI
 * is enabled.
 *
 * A program is a list of `name = Expression` statements. `root` is the entry point.
 * References may be used before they are defined (hoisting), which is what lets the
 * shell render while the leaves are still streaming, so resolution is a second pass
 * over the whole program rather than inline.
 *
 *   root = Stack([intro, kpis])
 *   intro = Text("Execution-only holds 94% of AUM.")
 *   kpis = KpiCards([{ label: "AUM", value: "284 Cr" }])
 *
 * It is not JSON: arguments are positional, and `Stack([a], "row", "s")` is the only
 * accepted form — named arguments are a silent no-op in the language and are reported
 * as an error here instead, because a model that emits them produces a card that
 * looks right and renders wrong.
 */

/** A component call, after its references have been resolved. */
export interface OpenUiNode {
  type: string;
  args: OpenUiValue[];
}

export type OpenUiValue =
  | string
  | number
  | boolean
  | null
  | OpenUiNode
  | OpenUiValue[]
  | { [key: string]: OpenUiValue };

export interface OpenUiParseResult {
  root: OpenUiNode | null;
  errors: string[];
  /** Names defined but never reached from root — these would silently not render. */
  unreferenced: string[];
}

/** A reference to another statement, before resolution. */
interface Ref {
  __ref: string;
}

function isRef(value: unknown): value is Ref {
  return typeof value === 'object' && value !== null && '__ref' in (value as object);
}

export function isNode(value: unknown): value is OpenUiNode {
  return (
    typeof value === 'object' &&
    value !== null &&
    typeof (value as OpenUiNode).type === 'string' &&
    Array.isArray((value as OpenUiNode).args)
  );
}

/** Components the renderer knows. Anything else is reported rather than drawn. */
export const OPENUI_COMPONENTS = new Set([
  // Layout and shell
  'Stack',
  'Grid',
  'Section',
  'Tabs',
  'Toolbar',
  'Divider',
  'Text',
  'Callout',
  'Badge',
  'EmptyState',
  // Figures and records
  'Card',
  'KpiCards',
  'Table',
  'DataGrid',
  'ListView',
  'Timeline',
  'StatusGrid',
  // Controls
  'Button',
  'SearchBar',
  'FilterBar',
  'SegmentedControl',
  'DateRange',
  'Form',
  'SelectPrompt',
  'AskQuestion',
  // Charts
  'PieChart',
  'BarChart',
  'LineChart',
  'RankedBars',
  'Dumbbell',
  'Heatmap',
  'CalendarHeatmap',
  'TreeMap',
  'Funnel',
  'Gauge',
  'ScatterChart',
  'Waterfall',
  'ProgressList',
  'Chart',
]);

export function parseOpenUiLang(source: string): OpenUiParseResult {
  const errors: string[] = [];
  const statements = new Map<string, OpenUiValue>();

  let text = stripFences(source);

  const tokeniser = new Tokeniser(text);
  try {
    while (tokeniser.skipTrivia(), !tokeniser.atEnd()) {
      const name = tokeniser.readIdentifier();
      if (!name) {
        // Not a statement start — skip the line rather than abandoning the parse,
        // so one stray line does not lose a whole card.
        tokeniser.skipLine();
        continue;
      }
      tokeniser.skipTrivia();
      if (!tokeniser.consume('=')) {
        tokeniser.skipLine();
        continue;
      }
      tokeniser.skipTrivia();
      const value = tokeniser.readValue();
      statements.set(name, value as OpenUiValue);
    }
  } catch (e) {
    errors.push((e as Error).message);
  }

  errors.push(...tokeniser.errors);

  if (!statements.has('root')) {
    errors.push('No `root = Stack(...)` statement, which every program must define.');
    return { root: null, errors, unreferenced: [] };
  }

  const reached = new Set<string>(['root']);
  const resolving = new Set<string>();

  const resolve = (value: OpenUiValue): OpenUiValue => {
    if (isRef(value)) {
      const name = value.__ref;
      if (!statements.has(name)) {
        errors.push(`\`${name}\` is referenced but never defined.`);
        return null;
      }
      if (resolving.has(name)) {
        // A cycle would hang the renderer; name it and cut it.
        errors.push(`\`${name}\` refers to itself, directly or through another name.`);
        return null;
      }
      reached.add(name);
      resolving.add(name);
      const resolved = resolve(statements.get(name) as OpenUiValue);
      resolving.delete(name);
      return resolved;
    }
    if (Array.isArray(value)) {
      return value.map(resolve);
    }
    if (isNode(value)) {
      return { type: value.type, args: value.args.map(resolve) };
    }
    if (typeof value === 'object' && value !== null) {
      const out: { [key: string]: OpenUiValue } = {};
      for (const [key, inner] of Object.entries(value)) {
        out[key] = resolve(inner as OpenUiValue);
      }
      return out;
    }
    return value;
  };

  const root = resolve(statements.get('root') as OpenUiValue);

  for (const node of collectNodes(root)) {
    if (!OPENUI_COMPONENTS.has(node.type)) {
      errors.push(`\`${node.type}\` is not an OpenUI component.`);
    }
  }

  const unreferenced = [...statements.keys()].filter((name) => !reached.has(name));

  if (!isNode(root)) {
    errors.push('`root` must be a component call, normally `Stack([...])`.');
    return { root: null, errors, unreferenced };
  }

  return { root, errors, unreferenced };
}

function collectNodes(value: OpenUiValue, out: OpenUiNode[] = []): OpenUiNode[] {
  if (isNode(value)) {
    out.push(value);
    value.args.forEach((arg) => collectNodes(arg, out));
  } else if (Array.isArray(value)) {
    value.forEach((item) => collectNodes(item, out));
  } else if (typeof value === 'object' && value !== null) {
    Object.values(value).forEach((item) => collectNodes(item as OpenUiValue, out));
  }
  return out;
}

/**
 * Models sometimes wrap the program in a Markdown fence despite being told not to.
 * Rejecting that would show the reader a parse error over a formatting habit.
 */
function stripFences(source: string): string {
  const trimmed = source.trim();
  if (!trimmed.startsWith('```')) {
    return trimmed;
  }
  const withoutOpen = trimmed.replace(/^```[a-zA-Z-]*\s*\n?/, '');
  return withoutOpen.replace(/\n?```\s*$/, '').trim();
}

class Tokeniser {
  readonly errors: string[] = [];
  private pos = 0;

  constructor(private readonly src: string) {}

  atEnd(): boolean {
    return this.pos >= this.src.length;
  }

  /** Whitespace and `//` or `#` comments. */
  skipTrivia(): void {
    for (;;) {
      while (!this.atEnd() && /\s/.test(this.src[this.pos])) {
        this.pos++;
      }
      if (this.src.startsWith('//', this.pos) || this.src[this.pos] === '#') {
        this.skipLine();
        continue;
      }
      return;
    }
  }

  skipLine(): void {
    while (!this.atEnd() && this.src[this.pos] !== '\n') {
      this.pos++;
    }
    this.pos++;
  }

  consume(char: string): boolean {
    if (this.src[this.pos] === char) {
      this.pos++;
      return true;
    }
    return false;
  }

  readIdentifier(): string | null {
    const match = /^[A-Za-z_][A-Za-z0-9_]*/.exec(this.src.slice(this.pos));
    if (!match) {
      return null;
    }
    this.pos += match[0].length;
    return match[0];
  }

  readValue(): OpenUiValue | Ref {
    this.skipTrivia();
    const char = this.src[this.pos];

    if (char === '"' || char === "'") {
      return this.readString();
    }
    if (char === '[') {
      return this.readArray();
    }
    if (char === '{') {
      return this.readObject();
    }
    if (char === '-' || (char >= '0' && char <= '9')) {
      return this.readNumber();
    }

    const identifier = this.readIdentifier();
    if (identifier === null) {
      this.errors.push(`Unexpected character '${char ?? 'end of input'}'.`);
      this.pos++;
      return null;
    }
    if (identifier === 'true') return true;
    if (identifier === 'false') return false;
    if (identifier === 'null') return null;

    this.skipTrivia();
    if (this.src[this.pos] === '(') {
      return this.readCall(identifier);
    }
    // A bare identifier is a reference to another statement.
    return { __ref: identifier };
  }

  private readCall(type: string): OpenUiNode {
    this.pos++; // (
    const args: OpenUiValue[] = [];
    for (;;) {
      this.skipTrivia();
      if (this.atEnd()) {
        this.errors.push(`\`${type}(\` is never closed.`);
        break;
      }
      if (this.consume(')')) {
        break;
      }
      if (this.consume(',')) {
        continue;
      }
      const before = this.pos;
      const value = this.readValue();

      // Catch the named-argument form, which the language ignores silently.
      this.skipTrivia();
      if (this.src[this.pos] === ':' && isRef(value)) {
        this.pos++;
        this.errors.push(
          `\`${type}\` was given a named argument '${(value as Ref).__ref}:'. ` +
            `OpenUI arguments are positional.`
        );
        args.push(this.readValue() as OpenUiValue);
        continue;
      }

      args.push(value as OpenUiValue);
      if (this.pos === before) {
        // No progress: bail rather than spin.
        this.pos++;
      }
    }
    return { type, args };
  }

  private readArray(): OpenUiValue[] {
    this.pos++; // [
    const items: OpenUiValue[] = [];
    for (;;) {
      this.skipTrivia();
      if (this.atEnd()) {
        this.errors.push('An array is never closed.');
        break;
      }
      if (this.consume(']')) {
        break;
      }
      if (this.consume(',')) {
        continue;
      }
      const before = this.pos;
      items.push(this.readValue() as OpenUiValue);
      if (this.pos === before) {
        this.pos++;
      }
    }
    return items;
  }

  private readObject(): { [key: string]: OpenUiValue } {
    this.pos++; // {
    const out: { [key: string]: OpenUiValue } = {};
    for (;;) {
      this.skipTrivia();
      if (this.atEnd()) {
        this.errors.push('An object is never closed.');
        break;
      }
      if (this.consume('}')) {
        break;
      }
      if (this.consume(',')) {
        continue;
      }
      let key: string | null;
      if (this.src[this.pos] === '"' || this.src[this.pos] === "'") {
        key = this.readString();
      } else {
        key = this.readIdentifier();
      }
      if (key === null) {
        this.pos++;
        continue;
      }
      this.skipTrivia();
      if (!this.consume(':')) {
        this.errors.push(`Object key '${key}' has no value.`);
        continue;
      }
      out[key] = this.readValue() as OpenUiValue;
    }
    return out;
  }

  private readString(): string {
    const quote = this.src[this.pos];
    this.pos++;
    let out = '';
    while (!this.atEnd() && this.src[this.pos] !== quote) {
      if (this.src[this.pos] === '\\') {
        this.pos++;
        const escaped = this.src[this.pos];
        out +=
          escaped === 'n' ? '\n' : escaped === 't' ? '\t' : escaped === 'r' ? '\r' : escaped;
        this.pos++;
        continue;
      }
      out += this.src[this.pos];
      this.pos++;
    }
    this.pos++; // closing quote
    return out;
  }

  private readNumber(): number {
    const match = /^-?\d+(\.\d+)?([eE][+-]?\d+)?/.exec(this.src.slice(this.pos));
    if (!match) {
      this.pos++;
      return 0;
    }
    this.pos += match[0].length;
    return Number(match[0]);
  }
}
