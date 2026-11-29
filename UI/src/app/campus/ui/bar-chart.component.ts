import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

/** One bar. */
export interface BarPoint {
  /** What goes under the bar. */
  label: string;
  /** The height, in whatever unit the chart is about. */
  value: number;
  /** What the bar says when hovered - the figure in context. */
  title?: string;
}

/**
 * A row of bars for a series over time.
 *
 * Plain elements rather than SVG: the bars are rectangles with labels, and CSS
 * handles that better than a viewBox does - it reflows at any width without
 * recomputing anything.
 *
 * The scale runs to `max` rather than to the tallest bar when given, so a
 * percentage series is read against 100 and not against its own best month.
 */
@Component({
  selector: 'cmp-bar-chart',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (points.length > 0) {
      <div class="chart" role="img" [attr.aria-label]="ariaLabel">
        @for (point of points; track point.label) {
          <div class="column">
            <div class="track">
              <div
                class="bar"
                [style.height.%]="heightOf(point)"
                [attr.title]="point.title || (point.value + suffix)"
              ></div>
            </div>
            <span class="value">{{ point.value }}{{ suffix }}</span>
            <span class="label">{{ point.label }}</span>
          </div>
        }
      </div>
    } @else {
      <p class="empty">{{ emptyLabel }}</p>
    }
  `,
  styles: [`
    :host { display: block; }
    .chart { display: flex; align-items: flex-end; gap: var(--cmp-s3); height: 170px; }
    .column { flex: 1; display: flex; flex-direction: column; align-items: center; gap: var(--cmp-s1); height: 100%; min-width: 0; }
    .track {
      flex: 1;
      width: 100%;
      max-width: 42px;
      display: flex;
      align-items: flex-end;
      background: var(--cmp-surface-sunken);
      border-radius: var(--cmp-r-sm);
      overflow: hidden;
    }
    .bar {
      width: 100%;
      background: var(--accentColor500);
      border-radius: var(--cmp-r-sm) var(--cmp-r-sm) 0 0;
      /* A bar of zero still shows a sliver, so an empty month is visibly a
         month with nothing rather than a month that is missing. */
      min-height: 2px;
    }
    .value { font: var(--cmp-caption); color: var(--cmp-text); font-variant-numeric: tabular-nums; }
    .label { font: var(--cmp-caption); color: var(--cmp-text-muted); white-space: nowrap; }
    .empty { margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted); }
  `],
})
export class BarChartComponent {

  /** The bars, left to right. */
  @Input({ required: true }) points: BarPoint[] = [];

  /** The top of the scale. Zero means scale to the tallest bar. */
  @Input() max = 0;

  /** Printed after each figure, such as a percent sign. */
  @Input() suffix = '';

  /** Shown instead of the bars when the series is empty. */
  @Input() emptyLabel = '';

  @Input() ariaLabel = '';

  heightOf(point: BarPoint): number {
    const ceiling = this.max > 0 ? this.max : Math.max(...this.points.map((p) => p.value), 1);
    return Math.min(100, (point.value / ceiling) * 100);
  }
}
