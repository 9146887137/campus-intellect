import {
  ArcElement,
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  ChartConfiguration,
  ChartType,
  DoughnutController,
  Filler,
  Legend,
  LineController,
  LineElement,
  LinearScale,
  PointElement,
  RadarController,
  RadialLinearScale,
  Tooltip,
  TooltipItem,
} from 'chart.js';

/**
 * Chart.js, dressed as this product.
 *
 * <p>Everything a chart looks like lives here rather than in the screens that
 * draw them: a bar on the staff profile and a bar on the department dashboard
 * are the same bar, and a change to how this product draws data is a change to
 * one file. A screen says what its data is; it never says what grey a gridline
 * is.
 *
 * <p>Only the controllers this application actually draws are registered.
 * Chart.js ships every chart type it has ever had, and registering the lot
 * would put all of them in the bundle to draw four.
 */
Chart.register(
  BarController, BarElement,
  LineController, LineElement, PointElement, Filler,
  DoughnutController, ArcElement,
  RadarController, RadialLinearScale,
  CategoryScale, LinearScale,
  Tooltip, Legend,
);

/** What goes in the hole of a doughnut. */
export interface CentreText {
  /** The large figure. */
  figure: string;
  /** The small line under it. */
  caption: string;
}

/**
 * The two plugins below take their settings the way every other Chart.js
 * plugin does, so a chart configures them beside `legend` and `tooltip`
 * rather than through a property smuggled onto the options object.
 */
declare module 'chart.js' {
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  interface PluginOptionsByType<TType extends ChartType> {
    campusValueLabels?: { suffix?: string } | false;
    campusCentre?: CentreText | false;
  }
}

/** What a token resolves to before the stylesheet has loaded. */
const FALLBACKS: Record<string, string> = {
  '--cmp-series-1': '#1290e0',
  '--cmp-series-2': '#eb6834',
  '--cmp-series-3': '#1baf7a',
  '--cmp-series-4': '#eda100',
  '--cmp-series-5': '#e87ba4',
  '--cmp-series-6': '#008300',
  '--cmp-series-7': '#6250d6',
  '--cmp-series-8': '#e34948',
  '--cmp-chart-grid': '#ebebeb',
  '--cmp-chart-axis': '#828282',
  '--cmp-chart-track': '#f1f1f1',
  '--cmp-chart-ink': '#1a1a1a',
  '--cmp-chart-tooltip-bg': '#00233e',
  '--cmp-surface': '#ffffff',
};

/**
 * One design token, as a colour Chart.js can paint with.
 *
 * <p>A canvas cannot read a CSS variable - it is painted, not styled - so the
 * value is resolved here. Reading the token rather than repeating the hex is
 * what keeps a re-theme a change to the stylesheet alone.
 */
export function token(name: string): string {
  if (typeof window === 'undefined' || typeof getComputedStyle !== 'function') {
    return FALLBACKS[name] ?? '#1290e0';
  }
  const resolved = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  return resolved || FALLBACKS[name] || '#1290e0';
}

/** The eight series hues, in the order the validator passed them in. */
export function seriesColours(): string[] {
  return [1, 2, 3, 4, 5, 6, 7, 8].map((slot) => token(`--cmp-series-${slot}`));
}

/**
 * The hue for one slot.
 *
 * <p>Slots are assigned in order and never cycled: a ninth series is a sign
 * the chart is showing too much rather than a reason to reuse the first
 * colour, so anything past the eighth is drawn in the axis grey and reads as
 * "other".
 */
export function seriesColour(index: number): string {
  const colours = seriesColours();
  return index < colours.length ? colours[index] : token('--cmp-chart-axis');
}

/** The product's type, as a canvas wants it. */
const FONT_FAMILY = "'Poppins', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";

