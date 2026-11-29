import { CommonModule } from '@angular/common';
import {
  Component,
  DestroyRef,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  effect,
  inject,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { HighchartsChartModule } from 'highcharts-angular';
import { ThemeService } from './theme-preference.service';
import * as HighchartsNs from 'highcharts';
import type * as Highcharts from 'highcharts';
// Series types the dense visuals need. Each module registers itself against the
// instance `highcharts` resolves to, so a bare side-effect import is enough — but it
// has to happen at module scope, before the first chart is built.
// `highcharts-more` comes first: it carries gauge, waterfall and bubble, and
// solid-gauge extends it.
import 'highcharts/highcharts-more';
import 'highcharts/modules/heatmap';
import 'highcharts/modules/treemap';
import 'highcharts/modules/funnel';
import 'highcharts/modules/solid-gauge';
import {
  OpenUiNode,
  OpenUiValue,
  isNode,
  parseOpenUiLang,
} from './openui-lang.parser';

/** A form or prompt submission the host turns into the next user message. */
export interface OpenUiSubmission {
  action: string;
  values?: Record<string, unknown>;
}

interface Field {
  name: string;
  label: string;
  type: string;
  placeholder?: string;
  options?: string[];
  required?: boolean;
  value?: unknown;
}

/** Design tokens as literal colours, for anything Highcharts has to be handed. */
interface ThemeTokens {
  text: string;
  textSecondary: string;
  textMuted: string;
  border: string;
  borderStrong: string;
  surface: string;
  surfaceSunken: string;
  accent: string;
  success: string;
  warning: string;
  danger: string;
  info: string;
  /** Identity: one hue per category, in a fixed order. */
  categorical: string[];
  /** Magnitude: one hue, low to high. */
  sequential: string[];
  /** Polarity: two opposite hues around a neutral that reads as nothing. */
  diverging: { low: string; mid: string; high: string };
}

/** A DataGrid column, after its optional keys have been defaulted. */
interface GridColumn {
  key: string;
  label: string;
  type: string;
  /** Logical alignment, so a right-aligned column mirrors under dir="rtl". */
  align: 'start' | 'end';
  width: string;
  sortable: boolean;
  filterable: boolean;
  sticky: boolean;
  hint: string;
}

/** One rendered cell: the text to show plus whatever colours it. */
interface GridCell {
  text: string;
  /** '' when the cell carries no tone, otherwise success | warning | danger | info. */
  tone: string;
  type: string;
  /** Sparkline polyline points, '' when this is not a spark cell. */
  spark: string;
  trend: string;
}

interface GridRow {
  cells: GridCell[];
  /** A row action makes the row clickable, with a Button's meaning. */
  action: string;
}

/**
 * A filter, both its definition and the reader's current choice.
 *
 * One shape covers all five types rather than a discriminated union, because the
 * template switches on `type` anyway and a filter that arrives with a preset of the
 * wrong shape should still render as an empty control instead of throwing.
 */
interface SurfaceFilter {
  name: string;
  label: string;
  type: string;
  options: string[];
  hint: string;
  /** select: the chosen option, '' for all. */
  value: string;
  /** multi: option -> chosen. */
  chosen: Record<string, boolean>;
  /** range: numeric bounds, as typed. */
  min: string;
  max: string;
  /** date: inclusive bounds, as typed. */
  from: string;
  to: string;
  /** toggle. */
  on: boolean;
}

/** Everything the DataGrid template reads, recomputed only when a control changes. */
interface GridView {
  title: string;
  caption: string;
  emptyText: string;
  columns: GridColumn[];
  rows: GridRow[];
  totals: GridCell[];
  showTotals: boolean;
  search: boolean;
  searchPlaceholder: string;
  query: string;
  filters: SurfaceFilter[];
  /** Whether any filter or the search box is narrowing the rows. */
  filtered: boolean;
  export: boolean;
  dense: boolean;
  matched: number;
  total: number;
  page: number;
  pages: number;
  sortKey: string;
  sortDir: 'asc' | 'desc';
  malformed: boolean;
}

interface ListItem {
  title: string;
  subtitle: string;
  value: string;
  meta: string;
  icon: string;
  status: string;
  tone: string;
  trend: string;
  spark: string;
  action: string;
  /** The value of the `groupBy` key, '' when the list is not grouped. */
  group: string;
}

/**
 * One KPI tile, after its optional keys have been defaulted.
 *
 * Built once per node rather than read through `text(tile, 'spark')` in the
 * template: the sparkline is a computed polyline, and a method call in a binding
 * would recompute it on every change-detection pass and hand `trackBy` a new
 * string each time.
 */
interface KpiTile {
  label: string;
  value: string;
  icon: string;
  change: string;
  trend: string;
  /**
   * Whether the delta is good news: 'good', 'bad', or '' when the item did not
   * say which direction is good. Kept apart from `trend`, which stays a
   * direction and draws the arrow.
   */
  deltaTone: string;
  hint: string;
  /** Polyline points for the 12-point trend, '' when no spark was given. */
  spark: string;
  /** The last point, so the current period can be marked on the line. */
  sparkDotX: number;
  sparkDotY: number;
  action: string;
}

interface ListGroup {
  label: string;
  items: ListItem[];
}

interface ListViewModel {
  title: string;
  search: boolean;
  query: string;
  dense: boolean;
  emptyText: string;
  groups: ListGroup[];
  matched: number;
  malformed: boolean;
}

/**
 * Draws an OpenUI Lang program.
 *
 * <p>Recursive: a Stack renders child `maip-openui-renderer` elements. Every visual is
 * built from the design tokens, read through `getComputedStyle` rather than passed as
 * `var(--maip-*)`, because Highcharts does not resolve CSS custom properties and
 * silently paints a series black when handed one.
 */
@Component({
  selector: 'maip-openui-renderer',
  standalone: true,
  /* Everything the template reaches for. The component recurses - a Stack
     renders its children through itself - so it imports itself by way of
     being standalone, and Angular resolves that at runtime. */
  imports: [CommonModule, FormsModule, HighchartsChartModule, MatIconModule],
  templateUrl: './openui-renderer.component.html',
  styleUrls: ['./openui-renderer.component.scss'],
})
export class OpenUiRendererComponent implements OnChanges {
  /** OpenUI Lang source. Takes precedence over `node`. */
  @Input() source?: string | null;

  /** An already-parsed node, used when this instance is a nested child. */
  @Input() node?: OpenUiNode | null;

  /** Stack passes its own direction and gap down to each child. */
  @Input() direction: 'row' | 'column' = 'column';

  @Output() submit = new EventEmitter<OpenUiSubmission>();

  /** The template binds this to <highcharts-chart>. */
  readonly Highcharts: typeof HighchartsNs = HighchartsNs;

  /** Parse problems, shown to the reader rather than swallowed. */
  errors: string[] = [];
  unreferenced: string[] = [];

  rootNode: OpenUiNode | null = null;

  /**
   * Chart options, built once per node.
   *
   * Binding `[options]` to a method call hands highcharts-angular a brand-new object
   * on every change-detection pass. With `oneToOne` that is a rebuild per pass, and
   * the chart ends up drawn into a container it is also busy replacing — the visible
   * symptom is a titled chart with no plotted series. Computing it here gives the
   * binding a stable reference.
   */
  chartOptions: Highcharts.Options | null = null;

  /** Field values for Form nodes, keyed by form name then field name. */
  readonly formState: Record<string, Record<string, unknown>> = {};
  /** Chosen option for each SelectPrompt, keyed by its label. */
  readonly selectState: Record<string, string> = {};

  private theme: ThemeTokens = OpenUiRendererComponent.readTheme();

  private readonly themeService = inject(ThemeService);

  constructor() {
    // Chart colours are literal values read off the document, so they do not
    // follow a theme switch the way CSS does — the chart would keep last theme's
    // text and background until the next input change. Repaint on both signals:
    // the stored preference, and the OS scheme when the preference is 'system'.
    effect(() => {
      this.themeService.preference();
      this.repaint();
    });

    const destroyRef = inject(DestroyRef);

    const media = window.matchMedia?.('(prefers-color-scheme: dark)');
    if (media) {
      const onChange = () => this.repaint();
      media.addEventListener('change', onChange);
      destroyRef.onDestroy(() => media.removeEventListener('change', onChange));
    }

    // The signal covers the theme toggle, but `data-theme` is a plain attribute on
    // <html> and anything may set it — a deep link, another component, a test.
    // Watching the attribute itself means the chart can never be left painted in the
    // other theme's colours, which is invisible text rather than an obvious fault.
    const observer = new MutationObserver(() => this.repaint());
    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ['data-theme'],
    });
    destroyRef.onDestroy(() => observer.disconnect());
  }

  /** Re-read the tokens and rebuild anything that baked a colour in. */
  private repaint(): void {
    this.theme = OpenUiRendererComponent.readTheme();
    if (this.rootNode) {
      this.chartOptions = this.buildChartOptions(this.rootNode);
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['source'] || changes['node']) {
      this.theme = OpenUiRendererComponent.readTheme();
      this.build();
    }
  }

  private build(): void {
    this.errors = [];
    this.unreferenced = [];

    if (this.node) {
      this.adopt(this.node);
      return;
    }
    if (!this.source || !this.source.trim()) {
      this.adopt(null);
      return;
    }
    const result = parseOpenUiLang(this.source);
    this.errors = result.errors;
    this.unreferenced = result.unreferenced;
    this.adopt(result.root);
  }

  /**
   * Point this instance at a new root node.
   *
   * Every surface that holds reader state — a grid's filters, a list's search box,
   * the open tab — is reset here rather than carried over, because a new node is a
   * new answer: keeping the last grid's page would show page 4 of three rows.
   */
  private adopt(node: OpenUiNode | null): void {
    this.rootNode = node;
    this.chartOptions = node ? this.buildChartOptions(node) : null;
    this.gridView = null;
    this.listView = null;
    this.kpiTiles = [];
    this.barFilters = [];
    this.activeTab = 0;
    this.controlValue = '';
    this.controlScope = '';
    this.segmentValue = '';
    this.rangeFrom = '';
    this.rangeTo = '';

    if (!node) {
      return;
    }
    switch (node.type) {
      case 'KpiCards':
        this.initKpis(node);
        break;
      case 'DataGrid':
        this.initGrid(node);
        break;
      case 'ListView':
        this.initList(node);
        break;
      case 'Tabs':
        this.initTabs(node);
        break;
      case 'FilterBar':
        this.barFilters = this.buildFilters(this.rows(node, 0));
        break;
      case 'SegmentedControl':
      case 'DateRange':
        this.segmentValue = this.str(node, 2);
        break;
      default:
        break;
    }
  }

  /** Options for a chart node, or null when this node is not a chart. */
  private buildChartOptions(node: OpenUiNode): Highcharts.Options | null {
    switch (node.type) {
      case 'PieChart':
        return this.pieOptions(node);
      case 'BarChart':
        return this.barOptions(node);
      case 'LineChart':
        return this.lineOptions(node);
      case 'Chart':
        return this.rawOptions(node);
      case 'Heatmap':
        return this.heatmapOptions(node);
      case 'CalendarHeatmap':
        return this.calendarOptions(node);
      case 'TreeMap':
        return this.treeMapOptions(node);
      case 'Funnel':
        return this.funnelOptions(node);
      case 'Gauge':
        return this.gaugeOptions(node);
      case 'ScatterChart':
        return this.scatterOptions(node);
      case 'Waterfall':
        return this.waterfallOptions(node);
      default:
        return null;
    }
  }

  // --- argument access -----------------------------------------------------
  //
  // Arguments are positional and optional ones may be omitted from the end, so
  // every read is defensive: a model that sends six arguments where the renderer
  // expects four should still produce a card.

  arg(node: OpenUiNode, index: number): OpenUiValue | undefined {
    return node.args[index];
  }

  str(node: OpenUiNode, index: number, fallback = ''): string {
    const value = node.args[index];
    return typeof value === 'string' ? value : fallback;
  }

  num(node: OpenUiNode, index: number, fallback = 0): number {
    const value = node.args[index];
    return typeof value === 'number' ? value : fallback;
  }

  bool(node: OpenUiNode, index: number, fallback = false): boolean {
    const value = node.args[index];
    return typeof value === 'boolean' ? value : fallback;
  }

  list(node: OpenUiNode, index: number): OpenUiValue[] {
    const value = node.args[index];
    return Array.isArray(value) ? value : [];
  }

  /** Child nodes of a Stack, skipping anything that is not a component. */
  children(node: OpenUiNode): OpenUiNode[] {
    return this.nodes(node, 0);
  }

  /** Component calls in a positional argument, skipping non-components. */
  nodes(node: OpenUiNode, index: number): OpenUiNode[] {
    return this.list(node, index).filter(isNode);
  }

  rows(node: OpenUiNode, index: number): Record<string, OpenUiValue>[] {
    return this.list(node, index).filter(
      (item): item is Record<string, OpenUiValue> =>
        typeof item === 'object' && item !== null && !Array.isArray(item) && !isNode(item)
    );
  }

  /**
   * Whether a block was handed items it cannot read.
   *
   * A model that writes `KpiCards([Text("48,213")])` instead of
   * `KpiCards([{ label, value }])` produces a block whose rows all filter out. Drawing
   * an empty grid would read as the agent having found nothing, when in fact it found
   * the number and described it in the wrong shape — so the template says so instead.
   */
  malformed(node: OpenUiNode, index: number): boolean {
    const supplied = this.list(node, index);
    return supplied.length > 0 && this.rows(node, index).length === 0;
  }

  /** String cells of a Table row, coerced so a number does not render blank. */
  cells(row: OpenUiValue): string[] {
    if (!Array.isArray(row)) {
      return [];
    }
    return row.map((cell) => (cell === null || cell === undefined ? '' : String(cell)));
  }

  stringList(node: OpenUiNode, index: number): string[] {
    return this.list(node, index).map((item) => String(item ?? ''));
  }

  /**
   * A trailing `options` object, or an empty one.
   *
   * Rule 6 of the language: the last argument of DataGrid and ListView is the one
   * place names appear. Anything else there is ignored rather than reported, because
   * a half-written object arrives on nearly every streaming frame.
   */
  obj(node: OpenUiNode, index: number): Record<string, OpenUiValue> {
    return this.objOf(node.args[index]);
  }

  private objOf(value: OpenUiValue | undefined): Record<string, OpenUiValue> {
    return typeof value === 'object' && value !== null && !Array.isArray(value) && !isNode(value)
      ? (value as Record<string, OpenUiValue>)
      : {};
  }

  private textOf(value: OpenUiValue | undefined): string {
    return value === null || value === undefined ? '' : String(value);
  }

  text(row: Record<string, OpenUiValue>, key: string, fallback = ''): string {
    const value = row[key];
    return value === null || value === undefined ? fallback : String(value);
  }

  n(row: Record<string, OpenUiValue>, key: string): number {
    const value = row[key];
    return typeof value === 'number' ? value : Number(value ?? 0) || 0;
  }

  // --- RankedBars ----------------------------------------------------------

  /**
   * Rows sorted largest first with a width relative to the biggest value, so the
   * bars are comparable without an axis.
   */
  rankedRows(node: OpenUiNode): {
    name: string;
    value: number;
    text: string;
    share: string;
    pct: number;
    color: string;
  }[] {
    const limit = this.num(node, 3, 0);
    let rows = this.rows(node, 1).map((row) => ({
      name: this.text(row, 'name'),
      value: this.n(row, 'value'),
      share: OpenUiRendererComponent.shareText(row['share']),
    }));
    rows.sort((a, b) => b.value - a.value);
    if (limit > 0) {
      rows = rows.slice(0, limit);
    }
    const max = rows.reduce((acc, row) => Math.max(acc, Math.abs(row.value)), 0) || 1;
    // One series of nominal things, so one colour for every bar.
    //
    // This used to walk the categorical palette, a colour per row. That reads as
    // seven kinds of thing when it is one measure across seven names, and it
    // double-encodes rank — which the length of the bar and the sort order both
    // already carry — onto the only channel left for identity. Rank also moves:
    // colour-by-position means a row that climbs one place changes colour, so a
    // reader who learnt "invoice-lookup is the blue one" is misled on the next
    // answer.
    const colour = this.theme.categorical[0];
    return rows.map((row) => ({
      ...row,
      text: OpenUiRendererComponent.grouped(row.value),
      pct: Math.max(1, Math.round((Math.abs(row.value) / max) * 100)),
      color: colour,
    }));
  }

  /**
   * A `share` as the text to print.
   *
   * The language documents share as optional and the prompt's own worked example
   * writes it as `"65%"`, a string — which the numeric read turned into 0, so a
   * correctly-written program printed "0%" beside every bar. Both forms are
   * accepted now, and anything already carrying its own unit is left alone rather
   * than having a second `%` appended.
   */
  private static shareText(raw: OpenUiValue | undefined): string {
    if (raw === undefined || raw === null || raw === '') {
      return '';
    }
    if (typeof raw === 'number') {
      return Number.isFinite(raw) ? `${OpenUiRendererComponent.GROUPED.format(raw)}%` : '';
    }
    const text = String(raw).trim();
    if (!text) {
      return '';
    }
    return /[%a-z]$/i.test(text) ? text : `${text}%`;
  }

  dumbbellRows(node: OpenUiNode): {
    name: string;
    a: number;
    b: number;
    aText: string;
    bText: string;
    gapText: string;
    aPct: number;
    bPct: number;
  }[] {
    const rows = this.rows(node, 1).map((row) => ({
      name: this.text(row, 'name'),
      a: this.n(row, 'a'),
      b: this.n(row, 'b'),
    }));
    const max =
      rows.reduce((acc, row) => Math.max(acc, Math.abs(row.a), Math.abs(row.b)), 0) || 1;
    return rows.map((row) => {
      const gap = row.b - row.a;
      return {
        ...row,
        aText: OpenUiRendererComponent.grouped(row.a),
        bText: OpenUiRendererComponent.grouped(row.b),
        // The gap between the two markers IS the finding a dumbbell is drawn for,
        // so it is printed rather than left to the reader to subtract.
        gapText: `${gap > 0 ? '+' : ''}${OpenUiRendererComponent.grouped(gap)}`,
        aPct: Math.round((Math.abs(row.a) / max) * 100),
        bPct: Math.round((Math.abs(row.b) / max) * 100),
      };
    });
  }

  // --- charts --------------------------------------------------------------

  /**
   * Part-to-whole.
   *
   * The share each slice carries is read off a legend down the side rather than
   * labels orbiting the ring. Radial labels have to be placed around a circle, so
   * they collide the moment two slices are thin, and Highcharts answers a
   * collision by drawing a connector line out into the margin — which is why a
   * donut with a long tail ends up as a spider. In a column the names left-align,
   * the percentages right-align into a readable stack, and the figure sits next to
   * the swatch that identifies it.
   *
   * Only the ring itself keeps the series colour; every number is set in text ink,
   * because a 6%-slice hue is a colour chosen to be told apart from its
   * neighbours, not to be legible as 11px type.
   */
  private pieOptions(node: OpenUiNode): Highcharts.Options {
    const rows = this.rows(node, 1);
    const slices = rows.map((row, index) => ({
      name: this.text(row, 'name'),
      y: this.n(row, 'value'),
      color: this.theme.categorical[index % this.theme.categorical.length],
    }));
    // donut defaults to true: the spec draws a donut unless told otherwise.
    const donut = this.arg(node, 2) === false ? false : true;
    const unit = this.str(node, 3);
    const total = slices.reduce((sum, slice) => sum + (slice.y || 0), 0);
    const muted = this.theme.textMuted;

    return this.base(this.str(node, 0), {
      chart: { type: 'pie', spacing: [8, 8, 8, 8] },
      plotOptions: {
        pie: {
          innerSize: donut ? '68%' : '0%',
          size: '92%',
          center: ['28%', '50%'],
          // A 2px gap in the surface colour is what separates one slice from the
          // next. A stroke around each slice would add weight that is not data.
          borderWidth: 2,
          borderColor: this.theme.surface,
          dataLabels: { enabled: false },
          showInLegend: true,
        },
      },
      legend: {
        ...this.legendBase(),
        enabled: true,
        align: 'right',
        verticalAlign: 'middle',
        layout: 'vertical',
        itemMarginBottom: 6,
        width: '44%',
        itemWidth: undefined,
        useHTML: true,
        labelFormatter(): string {
          const point = this as unknown as Highcharts.Point;
          const share = total > 0 ? ((point.y ?? 0) / total) * 100 : 0;
          const value = OpenUiRendererComponent.grouped(point.y ?? 0);
          return (
            `<span style="display:inline-flex;gap:0.5rem;align-items:baseline;` +
            `min-inline-size:11rem;justify-content:space-between">` +
            `<span>${point.name}</span>` +
            `<span style="font-variant-numeric:tabular-nums;white-space:nowrap">` +
            `<b>${share.toFixed(1)}%</b>` +
            `<span style="color:${muted}"> · ${value}${unit ? ' ' + unit : ''}</span>` +
            `</span></span>`
          );
        },
      },
      tooltip: {
        ...this.tooltipBase(unit),
        pointFormatter() {
          const share = total > 0 ? ((this.y ?? 0) / total) * 100 : 0;
          const value = OpenUiRendererComponent.grouped(this.y ?? 0);
          return `<b>${value}${unit ? ' ' + unit : ''}</b> · ${share.toFixed(1)}%`;
        },
      },
      series: [{ type: 'pie', name: this.str(node, 0, 'Share'), data: slices }],
    });
  }

  /**
   * Compare named things.
   *
   * Bars are capped at 24px and never fill their slot: the leftover band is the
   * air that keeps a dense chart from reading as a block of colour. Where the
   * chart is sparse enough to read every figure at once, the value rides the cap
   * of each bar — a reader should not have to hover to learn a number. Past that
   * the labels come off and the axis carries them, because a number on every one
   * of forty bars is noise nobody reads.
   */
  private barOptions(node: OpenUiNode): Highcharts.Options {
    const categories = this.stringList(node, 1);
    const layout = this.str(node, 3, 'column');
    const unit = this.str(node, 4);
    const horizontal = layout === 'bar';
    const stacked = layout === 'stacked';
    const series = this.rows(node, 2).map((row, index) => ({
      type: (horizontal ? 'bar' : 'column') as 'bar' | 'column',
      name: this.text(row, 'name'),
      data: (Array.isArray(row['data']) ? row['data'] : []).map((v) => Number(v ?? 0)),
      color: this.theme.categorical[index % this.theme.categorical.length],
    }));

    // One figure per mark, counted across every series: the budget is how many
    // numbers a reader can take in, not how many bars there are.
    const marks = series.reduce((count, one) => count + one.data.length, 0);
    const label = marks > 0 && marks <= 12 && !stacked;

    const mark: Highcharts.PlotColumnOptions = {
      // A 2px gap in the surface colour separates touching marks — adjacent bars
      // and the segments of a stack alike. It is a gap, not an outline: the
      // colour is the surface, so nothing is drawn around the mark.
      borderWidth: 2,
      borderColor: this.theme.surface,
      // Capped, never filling its slot: the leftover band is the air that keeps a
      // dense chart from reading as a solid block of colour.
      maxPointWidth: 24,
      groupPadding: 0.12,
      pointPadding: 0.04,
      // Square at the baseline, rounded at the data end, so the bar reads as
      // growing from the axis rather than floating. A stack has no free end.
      borderRadius: stacked ? 0 : 4,
    };

    return this.base(this.str(node, 0), {
      chart: { type: horizontal ? 'bar' : 'column' },
      xAxis: this.categoryAxis(categories),
      yAxis: this.measureAxis(),
      plotOptions: {
        series: {
          // "stacked" means parts of each total, which is what the spec asks for.
          stacking: stacked ? 'normal' : undefined,
          dataLabels: {
            enabled: label,
            inside: false,
            crop: false,
            // The figure is never clipped by its own bar: where it does not fit
            // inside, it is allowed out past the end rather than cropped.
            overflow: 'allow',
            style: {
              color: this.theme.textSecondary,
              fontSize: '11px',
              fontWeight: '600',
              textOutline: 'none',
            },
            formatter() {
              return OpenUiRendererComponent.compact(Number(this.y));
            },
          },
        },
        // The mark spec, which is per-type rather than on `series` because the
        // width cap only exists on the column family.
        column: mark,
        bar: mark,
      },
      tooltip: this.tooltipBase(unit, true),
      legend: { ...this.legendBase(), enabled: series.length > 1 },
      series: series as Highcharts.SeriesOptionsType[],
    });
  }

  /**
   * Change over time.
   *
   * The line is 2px with a crosshair, and the marker is left to Highcharts' own
   * density rule: it appears while the points are far enough apart to be worth
   * aiming at and disappears once they are not. Each marker carries a 2px ring in
   * the surface colour, which is what keeps it readable where two series cross and
   * also makes it a big enough thing to hover.
   *
   * The area wash is ~10%. A saturated fill under two series hides the one behind.
   */
  private lineOptions(node: OpenUiNode): Highcharts.Options {
    const categories = this.stringList(node, 1);
    const area = this.bool(node, 3, false);
    const unit = this.str(node, 4);
    const series = this.rows(node, 2).map((row, index) => ({
      type: (area ? 'area' : 'line') as 'area' | 'line',
      name: this.text(row, 'name'),
      data: (Array.isArray(row['data']) ? row['data'] : []).map((v) => Number(v ?? 0)),
      color: this.theme.categorical[index % this.theme.categorical.length],
    }));

    const marker: Highcharts.PointMarkerOptionsObject = {
      radius: 4,
      lineWidth: 2,
      lineColor: this.theme.surface,
      symbol: 'circle',
    };

    return this.base(this.str(node, 0), {
      chart: { type: area ? 'area' : 'line' },
      xAxis: {
        ...this.categoryAxis(categories),
        crosshair: { width: 1, color: this.theme.border },
      },
      yAxis: this.measureAxis(),
      plotOptions: {
        area: { fillOpacity: 0.1, lineWidth: 2, marker },
        line: { lineWidth: 2, marker },
        series: { states: { hover: { lineWidthPlus: 0 } } },
      },
      tooltip: this.tooltipBase(unit, true),
      legend: { ...this.legendBase(), enabled: series.length > 1 },
      series: series as Highcharts.SeriesOptionsType[],
    });
  }

  /**
   * Raw Highcharts options from a `Chart(...)` node, merged onto the themed base so
   * an escape-hatch chart still matches the rest of the page.
   */
  private rawOptions(node: OpenUiNode): Highcharts.Options {
    const supplied = this.arg(node, 0);
    const options =
      typeof supplied === 'object' && supplied !== null && !Array.isArray(supplied)
        ? (supplied as unknown as Highcharts.Options)
        : {};
    return { ...this.base(this.str(node, 1), {}), ...options };
  }

  /**
   * Shared chrome: transparent background, token colours, no Highcharts credit.
   *
   * {@code chart} is merged rather than overwritten. Spreading {@code options} over a
   * base that also sets {@code chart} replaces the whole object, which drops
   * {@code backgroundColor} — the chart then paints itself white and stays white in
   * dark mode while everything around it turns dark.
   */
  private base(title: string, options: Highcharts.Options): Highcharts.Options {
    const { chart: chartOverrides, ...rest } = options;
    return {
      credits: { enabled: false },
      title: title
        ? { text: title, style: { color: this.theme.text, fontSize: '13px', fontWeight: '600' } }
        : { text: undefined },
      legend: this.legendBase(),
      tooltip: this.tooltipBase(),
      ...rest,
      chart: {
        backgroundColor: 'transparent',
        style: { fontFamily: 'inherit' },
        spacing: [8, 8, 8, 8],
        ...(chartOverrides ?? {}),
      },
    };
  }

  // --- shared chart chrome -------------------------------------------------
  //
  // Every chart in an answer goes through these, so a heatmap, a donut and a
  // column chart read as one figure: the same hairline grid, the same tooltip,
  // the same number format. A chart that styles its own axis is the reason a
  // dashboard looks assembled rather than designed.

  /**
   * One axis style. The grid is a solid hairline one step off the surface —
   * dashing it reads as a threshold or a projection when it is only a grid — and
   * the category axis carries no gridlines at all, because a vertical rule behind
   * every bar is ink that is not data.
   */
  private categoryAxis(categories: string[]): Highcharts.XAxisOptions {
    return {
      categories,
      labels: this.axisLabel(),
      lineColor: this.theme.border,
      lineWidth: 1,
      tickColor: this.theme.border,
      tickLength: 0,
      gridLineWidth: 0,
    };
  }

  /**
   * The measure axis. Ticks are compacted (12.9K rather than 12900) because they
   * carry the values no direct label does, and a tick wide enough to wrap steals
   * the space the plot needs.
   */
  private measureAxis(): Highcharts.YAxisOptions {
    return {
      title: { text: undefined },
      labels: {
        ...this.yAxisLabel(),
        formatter() {
          return OpenUiRendererComponent.compact(Number(this.value));
        },
      },
      gridLineColor: this.theme.border,
      gridLineWidth: 1,
      gridLineDashStyle: 'Solid',
      lineWidth: 0,
    };
  }

  /**
   * One tooltip. Highcharts' default is a white box with a drop shadow, which in
   * dark mode is a flashlight — so it is rebuilt from the surface tokens, and the
   * figure inside it is grouped (1,284) rather than raw.
   */
  private tooltipBase(unit = '', shared = false): Highcharts.TooltipOptions {
    return {
      shared,
      backgroundColor: this.theme.surface,
      borderColor: this.theme.borderStrong,
      borderWidth: 1,
      borderRadius: 8,
      shadow: false,
      useHTML: true,
      padding: 10,
      style: { color: this.theme.text, fontSize: '12px' },
      valueSuffix: unit ? ` ${unit}` : undefined,
      pointFormatter() {
        // A heatmap or treemap point carries its measure as `value`; a cartesian
        // one as `y`. One formatter covers both so every chart's tooltip reads the
        // same way.
        const raw = this.y ?? (this as unknown as { value?: number }).value ?? null;
        if (raw === null) {
          return '';
        }
        const value = OpenUiRendererComponent.grouped(Number(raw));
        const label = this.name || this.series.name;
        const dot = `<span style="color:${this.color}">\u25cf</span> `;
        return `${dot}${label}: <b>${value}${unit ? ' ' + unit : ''}</b><br/>`;
      },
    };
  }

  /**
   * The legend. Always present once a chart carries two or more series — colour
   * alone is never allowed to be the only way to tell them apart — and suppressed
   * for one, where the title already says what is plotted.
   */
  private legendBase(): Highcharts.LegendOptions {
    return {
      itemStyle: { color: this.theme.textSecondary, fontWeight: '400', fontSize: '11px' },
      itemHoverStyle: { color: this.theme.text },
      itemHiddenStyle: { color: this.theme.textMuted },
      symbolHeight: 8,
      symbolWidth: 8,
      symbolRadius: 4,
      squareSymbol: true,
      margin: 16,
    };
  }

  private axisLabel(): Highcharts.XAxisLabelsOptions {
    return { style: { color: this.theme.textMuted, fontSize: '11px' } };
  }

  private yAxisLabel(): Highcharts.YAxisLabelsOptions {
    return { style: { color: this.theme.textMuted, fontSize: '11px' } };
  }

  // --- number formats ------------------------------------------------------
  //
  // Two formats, one per job. A figure read in place is grouped so the eye can
  // size it at a glance (1,284 not 1284); an axis tick or a label riding a mark is
  // compacted, because there the constraint is width.

  private static readonly GROUPED = new Intl.NumberFormat(undefined, {
    maximumFractionDigits: 2,
  });

  /** 1,284 — thousands separated, for a value the reader reads as a number. */
  static grouped(value: number): string {
    return Number.isFinite(value) ? OpenUiRendererComponent.GROUPED.format(value) : '';
  }

  /**
   * 12.9K / 4.2M — for an axis tick or a label on a mark.
   *
   * Under 10,000 it falls through to the grouped form: "1.3K" loses the precision
   * a reader of a four-figure number actually wants, and "1,284" fits anyway.
   */
  static compact(value: number): string {
    if (!Number.isFinite(value)) {
      return '';
    }
    if (Math.abs(value) < 10000) {
      return OpenUiRendererComponent.grouped(value);
    }
    return new Intl.NumberFormat(undefined, {
      notation: 'compact',
      maximumFractionDigits: 1,
    }).format(value);
  }

  /**
   * Design tokens as literal colours.
   *
   * Highcharts cannot resolve `var(--maip-accent)` — handed one it paints the series
   * black — so each token is read off the document at render time. Re-read on every
   * change so a theme switch repaints correctly.
   */
  private static readTheme(): ThemeTokens {
    const style = getComputedStyle(document.documentElement);
    const read = (token: string, fallback: string) =>
      style.getPropertyValue(token).trim() || fallback;
    return {
      text: read('--maip-text', '#101828'),
      textSecondary: read('--maip-text-secondary', '#667085'),
      textMuted: read('--maip-text-muted', '#98a2b3'),
      border: read('--maip-border', 'rgba(16, 24, 40, 0.09)'),
      borderStrong: read('--maip-border-strong', 'rgba(16, 24, 40, 0.16)'),
      // The dense visuals need a surface to sit a colour scale on and a tone per
      // band, neither of which a positional palette can supply.
      surface: read('--maip-surface', '#ffffff'),
      surfaceSunken: read('--maip-surface-sunken', '#e2e8f0'),
      accent: read('--maip-accent', '#0f6cab'),
      success: read('--maip-success', '#10b981'),
      warning: read('--maip-warning', '#f59e0b'),
      danger: read('--maip-error', '#ef4444'),
      info: read('--maip-info', '#6366f1'),
      // One distinct colour per category, in the token order, so the same category
      // keeps its colour across every visual in one answer.
      //
      // These are the `--maip-series-*` tokens, which exist for exactly this and
      // are validated as a set in both themes. The status tokens are deliberately
      // NOT in here: a colour that means "failed" cannot also mean "series 5", or
      // a reader who has learnt the status chips mis-reads every chart. There is no
      // eighth slot on purpose — a ninth category is folded into "Other" rather
      // than given a generated hue nothing can be checked against.
      categorical: [
        read('--maip-series-1', '#0f6cab'),
        read('--maip-series-2', '#d48100'),
        read('--maip-series-3', '#ec4899'),
        read('--maip-series-4', '#7c39ed'),
        read('--maip-series-5', '#63a500'),
        read('--maip-series-6', '#009de1'),
        read('--maip-series-7', '#00ac46'),
      ],
      // Magnitude, low to high. One hue: a rainbow ramp invents boundaries the
      // measure does not have.
      sequential: [
        read('--maip-seq-1', '#acd6fd'),
        read('--maip-seq-2', '#76b4ea'),
        read('--maip-seq-3', '#4192d4'),
        read('--maip-seq-4', '#1771b0'),
        read('--maip-seq-5', '#00508d'),
      ],
      diverging: {
        low: read('--maip-div-low', '#d14343'),
        mid: read('--maip-div-mid', '#e8edf3'),
        high: read('--maip-div-high', '#0f6cab'),
      },
    };
  }

  // --- dense charts --------------------------------------------------------
  //
  // Every one of these goes through the same themed `base`, so a heatmap and the
  // line chart above it read as one figure rather than two libraries.

  /**
   * Two categorical dimensions and one measure.
   *
   * Rows arrive as `{ name, data }` with one number per column, which is the same
   * shape Bar/LineChart series use — deliberately, so a model that can write one can
   * write the other. `null` is a hole, not a zero.
   */
  private heatmapOptions(node: OpenUiNode): Highcharts.Options {
    const columns = this.stringList(node, 1);
    const unit = this.str(node, 3);
    const diverging = this.str(node, 4, 'sequential') === 'diverging';
    const names: string[] = [];
    const data: Highcharts.PointOptionsObject[] = [];

    this.rows(node, 2).forEach((row, y) => {
      names.push(this.text(row, 'name'));
      const cells = Array.isArray(row['data']) ? row['data'] : [];
      cells.forEach((cell, x) => {
        data.push({ x, y, value: this.measure(cell) });
      });
    });

    const stops = diverging ? this.divergingStops() : this.sequentialStops();

    return this.base(this.str(node, 0), {
      chart: { type: 'heatmap' },
      xAxis: this.categoryAxis(columns),
      yAxis: {
        categories: names,
        // Rows read top to bottom in the program, so draw them that way.
        reversed: true,
        title: { text: undefined },
        labels: this.yAxisLabel(),
        gridLineWidth: 0,
      },
      colorAxis: { stops, labels: this.axisLabel(), lineColor: this.theme.border },
      legend: {
        enabled: true,
        align: 'right',
        layout: 'vertical',
        verticalAlign: 'middle',
        symbolHeight: 140,
        itemStyle: { color: this.theme.textSecondary, fontWeight: '400' },
      },
      tooltip: this.tooltipBase(unit),
      series: [
        {
          type: 'heatmap',
          name: this.str(node, 0, 'Value'),
          borderWidth: 1,
          borderColor: this.theme.surface,
          data,
          dataLabels: { enabled: false },
        },
      ],
    });
  }

  /**
   * Daily activity as weeks across and weekdays down.
   *
   * The x axis is a week index rather than a date, so a gap in the days array is a
   * blank cell instead of a shifted column.
   */
  private calendarOptions(node: OpenUiNode): Highcharts.Options {
    const unit = this.str(node, 2);
    const days = this.rows(node, 1)
      .map((row) => ({ stamp: Date.parse(this.text(row, 'date')), value: this.n(row, 'value') }))
      .filter((day) => Number.isFinite(day.stamp));

    if (!days.length) {
      return this.base(this.str(node, 0), { series: [] });
    }

    const DAY = 86400000;
    const first = Math.min(...days.map((day) => day.stamp));
    // Monday of the first week, so every column is a full Mon-Sun strip.
    const weekStart = first - ((new Date(first).getUTCDay() + 6) % 7) * DAY;

    const labels: string[] = [];
    const data: Highcharts.PointOptionsObject[] = days.map((day) => {
      const week = Math.floor((day.stamp - weekStart) / (7 * DAY));
      const weekday = (new Date(day.stamp).getUTCDay() + 6) % 7;
      labels[week] = OpenUiRendererComponent.weekLabel(weekStart + week * 7 * DAY);
      return { x: week, y: weekday, value: day.value };
    });

    const weeks = labels.length;
    for (let week = 0; week < weeks; week++) {
      labels[week] ??= OpenUiRendererComponent.weekLabel(weekStart + week * 7 * DAY);
    }

    return this.base(this.str(node, 0), {
      chart: { type: 'heatmap' },
      xAxis: {
        ...this.categoryAxis(labels),
        labels: { ...this.axisLabel(), step: Math.max(1, Math.ceil(weeks / 10)) },
      },
      yAxis: {
        categories: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
        reversed: true,
        // Pinned, so a week with nothing at the weekend still shows seven rows
        // rather than silently redrawing itself as a three-day grid.
        min: 0,
        max: 6,
        title: { text: undefined },
        labels: this.yAxisLabel(),
        gridLineWidth: 0,
      },
      colorAxis: {
        stops: this.sequentialStops(),
        labels: this.axisLabel(),
        lineColor: this.theme.border,
      },
      legend: {
        enabled: true,
        align: 'right',
        layout: 'vertical',
        verticalAlign: 'middle',
        symbolHeight: 110,
        itemStyle: { color: this.theme.textSecondary, fontWeight: '400' },
      },
      tooltip: this.tooltipBase(unit),
      series: [
        {
          type: 'heatmap',
          name: this.str(node, 0, 'Activity'),
          borderWidth: 2,
          borderColor: this.theme.surface,
          data,
          dataLabels: { enabled: false },
        },
      ],
    });
  }

  private static weekLabel(stamp: number): string {
    const date = new Date(stamp);
    const month = [
      'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
      'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
    ][date.getUTCMonth()];
    return `${date.getUTCDate()} ${month}`;
  }

  /** Concentration inside a hierarchy; `group` is optional and makes a parent tile. */
  private treeMapOptions(node: OpenUiNode): Highcharts.Options {
    const unit = this.str(node, 2);
    const palette = this.theme.categorical;
    const items = this.rows(node, 1).map((row) => ({
      name: this.text(row, 'name'),
      value: this.n(row, 'value'),
      group: this.text(row, 'group'),
    }));
    const groups = [...new Set(items.map((item) => item.group).filter((group) => !!group))];

    const data: Highcharts.PointOptionsObject[] = groups.map((group, index) => ({
      id: `openui-group-${index}`,
      name: group,
      color: palette[index % palette.length],
    }));

    items.forEach((item, index) => {
      const parent = item.group ? groups.indexOf(item.group) : -1;
      data.push({
        name: item.name,
        value: item.value,
        parent: parent >= 0 ? `openui-group-${parent}` : undefined,
        color: parent >= 0 ? undefined : palette[index % palette.length],
      });
    });

    return this.base(this.str(node, 0), {
      series: [
        {
          type: 'treemap',
          name: this.str(node, 0, 'Share'),
          layoutAlgorithm: 'squarified',
          alternateStartingDirection: true,
          allowTraversingTree: false,
          // A grouped treemap draws the group names as a band, the leaves inside it.
          levels: groups.length
            ? [
                {
                  level: 1,
                  layoutAlgorithm: 'sliceAndDice',
                  borderWidth: 3,
                  borderColor: this.theme.surface,
                  dataLabels: {
                    enabled: true,
                    align: 'left',
                    verticalAlign: 'top',
                    style: { fontSize: '11px', fontWeight: '600', textOutline: 'none' },
                  },
                },
                {
                  level: 2,
                  borderWidth: 1,
                  borderColor: this.theme.surface,
                  dataLabels: { enabled: true, style: { textOutline: 'none' } },
                },
              ]
            : [
                {
                  level: 1,
                  borderWidth: 2,
                  borderColor: this.theme.surface,
                  dataLabels: { enabled: true, style: { textOutline: 'none' } },
                },
              ],
          data,
        },
      ],
      tooltip: this.tooltipBase(unit),
      legend: { enabled: false },
    });
  }

  /**
   * Stage-to-stage drop-off, widest first.
   *
   * The stages are an ORDERED sequence, so they take the ordinal ramp — one hue,
   * strongest at the top — not the categorical palette. Cycling categorical hues
   * here would say the stages are different kinds of thing, when they are the same
   * thing at successive points in one journey; it also spends the identity channel
   * on an order the shape of the funnel already shows.
   */
  private funnelOptions(node: OpenUiNode): Highcharts.Options {
    const unit = this.str(node, 2);
    const rows = this.rows(node, 1);
    const data: Highcharts.PointOptionsObject[] = rows.map((row, index) => ({
      name: this.text(row, 'name'),
      y: this.n(row, 'value'),
      color: this.ordinalColour(index, rows.length),
    }));
    const first = data.length ? Number(data[0].y ?? 0) : 0;

    return this.base(this.str(node, 0), {
      chart: { type: 'funnel' },
      plotOptions: {
        funnel: {
          neckWidth: '26%',
          neckHeight: '28%',
          // The stage labels sit out to the side on connectors, so the funnel is
          // narrowed and pushed left to leave them room. At full width they ran
          // into the right edge and Highcharts cropped them to "Request…" — a
          // label clipped by its own chart is worse than no label.
          width: '56%',
          height: '82%',
          center: ['34%', '50%'],
          borderWidth: 2,
          borderColor: this.theme.surface,
          dataLabels: {
            enabled: true,
            softConnector: true,
            // The figure a funnel is read for is the share that survived to this
            // stage, which is why it is printed beside the count rather than left
            // to the reader to divide.
            formatter() {
              const value = OpenUiRendererComponent.grouped(Number(this.y));
              const share = first > 0 ? ` · ${((Number(this.y) / first) * 100).toFixed(0)}%` : '';
              return `${this.name}: <b>${value}${unit ? ' ' + unit : ''}</b>${share}`;
            },
            useHTML: true,
            crop: false,
            overflow: 'allow',
            style: {
              color: this.theme.textSecondary,
              fontWeight: '400',
              fontSize: '11px',
              textOutline: 'none',
              // No width cap: the label is one short line and the funnel has been
              // narrowed to leave room for it, so wrapping it would only stack
              // text against the connector.
              whiteSpace: 'nowrap',
            },
          },
        },
      },
      tooltip: this.tooltipBase(unit),
      legend: { enabled: false },
      series: [{ type: 'funnel', name: this.str(node, 0, 'Stage'), data }],
    });
  }

  /**
   * A step of the ordinal ramp for item `index` of `count`, strongest first.
   *
   * The near-surface end of the sequential ramp is skipped: it is there so a
   * heatmap cell at zero can recede into the card, which is right for a continuous
   * scale and wrong for a discrete mark that has to be visible whatever its rank.
   */
  private ordinalColour(index: number, count: number): string {
    const ramp = this.theme.sequential.slice(1);
    if (count <= 1) {
      return ramp[ramp.length - 1];
    }
    const step = Math.round((1 - index / (count - 1)) * (ramp.length - 1));
    return ramp[Math.min(ramp.length - 1, Math.max(0, step))];
  }

  /** One figure against a target, with the bands as the colour scale. */
  private gaugeOptions(node: OpenUiNode): Highcharts.Options {
    const value = this.num(node, 1);
    const max = this.num(node, 2, 100) || 100;
    const unit = this.str(node, 4);
    const bands = this.rows(node, 3)
      .map((row) => ({ to: this.n(row, 'to'), tone: this.text(row, 'tone', 'success') }))
      .sort((a, b) => a.to - b.to);

    const stops: [number, string][] = bands.length
      ? bands.map(
          (band) =>
            [Math.min(1, Math.max(0, band.to / max)), this.toneColour(band.tone)] as [number, string]
        )
      : [
          [0.5, this.theme.danger],
          [0.8, this.theme.warning],
          [1, this.theme.success],
        ];

    return this.base(this.str(node, 0), {
      chart: { type: 'solidgauge' },
      pane: {
        center: ['50%', '72%'],
        size: '150%',
        startAngle: -90,
        endAngle: 90,
        background: [
          {
            backgroundColor: this.theme.surfaceSunken,
            innerRadius: '66%',
            outerRadius: '100%',
            shape: 'arc',
            borderWidth: 0,
          },
        ],
      },
      yAxis: {
        min: 0,
        max,
        stops,
        lineWidth: 0,
        tickWidth: 0,
        tickAmount: 2,
        title: { text: undefined },
        labels: { y: 16, style: { color: this.theme.textMuted, fontSize: '11px' } },
      },
      plotOptions: {
        solidgauge: {
          innerRadius: '66%',
          dataLabels: {
            y: -14,
            borderWidth: 0,
            format: `{y}${unit ? ' ' + unit : ''}`,
            style: {
              color: this.theme.text,
              fontSize: '22px',
              fontWeight: '650',
              textOutline: 'none',
            },
          },
        },
      },
      tooltip: { enabled: false },
      legend: { enabled: false },
      series: [{ type: 'solidgauge', name: this.str(node, 0, 'Value'), data: [value] }],
    });
  }

  /** Two measures per point, looking for a correlation; `size` makes it a bubble. */
  private scatterOptions(node: OpenUiNode): Highcharts.Options {
    const points = this.rows(node, 1);
    const sized = points.some((point) => point['size'] !== undefined);
    const grouped = new Map<string, Highcharts.PointOptionsObject[]>();

    points.forEach((point) => {
      const group = this.text(point, 'group');
      const bucket = grouped.get(group) ?? [];
      bucket.push({
        name: this.text(point, 'name'),
        x: this.n(point, 'x'),
        y: this.n(point, 'y'),
        z: sized ? this.n(point, 'size') : undefined,
      });
      grouped.set(group, bucket);
    });

    const xLabel = this.str(node, 2, 'x');
    const yLabel = this.str(node, 3, 'y');
    const palette = this.theme.categorical;
    const series: Highcharts.SeriesOptionsType[] = [...grouped.entries()].map(
      ([group, data], index) =>
        ({
          type: sized ? 'bubble' : 'scatter',
          name: group || this.str(node, 0, 'Points'),
          data,
          color: palette[index % palette.length],
        }) as Highcharts.SeriesOptionsType
    );

    return this.base(this.str(node, 0), {
      chart: { type: sized ? 'bubble' : 'scatter', zooming: { type: 'xy' } },
      plotOptions: {
        series: {
          marker: {
            radius: 5,
            lineWidth: 2,
            lineColor: this.theme.surface,
            symbol: 'circle',
          },
        },
        // A bubble's area is the third measure, so it keeps its own sizing; the
        // ring is what stops two overlapping bubbles reading as one shape.
        bubble: {
          minSize: 8,
          maxSize: '18%',
          marker: { fillOpacity: 0.75, lineWidth: 2, lineColor: this.theme.surface },
        },
      },
      xAxis: {
        // A scatter needs its grid on both axes: the point's position is the
        // reading, and with no gridline behind it there is nothing to read against.
        ...this.measureAxis(),
        title: this.axisTitle(this.str(node, 2)),
        labels: {
          ...this.axisLabel(),
          formatter() {
            return OpenUiRendererComponent.compact(Number(this.value));
          },
        },
        lineColor: this.theme.border,
        lineWidth: 1,
      },
      yAxis: {
        ...this.measureAxis(),
        title: this.axisTitle(this.str(node, 3)),
      },
      tooltip: {
        ...this.tooltipBase(),
        headerFormat: '',
        pointFormatter() {
          const x = OpenUiRendererComponent.grouped(Number(this.x));
          const y = OpenUiRendererComponent.grouped(Number(this.y));
          return `<b>${this.name || this.series.name}</b><br/>${xLabel}: ${x}<br/>${yLabel}: ${y}`;
        },
      },
      legend: { ...this.legendBase(), enabled: grouped.size > 1 },
      series,
    });
  }

  /**
   * Contributions that build to a total; `isTotal` closes the bridge.
   *
   * The bars are coloured by the sign of the contribution, which is polarity, so
   * they take the diverging poles rather than the success/danger status tokens. A
   * negative contribution is not a failure — a cost line in a margin waterfall is
   * negative every month — and painting it with the colour that means "error"
   * elsewhere in the product reads as one.
   */
  private waterfallOptions(node: OpenUiNode): Highcharts.Options {
    const unit = this.str(node, 2);
    const { low, high } = this.theme.diverging;
    const data: Highcharts.PointOptionsObject[] = this.rows(node, 1).map((row) => {
      const total = row['isTotal'] === true;
      const value = this.n(row, 'value');
      return {
        name: this.text(row, 'name'),
        y: value,
        isSum: total ? true : undefined,
        // The closing bar is the total, not a contribution, so it is neither pole.
        color: total ? this.theme.textSecondary : value < 0 ? low : high,
      };
    });
    return this.base(this.str(node, 0), {
      chart: { type: 'waterfall' },
      // `categoryAxis([])` would hand Highcharts an EMPTY categories array, which
      // wins over the point names and numbers the axis 0, 1, 2 — so the shared
      // chrome is spread without it and the names come from the points.
      xAxis: { ...this.categoryAxis([]), categories: undefined, type: 'category' },
      yAxis: this.measureAxis(),
      tooltip: this.tooltipBase(unit),
      legend: { enabled: false },
      series: [
        {
          type: 'waterfall',
          name: this.str(node, 0, 'Change'),
          // The 2px surface gap again, and the connector that makes the bridge a
          // bridge rather than a row of floating bars.
          borderWidth: 2,
          borderColor: this.theme.surface,
          borderRadius: 4,
          maxPointWidth: 24,
          lineColor: this.theme.border,
          lineWidth: 1,
          dataLabels: {
            enabled: data.length <= 12,
            // Outside the bar, not in it. A waterfall's middle bars are the
            // deltas, so most of them are short — a label set inside one lands on
            // the fill, in text ink, and becomes unreadable exactly where the
            // chart is most interesting.
            inside: false,
            crop: false,
            overflow: 'allow',
            verticalAlign: 'bottom',
            y: -4,
            style: {
              color: this.theme.textSecondary,
              fontSize: '11px',
              fontWeight: '600',
              textOutline: 'none',
            },
            formatter() {
              return OpenUiRendererComponent.compact(Number(this.y));
            },
          },
          data,
        },
      ],
    });
  }

  /**
   * Magnitude: one hue, low to high.
   *
   * The stops are the `--maip-seq-*` tokens rather than surface-to-accent. Running
   * a scale out of the surface colour means the low end of the scale IS the
   * background, so an empty cell and a nearly-empty one look identical — and in
   * dark mode the old low stop was the sunken surface, which is darker than the
   * card, so low cells read as holes punched in the chart.
   */
  private sequentialStops(): [number, string][] {
    const ramp = this.theme.sequential;
    return ramp.map(
      (colour, index) => [index / (ramp.length - 1), colour] as [number, string]
    );
  }

  /**
   * Polarity: two hues that read as opposite, around a neutral midpoint.
   *
   * Blue against red, never red against green. Red/green is the one pair a
   * red-green colour-blind reader — around one man in twelve — cannot separate at
   * all, and on a diverging scale that is not a cosmetic problem: it is the
   * difference between "above target" and "below target" being invisible. The
   * midpoint is a neutral grey, so "no divergence" reads as nothing rather than as
   * a third state.
   */
  private divergingStops(): [number, string][] {
    const { low, mid, high } = this.theme.diverging;
    return [
      [0, low],
      [0.5, mid],
      [1, high],
    ];
  }

  private axisTitle(label: string): Highcharts.YAxisTitleOptions {
    return label
      ? { text: label, style: { color: this.theme.textMuted, fontSize: '11px' } }
      : { text: undefined };
  }

  /** A heatmap cell: a number, or null for "no data" rather than zero. */
  private measure(cell: OpenUiValue): number | null {
    if (cell === null || cell === undefined || cell === '') {
      return null;
    }
    const value = Number(cell);
    return Number.isFinite(value) ? value : null;
  }

  private toneColour(tone: string): string {
    switch (tone) {
      case 'success':
        return this.theme.success;
      case 'warning':
        return this.theme.warning;
      case 'danger':
        return this.theme.danger;
      case 'info':
        return this.theme.info;
      default:
        return this.theme.accent;
    }
  }

  // --- DataGrid ------------------------------------------------------------
  //
  // The whole surface is client-side: search, per-column filters, sortable headers,
  // paging and CSV all work on the rows the agent already sent, so exploring the
  // answer never costs another tool call.
  //
  // The view model is computed once per control change rather than read through
  // methods in the template. A grid of 500 rows times a dozen columns is too much to
  // rebuild on every change-detection pass, and a fresh array each pass would also
  // defeat `trackBy`.

  gridView: GridView | null = null;

  private gridColumns: GridColumn[] = [];
  private gridRecords: Record<string, OpenUiValue>[] = [];
  private gridMatches: Record<string, OpenUiValue>[] = [];
  private gridFilters: SurfaceFilter[] = [];
  private gridQuery = '';
  private gridSortKey = '';
  private gridSortDir: 'asc' | 'desc' = 'asc';
  private gridPage = 0;
  private gridSettings = {
    title: '',
    caption: '',
    emptyText: '',
    search: false,
    searchPlaceholder: '',
    export: false,
    totals: false,
    dense: false,
    pageSize: 25,
    malformed: false,
  };

  private initGrid(node: OpenUiNode): void {
    this.gridColumns = this.rows(node, 1)
      .map(
        (column): GridColumn => ({
          key: this.text(column, 'key'),
          label: this.text(column, 'label', this.text(column, 'key')),
          type: this.text(column, 'type', 'text'),
          align: this.text(column, 'align') === 'right' ? 'end' : 'start',
          width: this.text(column, 'width'),
          sortable: column['sortable'] !== false,
          filterable: column['filterable'] === true,
          sticky: column['sticky'] === true,
          hint: this.text(column, 'hint'),
        })
      )
      .filter((column) => !!column.key);

    this.gridRecords = this.rows(node, 2);

    const options = this.obj(node, 3);
    const sort = this.objOf(options['sort']);
    const pageSize = Number(options['pageSize']);

    this.gridSettings = {
      title: this.str(node, 0),
      caption: this.textOf(options['caption']),
      emptyText: this.textOf(options['emptyText']),
      search: options['search'] === true,
      searchPlaceholder: this.textOf(options['searchPlaceholder']),
      export: options['export'] === true,
      totals: options['totals'] === true,
      dense: this.textOf(options['density']) === 'compact',
      pageSize: Number.isFinite(pageSize) && pageSize > 0 ? pageSize : 25,
      malformed: this.malformed(node, 2),
    };

    this.gridFilters = this.buildFilters(
      Array.isArray(options['filters'])
        ? options['filters'].filter(
            (filter): filter is Record<string, OpenUiValue> =>
              typeof filter === 'object' && filter !== null && !Array.isArray(filter)
          )
        : []
    );

    this.gridQuery = '';
    this.gridPage = 0;
    this.gridSortKey = this.textOf(sort['key']);
    this.gridSortDir = this.textOf(sort['dir']) === 'desc' ? 'desc' : 'asc';

    this.computeGrid();
  }

  private computeGrid(): void {
    const columns = this.gridColumns;
    const needle = this.gridQuery.trim().toLowerCase();

    let matched = this.gridRecords.filter((record) =>
      this.gridFilters.every((filter) => this.filterMatches(filter, record))
    );
    if (needle) {
      matched = matched.filter((record) =>
        columns.some((column) =>
          this.cellText(record[column.key], column).toLowerCase().includes(needle)
        )
      );
    }

    const sorted = columns.find((column) => column.key === this.gridSortKey);
    if (sorted) {
      const direction = this.gridSortDir === 'desc' ? -1 : 1;
      matched = [...matched].sort(
        (a, b) => direction * this.compareCells(a[sorted.key], b[sorted.key], sorted)
      );
    }
    this.gridMatches = matched;

    const size = this.gridSettings.pageSize;
    const pages = Math.max(1, Math.ceil(matched.length / size));
    const page = Math.min(Math.max(0, this.gridPage), pages - 1);
    this.gridPage = page;
    const visible = matched.slice(page * size, page * size + size);

    this.gridView = {
      title: this.gridSettings.title,
      caption: this.gridSettings.caption,
      emptyText: this.gridSettings.emptyText,
      columns,
      rows: visible.map((record) => ({
        cells: columns.map((column) => this.buildCell(record[column.key], column)),
        action: this.text(record, 'action'),
      })),
      totals: this.gridSettings.totals ? this.totalCells(matched, columns) : [],
      showTotals: this.gridSettings.totals,
      search: this.gridSettings.search,
      searchPlaceholder: this.gridSettings.searchPlaceholder,
      query: this.gridQuery,
      filters: this.gridFilters,
      filtered: !!needle || this.gridFilters.some((filter) => this.filterActive(filter)),
      export: this.gridSettings.export,
      dense: this.gridSettings.dense,
      matched: matched.length,
      total: this.gridRecords.length,
      page,
      pages,
      sortKey: this.gridSortKey,
      sortDir: this.gridSortDir,
      malformed: this.gridSettings.malformed,
    };
  }

  onGridSearch(query: string): void {
    this.gridQuery = query;
    this.gridPage = 0;
    this.computeGrid();
  }

  onGridSort(key: string): void {
    const column = this.gridColumns.find((candidate) => candidate.key === key);
    if (!column || !column.sortable) {
      return;
    }
    if (this.gridSortKey === key) {
      this.gridSortDir = this.gridSortDir === 'asc' ? 'desc' : 'asc';
    } else {
      this.gridSortKey = key;
      // A figure is almost always interesting largest first; a name is not.
      this.gridSortDir = column.type === 'text' || column.type === 'date' ? 'asc' : 'desc';
    }
    this.gridPage = 0;
    this.computeGrid();
  }

  onGridPage(step: number): void {
    this.gridPage += step;
    this.computeGrid();
  }

  onGridClear(): void {
    this.gridQuery = '';
    this.gridFilters.forEach((filter) => {
      filter.value = '';
      filter.chosen = {};
      filter.min = '';
      filter.max = '';
      filter.from = '';
      filter.to = '';
      filter.on = false;
    });
    this.gridPage = 0;
    this.computeGrid();
  }

  /** A row action means the same as a Button's: it becomes the reader's next turn. */
  onRowAction(action: string): void {
    if (action) {
      this.submit.emit({ action });
    }
  }

  /** CSV of every matching row, formatted exactly as the grid shows it. */
  onGridExport(): void {
    const view = this.gridView;
    if (!view) {
      return;
    }
    const lines = [view.columns.map((column) => column.label)];
    this.gridMatches.forEach((record) => {
      lines.push(view.columns.map((column) => this.cellText(record[column.key], column)));
    });
    const csv = lines
      .map((line) => line.map((cell) => OpenUiRendererComponent.csvCell(cell)).join(','))
      .join('\r\n');

    // The BOM is what makes Excel read UTF-8 rather than the local code page.
    const blob = new Blob([`﻿${csv}`], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${(view.title || 'grid').replace(/[^a-z0-9]+/gi, '-').toLowerCase()}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  private static csvCell(cell: string): string {
    return /[",\r\n]/.test(cell) ? `"${cell.replace(/"/g, '""')}"` : cell;
  }

  // --- filters -------------------------------------------------------------

  /** FilterBar's own filters, when this node is a FilterBar rather than a grid. */
  barFilters: SurfaceFilter[] = [];

  private buildFilters(definitions: Record<string, OpenUiValue>[]): SurfaceFilter[] {
    return definitions
      .map((definition): SurfaceFilter => {
        const filter: SurfaceFilter = {
          name: this.text(definition, 'name'),
          label: this.text(definition, 'label', this.text(definition, 'name')),
          type: this.text(definition, 'type', 'select'),
          options: Array.isArray(definition['options'])
            ? definition['options'].map((option) => String(option ?? ''))
            : [],
          hint: this.text(definition, 'hint'),
          value: '',
          chosen: {},
          min: '',
          max: '',
          from: '',
          to: '',
          on: false,
        };
        // A filter that arrives with a `value` opens applied — the prompt tells the
        // analyst to say so in prose, and the grid has to honour it.
        this.presetFilter(filter, definition['value']);
        return filter;
      })
      .filter((filter) => !!filter.name);
  }

  private presetFilter(filter: SurfaceFilter, preset: OpenUiValue | undefined): void {
    if (preset === undefined || preset === null) {
      return;
    }
    switch (filter.type) {
      case 'multi':
        (Array.isArray(preset) ? preset : [preset]).forEach((option) => {
          filter.chosen[String(option ?? '')] = true;
        });
        break;
      case 'range':
        if (Array.isArray(preset)) {
          filter.min = this.textOf(preset[0]);
          filter.max = this.textOf(preset[1]);
        } else if (typeof preset === 'object') {
          const bounds = this.objOf(preset);
          filter.min = this.textOf(bounds['min']);
          filter.max = this.textOf(bounds['max']);
        } else {
          filter.min = this.textOf(preset);
        }
        break;
      case 'date':
        if (Array.isArray(preset)) {
          filter.from = this.textOf(preset[0]);
          filter.to = this.textOf(preset[1]);
        } else {
          filter.from = this.textOf(preset);
        }
        break;
      case 'toggle':
        filter.on = preset === true || preset === 'true' || preset === 1;
        break;
      default:
        filter.value = this.textOf(preset);
    }
  }

  private filterActive(filter: SurfaceFilter): boolean {
    switch (filter.type) {
      case 'multi':
        return Object.keys(filter.chosen).some((option) => filter.chosen[option]);
      case 'range':
        return filter.min !== '' || filter.max !== '';
      case 'date':
        return filter.from !== '' || filter.to !== '';
      case 'toggle':
        return filter.on;
      default:
        return filter.value !== '';
    }
  }

  private filterMatches(filter: SurfaceFilter, record: Record<string, OpenUiValue>): boolean {
    const raw = record[filter.name];
    switch (filter.type) {
      case 'multi': {
        const chosen = Object.keys(filter.chosen).filter((option) => filter.chosen[option]);
        return chosen.length === 0 || chosen.includes(this.rawText(raw));
      }
      case 'range': {
        if (filter.min === '' && filter.max === '') {
          return true;
        }
        const value = this.rawNumber(raw);
        if (value === null) {
          return false;
        }
        if (filter.min !== '' && value < Number(filter.min)) {
          return false;
        }
        return !(filter.max !== '' && value > Number(filter.max));
      }
      case 'date': {
        if (filter.from === '' && filter.to === '') {
          return true;
        }
        const stamp = this.rawDate(raw);
        if (stamp === null) {
          return false;
        }
        if (filter.from !== '' && stamp < Date.parse(filter.from)) {
          return false;
        }
        // An inclusive upper bound: a date filter means the whole of that day.
        return !(filter.to !== '' && stamp > Date.parse(filter.to) + 86399999);
      }
      case 'toggle':
        return !filter.on || OpenUiRendererComponent.truthyCell(this.rawText(raw));
      default:
        return filter.value === '' || this.rawText(raw) === filter.value;
    }
  }

  private static truthyCell(text: string): boolean {
    const value = text.trim().toLowerCase();
    if (value === '' || value === 'false' || value === 'no' || value === '0') {
      return false;
    }
    return true;
  }

  setFilterValue(filter: SurfaceFilter, value: string): void {
    filter.value = value;
    this.onFilterChanged();
  }

  toggleFilterOption(filter: SurfaceFilter, option: string): void {
    filter.chosen[option] = !filter.chosen[option];
    this.onFilterChanged();
  }

  setFilterRange(filter: SurfaceFilter, min: string, max: string): void {
    filter.min = min;
    filter.max = max;
    this.onFilterChanged();
  }

  setFilterDates(filter: SurfaceFilter, from: string, to: string): void {
    filter.from = from;
    filter.to = to;
    this.onFilterChanged();
  }

  toggleFilterFlag(filter: SurfaceFilter): void {
    filter.on = !filter.on;
    this.onFilterChanged();
  }

  /**
   * A grid's filters narrow it immediately; a standalone FilterBar waits for Apply,
   * because its result is a new question rather than a different view of these rows.
   */
  private onFilterChanged(): void {
    if (this.rootNode?.type === 'DataGrid') {
      this.gridPage = 0;
      this.computeGrid();
    }
  }

  /** What a FilterBar sends: the active choices, read as a phrase. */
  filterSummary(): string {
    return this.barFilters
      .filter((filter) => this.filterActive(filter))
      .map((filter) => `${filter.label}: ${this.filterValueText(filter)}`)
      .join(', ');
  }

  filterValueText(filter: SurfaceFilter): string {
    switch (filter.type) {
      case 'multi':
        return Object.keys(filter.chosen)
          .filter((option) => filter.chosen[option])
          .join(' or ');
      case 'range':
        return filter.min !== '' && filter.max !== ''
          ? `${filter.min} to ${filter.max}`
          : filter.min !== ''
            ? `at least ${filter.min}`
            : `at most ${filter.max}`;
      case 'date':
        return filter.from !== '' && filter.to !== ''
          ? `${filter.from} to ${filter.to}`
          : filter.from || filter.to;
      case 'toggle':
        return filter.on ? 'yes' : 'no';
      default:
        return filter.value;
    }
  }

  // --- cells ---------------------------------------------------------------

  /** A `{ value, tone }` cell unwrapped to its value; anything else unchanged. */
  private cellValue(raw: OpenUiValue | undefined): OpenUiValue | undefined {
    if (
      typeof raw === 'object' &&
      raw !== null &&
      !Array.isArray(raw) &&
      !isNode(raw) &&
      'value' in raw
    ) {
      return (raw as Record<string, OpenUiValue>)['value'];
    }
    return raw;
  }

  private cellTone(raw: OpenUiValue | undefined, column: GridColumn): string {
    if (
      typeof raw === 'object' &&
      raw !== null &&
      !Array.isArray(raw) &&
      !isNode(raw) &&
      typeof (raw as Record<string, OpenUiValue>)['tone'] === 'string'
    ) {
      return (raw as Record<string, OpenUiValue>)['tone'] as string;
    }
    // A status column with no tone still deserves a colour: the words agents use for
    // these states are a short, stable list.
    if (column.type === 'status') {
      return OpenUiRendererComponent.TONE_WORDS[this.rawText(raw).trim().toLowerCase()] ?? '';
    }
    return '';
  }

  private static readonly TONE_WORDS: Record<string, string> = {
    healthy: 'success',
    ok: 'success',
    up: 'success',
    live: 'success',
    active: 'success',
    passed: 'success',
    success: 'success',
    succeeded: 'success',
    complete: 'success',
    completed: 'success',
    degraded: 'warning',
    warn: 'warning',
    warning: 'warning',
    pending: 'warning',
    queued: 'warning',
    running: 'warning',
    slow: 'warning',
    idle: 'warning',
    stale: 'warning',
    failed: 'danger',
    failure: 'danger',
    error: 'danger',
    down: 'danger',
    critical: 'danger',
    cancelled: 'danger',
    canceled: 'danger',
    'timed out': 'danger',
    timeout: 'danger',
    unknown: '',
  };

  private buildCell(raw: OpenUiValue | undefined, column: GridColumn): GridCell {
    const value = this.cellValue(raw);
    const spark =
      column.type === 'spark' && Array.isArray(value)
        ? OpenUiRendererComponent.sparkPoints(value.map((point) => Number(point ?? 0)))
        : '';
    return {
      text: spark ? '' : this.cellText(raw, column),
      tone: this.cellTone(raw, column),
      type: column.type,
      spark,
      trend: column.type === 'trend' ? this.trendOf(value) : '',
    };
  }

  private trendOf(value: OpenUiValue | undefined): string {
    if (typeof value === 'number') {
      return value > 0 ? 'up' : value < 0 ? 'down' : 'flat';
    }
    const text = String(value ?? '').trim().toLowerCase();
    if (text === 'up' || text === 'down' || text === 'flat') {
      return text;
    }
    const number = this.rawNumber(value ?? null);
    return number === null ? 'flat' : number > 0 ? 'up' : number < 0 ? 'down' : 'flat';
  }

  /** A sparkline as polyline points over a 60x18 box. */
  private static sparkPoints(values: number[]): string {
    const usable = values.filter((value) => Number.isFinite(value));
    if (usable.length < 2) {
      return '';
    }
    const min = Math.min(...usable);
    const max = Math.max(...usable);
    const span = max - min || 1;
    return usable
      .map((value, index) => {
        const x = (index / (usable.length - 1)) * 60;
        const y = 17 - ((value - min) / span) * 16;
        return `${x.toFixed(1)},${y.toFixed(1)}`;
      })
      .join(' ');
  }

  /** The text a cell shows, which is also what search and CSV see. */
  private cellText(raw: OpenUiValue | undefined, column: GridColumn): string {
    const value = this.cellValue(raw);
    if (value === null || value === undefined || value === '') {
      return '';
    }
    if (Array.isArray(value)) {
      return value.map((item) => String(item ?? '')).join(', ');
    }
    if (typeof value === 'number') {
      switch (column.type) {
        case 'percent':
          return `${OpenUiRendererComponent.formatNumber(value)}%`;
        case 'duration':
          return OpenUiRendererComponent.formatDuration(value);
        default:
          return OpenUiRendererComponent.formatNumber(value);
      }
    }
    return String(value);
  }

  private static formatNumber(value: number): string {
    return new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(value);
  }

  private static formatDuration(seconds: number): string {
    if (!Number.isFinite(seconds)) {
      return '';
    }
    if (Math.abs(seconds) < 60) {
      return `${OpenUiRendererComponent.formatNumber(Math.round(seconds * 10) / 10)}s`;
    }
    if (Math.abs(seconds) < 3600) {
      const minutes = Math.floor(seconds / 60);
      return `${minutes}m ${Math.round(seconds - minutes * 60)}s`;
    }
    const hours = Math.floor(seconds / 3600);
    return `${hours}h ${Math.round((seconds - hours * 3600) / 60)}m`;
  }

  /** A cell as plain text, with no formatting — what filters compare against. */
  private rawText(raw: OpenUiValue | undefined): string {
    const value = this.cellValue(raw);
    return value === null || value === undefined ? '' : String(value);
  }

  /**
   * A cell as a number, or null when it is not one.
   *
   * Deliberately strict about what counts: a model identifier like
   * `claude-sonnet-5-5` must not read as -5, or sorting a text column silently
   * reorders it by a number nobody can see.
   */
  private rawNumber(raw: OpenUiValue | undefined): number | null {
    const value = this.cellValue(raw);
    if (typeof value === 'number') {
      return Number.isFinite(value) ? value : null;
    }
    if (typeof value !== 'string') {
      return null;
    }
    const match = /^[^0-9+-]*([+-]?\d+(?:[\d,]*\d)?(?:\.\d+)?)\s*[a-zA-Z%‰]*$/.exec(value.trim());
    if (!match) {
      return null;
    }
    const number = Number(match[1].replace(/,/g, ''));
    return Number.isFinite(number) ? number : null;
  }

  private rawDate(raw: OpenUiValue | undefined): number | null {
    const text = this.rawText(raw);
    if (!text) {
      return null;
    }
    const stamp = Date.parse(text);
    return Number.isFinite(stamp) ? stamp : null;
  }

  private compareCells(
    a: OpenUiValue | undefined,
    b: OpenUiValue | undefined,
    column: GridColumn
  ): number {
    if (column.type === 'date') {
      const left = this.rawDate(a);
      const right = this.rawDate(b);
      if (left !== null && right !== null) {
        return left - right;
      }
    }
    const left = this.rawNumber(a);
    const right = this.rawNumber(b);
    if (left !== null && right !== null) {
      return left - right;
    }
    return this.rawText(a).localeCompare(this.rawText(b), undefined, {
      numeric: true,
      sensitivity: 'base',
    });
  }

  /**
   * Footer totals.
   *
   * Only `number` and `currency` columns are summed. A percentage column adds up to
   * nonsense — 94% + 96% is not 190% of anything — and a duration total is rarely the
   * figure anyone wants, so those cells stay blank rather than lie.
   */
  private totalCells(
    records: Record<string, OpenUiValue>[],
    columns: GridColumn[]
  ): GridCell[] {
    return columns.map((column, index) => {
      const blank: GridCell = { text: '', tone: '', type: column.type, spark: '', trend: '' };
      if (index === 0) {
        return { ...blank, text: 'Total', type: 'text' };
      }
      if (column.type !== 'number' && column.type !== 'currency') {
        return blank;
      }
      let sum = 0;
      let seen = false;
      records.forEach((record) => {
        const value = this.rawNumber(record[column.key]);
        if (value !== null) {
          sum += value;
          seen = true;
        }
      });
      return { ...blank, text: seen ? OpenUiRendererComponent.formatNumber(sum) : '' };
    });
  }

  // --- ListView ------------------------------------------------------------

  // --- KpiCards ------------------------------------------------------------

  kpiTiles: KpiTile[] = [];

  private initKpis(node: OpenUiNode): void {
    this.kpiTiles = this.rows(node, 0).map((row): KpiTile => {
      const points = Array.isArray(row['spark'])
        ? row['spark'].map((point) => Number(point ?? 0)).filter((point) => Number.isFinite(point))
        : [];
      const spark = OpenUiRendererComponent.sparkPoints(points);
      const last = spark ? spark.split(' ').pop()!.split(',') : ['0', '0'];
      const trend = this.text(row, 'trend', 'flat');
      return {
        label: this.text(row, 'label'),
        // A figure the agent sent as a number is formatted here; one it sent as a
        // string ("284 Cr", "4.8s") is already written the way it wants reading.
        value:
          typeof row['value'] === 'number'
            ? OpenUiRendererComponent.grouped(row['value'])
            : this.text(row, 'value'),
        icon: this.text(row, 'icon'),
        change: this.text(row, 'change'),
        trend,
        deltaTone: OpenUiRendererComponent.deltaTone(trend, this.text(row, 'goodWhen')),
        hint: this.text(row, 'hint'),
        spark,
        sparkDotX: Number(last[0]) || 0,
        sparkDotY: Number(last[1]) || 0,
        action: this.text(row, 'action'),
      };
    });
  }

  /**
   * Whether a delta is good news, bad news, or neither-stated.
   *
   * `trend` in the language is a DIRECTION, so there is no answer until the item
   * states which direction is good -- `goodWhen: "up" | "down"`. Same rule as the
   * dashboard's own KPI cards, which carry `deltaGood` and derive the tone from
   * direction x that flag (dashboard.component.ts, `deltaTone`).
   *
   * Absent the statement this returns '' and the delta stays in text ink: a
   * renderer that guessed would be inventing a judgement, which is worse than an
   * invented number because it looks like analysis.
   */
  private static deltaTone(trend: string, goodWhen: string): string {
    const good = goodWhen.trim().toLowerCase();
    if (good !== 'up' && good !== 'down') {
      return '';
    }
    // "flat" and anything unrecognised move in no direction, so they are neither
    // good nor bad however the item answered.
    if (trend !== 'up' && trend !== 'down') {
      return '';
    }
    return trend === good ? 'good' : 'bad';
  }

  listView: ListViewModel | null = null;

  private listItems: ListItem[] = [];
  private listGroupBy = '';
  private listQuery = '';
  private listSettings = { title: '', search: false, dense: false, emptyText: '', malformed: false };

  private initList(node: OpenUiNode): void {
    const options = this.obj(node, 2);
    this.listGroupBy = this.textOf(options['groupBy']);
    this.listSettings = {
      title: this.str(node, 0),
      search: options['search'] === true,
      dense: options['dense'] === true,
      emptyText: this.textOf(options['emptyText']),
      malformed: this.malformed(node, 1),
    };
    this.listItems = this.rows(node, 1).map((row) => ({
      title: this.text(row, 'title'),
      subtitle: this.text(row, 'subtitle'),
      value: this.text(row, 'value'),
      meta: this.text(row, 'meta'),
      icon: this.text(row, 'icon'),
      status: this.text(row, 'status'),
      tone:
        OpenUiRendererComponent.TONE_WORDS[this.text(row, 'status').trim().toLowerCase()] ?? '',
      trend: this.text(row, 'trend'),
      spark: Array.isArray(row['spark'])
        ? OpenUiRendererComponent.sparkPoints(row['spark'].map((point) => Number(point ?? 0)))
        : '',
      action: this.text(row, 'action'),
      group: this.listGroupBy ? this.textOf(row[this.listGroupBy]) : '',
    }));
    this.listQuery = '';
    this.computeList();
  }

  private computeList(): void {
    const needle = this.listQuery.trim().toLowerCase();
    const matched = needle
      ? this.listItems.filter((item) =>
          `${item.title} ${item.subtitle} ${item.value} ${item.meta} ${item.status}`
            .toLowerCase()
            .includes(needle)
        )
      : this.listItems;

    const groups: ListGroup[] = [];
    if (this.listGroupBy) {
      const buckets = new Map<string, ListItem[]>();
      matched.forEach((item) => {
        const label = item.group;
        const bucket = buckets.get(label) ?? [];
        bucket.push(item);
        buckets.set(label, bucket);
      });
      buckets.forEach((items, label) => groups.push({ label, items }));
    } else {
      groups.push({ label: '', items: matched });
    }

    this.listView = {
      title: this.listSettings.title,
      search: this.listSettings.search,
      query: this.listQuery,
      dense: this.listSettings.dense,
      emptyText: this.listSettings.emptyText,
      groups,
      matched: matched.length,
      malformed: this.listSettings.malformed,
    };
  }

  onListSearch(query: string): void {
    this.listQuery = query;
    this.computeList();
  }

  // --- Tabs ----------------------------------------------------------------

  activeTab = 0;

  private initTabs(node: OpenUiNode): void {
    const active = this.str(node, 2);
    const index = this.stringList(node, 0).indexOf(active);
    this.activeTab = index >= 0 ? index : 0;
  }

  /** The panel for the open tab, or null while the program is still streaming. */
  tabPanel(node: OpenUiNode): OpenUiNode | null {
    const panels = this.nodes(node, 1);
    return panels[this.activeTab] ?? panels[0] ?? null;
  }

  // --- the remaining plain-template blocks ---------------------------------

  /** Grid columns, clamped to the 1-4 the language allows. */
  gridColumnCount(node: OpenUiNode): number {
    return Math.min(4, Math.max(1, Math.round(this.num(node, 1, 2)) || 2));
  }

  timelineEvents(node: OpenUiNode): {
    time: string;
    title: string;
    detail: string;
    status: string;
  }[] {
    return this.rows(node, 1).map((row) => ({
      time: this.text(row, 'time'),
      title: this.text(row, 'title'),
      detail: this.text(row, 'detail'),
      status: this.text(row, 'status', 'info'),
    }));
  }

  statusItems(node: OpenUiNode): {
    name: string;
    status: string;
    detail: string;
    value: string;
  }[] {
    return this.rows(node, 1).map((row) => ({
      name: this.text(row, 'name'),
      status: this.text(row, 'status', 'unknown'),
      detail: this.text(row, 'detail'),
      value: this.text(row, 'value'),
    }));
  }

  progressRows(node: OpenUiNode): {
    name: string;
    valueText: string;
    targetText: string;
    hint: string;
    pct: number;
    tone: string;
  }[] {
    return this.rows(node, 1).map((row) => {
      const value = this.n(row, 'value');
      const target = this.n(row, 'target');
      const ratio = target > 0 ? value / target : 0;
      return {
        name: this.text(row, 'name'),
        valueText: OpenUiRendererComponent.grouped(value),
        targetText: OpenUiRendererComponent.grouped(target),
        hint: this.text(row, 'hint'),
        pct: Math.min(100, Math.max(0, Math.round(ratio * 100))),
        tone: ratio >= 1 ? 'success' : ratio >= 0.75 ? 'warning' : 'danger',
      };
    });
  }

  badgeTone(tone: string): string {
    return ['success', 'warning', 'danger', 'info'].includes(tone) ? tone : 'neutral';
  }

  calloutIcon(tone: string): string {
    switch (tone) {
      case 'success':
        return 'check_circle';
      case 'warning':
        return 'warning';
      case 'danger':
        return 'error';
      default:
        return 'info';
    }
  }

  // --- interaction ---------------------------------------------------------

  /** A Button sends its action text back as the next user message. */
  onButton(node: OpenUiNode): void {
    const label = this.str(node, 0);
    const action = this.str(node, 1) || label;
    if (action) {
      this.submit.emit({ action });
    }
  }

  fields(node: OpenUiNode): Field[] {
    return this.rows(node, 1).map((row) => ({
      name: this.text(row, 'name'),
      label: this.text(row, 'label', this.text(row, 'name')),
      type: this.text(row, 'type', 'text'),
      placeholder: row['placeholder'] === undefined ? undefined : this.text(row, 'placeholder'),
      options: Array.isArray(row['options']) ? row['options'].map((o) => String(o)) : undefined,
      required: row['required'] === true,
      value: row['value'],
    }));
  }

  formValue(formName: string, field: Field): unknown {
    const state = (this.formState[formName] ??= {});
    if (!(field.name in state)) {
      state[field.name] = field.value ?? (field.type === 'toggle' || field.type === 'checkbox' ? false : '');
    }
    return state[field.name];
  }

  setFormValue(formName: string, fieldName: string, value: unknown): void {
    (this.formState[formName] ??= {})[fieldName] = value;
  }

  onFormSubmit(node: OpenUiNode): void {
    const name = this.str(node, 0, 'form');
    const action = this.str(node, 3) || this.str(node, 2, 'Submit');
    this.submit.emit({ action, values: { ...(this.formState[name] ?? {}) } });
  }

  onSelectSubmit(node: OpenUiNode): void {
    const label = this.str(node, 0, 'selection');
    const chosen = this.selectState[label];
    if (!chosen) {
      return;
    }
    const action = this.str(node, 3);
    this.submit.emit({ action: action ? `${action}: ${chosen}` : chosen });
  }

  onAnswer(option: Record<string, OpenUiValue>): void {
    const label = this.text(option, 'label');
    if (label) {
      this.submit.emit({ action: label });
    }
  }

  // --- interactive controls ------------------------------------------------
  //
  // SearchBar, FilterBar, SegmentedControl and DateRange all end in the same place a
  // Button does: one `submit` event carrying the reader's next question. They differ
  // only in where the `{value}` comes from.

  /** SearchBar text. */
  controlValue = '';
  /** SearchBar scope, '' until the reader narrows. */
  controlScope = '';
  /** SegmentedControl / DateRange selection. */
  segmentValue = '';
  rangeFrom = '';
  rangeTo = '';

  /**
   * An action string with the reader's input substituted in.
   *
   * `{value}` is what the spec documents and `{query}` is what rule 7 also mentions,
   * so both are honoured. An action with no placeholder still has to carry the input
   * somewhere, or the reader's choice is silently dropped — appending it matches what
   * SelectPrompt already does.
   */
  private fillAction(action: string, value: string, scope = ''): string {
    if (!action) {
      return value;
    }
    const scoped = action.replace(/\{scope\}/g, scope);
    if (/\{value\}|\{query\}/.test(scoped)) {
      return scoped.replace(/\{value\}|\{query\}/g, value);
    }
    return value ? `${scoped}: ${value}` : scoped;
  }

  onSearchBar(node: OpenUiNode): void {
    const query = this.controlValue.trim();
    if (!query) {
      return;
    }
    const scopes = this.stringList(node, 2);
    const scope = this.controlScope || scopes[0] || '';
    this.submit.emit({ action: this.fillAction(this.str(node, 1), query, scope) });
  }

  onSegment(node: OpenUiNode, option: string): void {
    this.segmentValue = option;
    this.submit.emit({ action: this.fillAction(this.str(node, 3), option) });
  }

  onPreset(node: OpenUiNode, preset: Record<string, OpenUiValue>): void {
    const value = this.text(preset, 'value', this.text(preset, 'label'));
    if (!value) {
      return;
    }
    this.segmentValue = value;
    this.submit.emit({ action: this.fillAction(this.str(node, 3), value) });
  }

  onCustomRange(node: OpenUiNode): void {
    if (!this.rangeFrom || !this.rangeTo) {
      return;
    }
    this.segmentValue = '';
    this.submit.emit({
      action: this.fillAction(this.str(node, 3), `${this.rangeFrom} to ${this.rangeTo}`),
    });
  }

  onFilterBar(node: OpenUiNode): void {
    const summary = this.filterSummary();
    if (!summary) {
      return;
    }
    this.submit.emit({ action: this.fillAction(this.str(node, 1), summary) });
  }

  /** Bubble a nested renderer's submission up unchanged. */
  relay(event: OpenUiSubmission): void {
    this.submit.emit(event);
  }

  /** Field types that render as a plain <input>. */
  private static readonly SPECIAL_FIELD_TYPES = [
    'select',
    'multiselect',
    'textarea',
    'toggle',
    'checkbox',
    'radio',
  ];

  isPlainInput(field: Field): boolean {
    return !OpenUiRendererComponent.SPECIAL_FIELD_TYPES.includes(field.type);
  }

  inputType(field: Field): string {
    switch (field.type) {
      case 'number':
        return 'number';
      case 'date':
        return 'date';
      case 'email':
        return 'email';
      default:
        return 'text';
    }
  }

  /** Material icon name for an OpenUI icon keyword. */
  iconFor(name: string): string {
    const icons: Record<string, string> = {
      'pie-chart': 'pie_chart',
      'bar-chart': 'bar_chart',
      'trending-up': 'trending_up',
      'trending-down': 'trending_down',
      dollar: 'payments',
      wallet: 'account_balance_wallet',
      users: 'group',
      percent: 'percent',
      target: 'crisis_alert',
      activity: 'timeline',
      clock: 'schedule',
      alert: 'warning',
      check: 'check_circle',
      cpu: 'memory',
      database: 'storage',
      zap: 'bolt',
      grid: 'grid_view',
      search: 'search',
      filter: 'filter_alt',
      layers: 'layers',
    };
    return icons[name] ?? 'insights';
  }

  trendIcon(trend: string): string {
    return trend === 'up' ? 'arrow_upward' : trend === 'down' ? 'arrow_downward' : 'remove';
  }

  trackByIndex(index: number): number {
    return index;
  }
}
