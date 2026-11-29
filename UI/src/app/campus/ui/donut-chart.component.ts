import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

/** One slice. The label is already translated by the caller. */
export interface DonutSlice {
  label: string;
  value: number;
  /** A CSS colour, usually one of the status tokens. */
  colour: string;
}

/**
 * A ring with a figure in the middle, as core's dashboards draw one.
 *
 * Inline SVG rather than a charting library: three numbers and a legend do not
 * justify another dependency to load, theme and keep up to date.
 *
 * Slices are drawn with `stroke-dasharray` on one circle each, which is what
 * makes the ring resize cleanly - there are no paths to recompute, only two
 * lengths per slice.
 */
@Component({
  selector: 'cmp-donut-chart',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (total > 0) {
      <div class="chart">
        <svg viewBox="0 0 42 42" role="img" [attr.aria-label]="ariaLabel">
          <circle class="track" cx="21" cy="21" r="15.9" />
          @for (arc of arcs(); track arc.label) {
            <circle
              cx="21" cy="21" r="15.9"
              [attr.stroke]="arc.colour"
              [attr.stroke-dasharray]="arc.length + ' ' + (100 - arc.length)"
              [attr.stroke-dashoffset]="arc.offset"
            />
          }
          <text x="21" y="20.5" class="figure">{{ total }}</text>
          <text x="21" y="25" class="caption">{{ centreLabel }}</text>
        </svg>

        <ul class="legend">
          @for (slice of slices; track slice.label) {
            <li>
              <span class="dot" [style.background]="slice.colour"></span>
              <span class="name">{{ slice.label }}</span>
              <span class="value">{{ slice.value }}</span>
            </li>
          }
        </ul>
      </div>
    } @else {
      <p class="empty">{{ emptyLabel }}</p>
    }
  `,
  styles: [`
    :host { display: block; }
    .chart { display: flex; align-items: center; gap: var(--cmp-s5); }
    svg { width: 132px; height: 132px; flex: none; transform: rotate(-90deg); }
    circle { fill: none; stroke-width: 4.2; }
    .track { stroke: var(--cmp-surface-sunken); }
    text {
      transform: rotate(90deg);
      transform-origin: 21px 21px;
      text-anchor: middle;
      fill: var(--cmp-text);
    }
    .figure { font: 600 7px var(--cmp-font); }
    .caption { font: 400 2.8px var(--cmp-font); fill: var(--cmp-text-muted); }

    .legend { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); min-width: 0; }
    .legend li { display: flex; align-items: center; gap: var(--cmp-s2); font: var(--cmp-small); }
    .dot { width: 8px; height: 8px; border-radius: 50%; flex: none; }
    .name { color: var(--cmp-text-secondary); }
    .value { margin-left: auto; font-weight: 600; color: var(--cmp-text); font-variant-numeric: tabular-nums; }
    .empty { margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted); }
  `],
})
export class DonutChartComponent {

  /** The slices, in the order they are drawn round the ring. */
  @Input({ required: true }) slices: DonutSlice[] = [];

  /** What the figure in the middle counts, in a word or two. */
  @Input() centreLabel = '';

  /** Shown instead of the ring when there is nothing to draw. */
  @Input() emptyLabel = '';

  /** What the whole chart says aloud, since the shapes say nothing. */
  @Input() ariaLabel = '';

  get total(): number {
    return this.slices.reduce((sum, slice) => sum + slice.value, 0);
  }

  /**
   * Each slice as a length and an offset round a 100-unit circumference.
   *
   * The offsets accumulate, so a slice starts where the one before it ended.
   */
  arcs(): { label: string; colour: string; length: number; offset: number }[] {
    const total = this.total;
    let consumed = 0;

    return this.slices.map((slice) => {
      const length = (slice.value / total) * 100;
      const arc = { label: slice.label, colour: slice.colour, length, offset: -consumed };
      consumed += length;
      return arc;
    });
  }
}