/** A translucent version of a hex colour, for the area under a line. */
export function translucent(hex: string, alpha: number): string {
  const value = hex.replace('#', '');
  const full = value.length === 3 ? value.split('').map((part) => part + part).join('') : value;
  const red = parseInt(full.slice(0, 2), 16);
  const green = parseInt(full.slice(2, 4), 16);
  const blue = parseInt(full.slice(4, 6), 16);

  if ([red, green, blue].some((channel) => Number.isNaN(channel))) {
    return hex;
  }
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`;
}

/**
 * Writes the figure at the end of each bar.
 *
 * <p>A reader should not have to measure a bar against a gridline to find out
 * what it says. Three of this product's eight series hues sit below the
 * contrast floor against a white card, and the rule for those is that the
 * figure is written rather than left to the colour - so it is written on every
 * bar chart, not only on those.
 *
 * <p>Zero is skipped. A row of "0h" across a week nobody teaches is noise, and
 * the missing bar has already said it.
 */
export const valueLabelsPlugin = {
  id: 'campusValueLabels',
  afterDatasetsDraw(chart: Chart): void {
    const settings = chart.options.plugins?.campusValueLabels;
    if (!settings) {
      return;
    }

    const suffix = settings.suffix ?? '';
    const horizontal = chart.options.indexAxis === 'y';
    const context = chart.ctx;

    context.save();
    context.fillStyle = token('--cmp-chart-ink');
    context.font = `500 11px ${FONT_FAMILY}`;
    context.textAlign = horizontal ? 'left' : 'center';
    context.textBaseline = horizontal ? 'middle' : 'bottom';

    chart.data.datasets.forEach((dataset, datasetIndex) => {
      const meta = chart.getDatasetMeta(datasetIndex);
      if (meta.hidden) {
        return;
      }

      meta.data.forEach((element, pointIndex) => {
        const value = Number(dataset.data[pointIndex] ?? 0);
        if (!Number.isFinite(value) || value === 0) {
          return;
        }

        const text = `${Math.round(value * 10) / 10}${suffix}`;
        const { x, y } = element.getProps(['x', 'y'], true) as { x: number; y: number };
        context.fillText(text, horizontal ? x + 6 : x, horizontal ? y : y - 6);
      });
    });

    context.restore();
  },
};

/**
 * Writes a figure in the middle of a doughnut.
 *
 * <p>A ring without one leaves the reader to add the slices up, which is the
 * one thing the shape is bad at.
 */
export const centreTextPlugin = {
  id: 'campusCentre',
  afterDraw(chart: Chart): void {
    const centre = chart.options.plugins?.campusCentre;
    if (!centre) {
      return;
    }

    const arc = chart.getDatasetMeta(0).data[0] as unknown as { x: number; y: number } | undefined;
    if (!arc) {
      return;
    }

    const context = chart.ctx;
    context.save();
    context.textAlign = 'center';
    context.textBaseline = 'middle';

    context.fillStyle = token('--cmp-chart-ink');
    context.font = `600 20px ${FONT_FAMILY}`;
    context.fillText(centre.figure ?? '', arc.x, arc.y - 6);

    context.fillStyle = token('--cmp-chart-axis');
    context.font = `500 11px ${FONT_FAMILY}`;
    context.fillText(centre.caption ?? '', arc.x, arc.y + 13);

    context.restore();
  },
};

Chart.register(valueLabelsPlugin, centreTextPlugin);

/**
 * Anything this product knows how to draw.
 *
 * <p>Named rather than left as Chart.js's own open configuration type: the
 * library's type covers every chart it has ever shipped, and a screen passing
 * one of those would compile and then fail to draw, because the controller
 * for it was never registered above.
 */
export type CampusChart =
  | ChartConfiguration<'bar'>
  | ChartConfiguration<'line'>
  | ChartConfiguration<'doughnut'>
  | ChartConfiguration<'radar'>;

/** One point on a chart: a label and a figure. */
export interface Point {
  label: string;
  value: number;
  /** What the tooltip says instead of the bare figure. */
  note?: string;
}

/** The tooltip, the legend and the motion every chart here shares. */
function basePlugins(points: Point[], suffix: string) {
  return {
    legend: { display: false as const },
    tooltip: {
      backgroundColor: token('--cmp-chart-tooltip-bg'),
      titleFont: { family: FONT_FAMILY, size: 12, weight: 600 },
      bodyFont: { family: FONT_FAMILY, size: 12 },
      padding: 10,
      cornerRadius: 6,
      displayColors: false,
      callbacks: {
        label: (item: TooltipItem<ChartType>) =>
          points[item.dataIndex]?.note ?? `${item.formattedValue}${suffix}`,
      },
    },
  };
}

/** A category axis: labels, no grid, no border. */
function categoryAxis(rotate = false) {
  return {
    grid: { display: false },
    border: { display: false },
    ticks: {
      color: token('--cmp-chart-axis'),
      font: { family: FONT_FAMILY, size: 11, weight: 500 },
      autoSkip: false,
      maxRotation: rotate ? 40 : 0,
    },
  };
}

/** A value axis: a recessive grid and nothing else. */
function valueAxis(max: number | undefined, suffix: string) {
  return {
    beginAtZero: true,
    max,
    grace: max === undefined ? ('12%' as const) : undefined,
    grid: { color: token('--cmp-chart-grid'), drawTicks: false },
    border: { display: false },
    ticks: {
      color: token('--cmp-chart-axis'),
      font: { family: FONT_FAMILY, size: 11 },
      padding: 8,
      maxTicksLimit: 5,
      callback: (value: string | number) => `${value}${suffix}`,
    },
  };
}

/** How a bar chart differs from the defaults. */
export interface BarOptions {
  /** True draws the bars across rather than up, for long category names. */
  horizontal?: boolean;
  /** The top of the value axis. A rate is read against 100, not its own best. */
  max?: number;
  /** Written after every figure: 'h', '%'. */
  suffix?: string;
  /** One hue for the series, or one per bar where the bars are the categories. */
  colours?: string[];
}

/** A single-series bar chart, up or across. */
export function barChart(points: Point[], options: BarOptions = {}): ChartConfiguration<'bar'> {
  const horizontal = options.horizontal === true;
  const suffix = options.suffix ?? '';
  const colours = options.colours ?? [token('--cmp-series-1')];

  return {
    type: 'bar',
    data: {
      labels: points.map((point) => point.label),
      datasets: [{
        data: points.map((point) => point.value),
        backgroundColor: colours.length === 1
          ? colours[0]
          : points.map((_, index) => colours[index % colours.length]),
        borderRadius: 4,
        borderSkipped: false,
        maxBarThickness: horizontal ? 18 : 36,
        categoryPercentage: 0.72,
        barPercentage: 0.85,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: { duration: 320 },
      indexAxis: horizontal ? 'y' : 'x',
      layout: { padding: { top: 16, right: horizontal ? 46 : 2 } },
      scales: horizontal
        ? { x: { ...valueAxis(options.max, suffix), display: false }, y: categoryAxis() }
        : { x: categoryAxis(points.length > 7), y: valueAxis(options.max, suffix) },
      plugins: {
        ...basePlugins(points, suffix),
        campusValueLabels: { suffix },
      },
    },
  };
}

/** How a doughnut differs from the defaults. */
export interface DoughnutOptions {
  /** Written after every figure. */
  suffix?: string;
  /**
   * The slice colours, where they mean something.
   *
   * <p>Left out, the slices take the series hues in order. Passed, they are
   * usually the status colours - a pass and a failure are a state, not two
   * categories, and the product has one pair of colours for that.
   */
  colours?: string[];
}

/** A doughnut with a figure in the hole. */
export function doughnutChart(
  points: Point[],
  centre: CentreText,
  options: DoughnutOptions = {},
): ChartConfiguration<'doughnut'> {
  const suffix = options.suffix ?? '';

  return {
    type: 'doughnut',
    data: {
      labels: points.map((point) => point.label),
      datasets: [{
        data: points.map((point) => point.value),
        backgroundColor: points.map((_, index) => options.colours?.[index] ?? seriesColour(index)),
        /* A ring reads as separate slices rather than one band because each
           one is cut from the card it sits on. */
        borderColor: token('--cmp-surface'),
        borderWidth: 2,
        hoverOffset: 6,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: { duration: 320 },
      cutout: '64%',
      plugins: {
        ...basePlugins(points, suffix),
        campusCentre: centre,
      },
    },
  };
}

/** A line over time, with the area under it filled. */
export function lineChart(
  points: Point[],
  options: { max?: number; suffix?: string } = {},
): ChartConfiguration<'line'> {
  const suffix = options.suffix ?? '';
  const colour = token('--cmp-series-1');

  return {
    type: 'line',
    data: {
      labels: points.map((point) => point.label),
      datasets: [{
        data: points.map((point) => point.value),
        borderColor: colour,
        backgroundColor: translucent(colour, 0.12),
        borderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6,
        pointBackgroundColor: colour,
        pointBorderColor: token('--cmp-surface'),
        pointBorderWidth: 2,
        tension: 0.32,
        fill: true,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: { duration: 320 },
      /* The whole column responds, not the four pixels of the point: a
         reader should not have to hit a dot to read a month. */
      interaction: { mode: 'index', intersect: false },
      scales: { x: categoryAxis(points.length > 7), y: valueAxis(options.max, suffix) },
      plugins: basePlugins(points, suffix),
    },
  };
}

/**
 * A radar of several readings on one scale.
 *
 * <p>For the case the shape is good at: five answers to the same question,
 * where the shape itself says whether somebody is even across them or strong
 * in one place. Never for measures of different things.
 */
export function radarChart(points: Point[], max: number): ChartConfiguration<'radar'> {
  const colour = token('--cmp-series-1');

  return {
    type: 'radar',
    data: {
      labels: points.map((point) => point.label),
      datasets: [{
        data: points.map((point) => point.value),
        borderColor: colour,
        backgroundColor: translucent(colour, 0.18),
        borderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6,
        pointBackgroundColor: colour,
        pointBorderColor: token('--cmp-surface'),
        pointBorderWidth: 2,
      }],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      animation: { duration: 320 },
      scales: {
        r: {
          min: 0,
          max,
          angleLines: { color: token('--cmp-chart-grid') },
          grid: { color: token('--cmp-chart-grid') },
          pointLabels: {
            color: token('--cmp-chart-axis'),
            font: { family: FONT_FAMILY, size: 11, weight: 500 },
          },
          ticks: { display: false, stepSize: max / 4 },
        },
      },
      plugins: basePlugins(points, ` / ${max}`),
    },
  };
}
