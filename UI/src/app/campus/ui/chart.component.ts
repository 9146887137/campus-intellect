import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Input,
  NgZone,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewChild,
  inject,
} from '@angular/core';
import { Chart, ChartConfiguration } from 'chart.js';
import { CampusChart } from './chart-theme';

/**
 * One chart, drawn by Chart.js.
 *
 * <p>The library is the one campus-core already runs, so this application
 * draws its figures with the same engine the rest of the product does rather
 * than adding a second one to learn, theme and keep up to date.
 *
 * <p>What a chart looks like is not decided here - `chart-theme.ts` builds the
 * configuration, this component owns the canvas. A screen calls a builder,
 * hands the result over, and the lifecycle below is the only place a chart is
 * ever created or destroyed.
 *
 * <p>Drawn outside Angular. Chart.js animates on a frame timer, and inside the
 * zone every one of those frames would be a change-detection pass over the
 * page for the sake of a bar that is still growing.
 */
@Component({
  selector: 'cmp-chart',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="frame" [style.height.px]="height">
      <canvas #canvas role="img" [attr.aria-label]="ariaLabel"></canvas>
    </div>

    <!--
      The same figures as words, for a reader who cannot see the canvas and
      for the colour-blind case the palette's contrast warning calls for.
      Three of the eight series hues sit below 3:1 against a white card, and
      the rule for those is that the numbers are available as text.
    -->
    @if (summary.length > 0) {
      <ul class="sr-only">
        @for (row of summary; track row) {
          <li>{{ row }}</li>
        }
      </ul>
    }
  `,
  styles: [`
    :host { display: block; }
    /* Chart.js resizes to its parent, so the parent is what has a height.
       A canvas told to be responsive inside an auto-height box grows without
       bound, one resize observation at a time. */
    .frame { position: relative; width: 100%; min-width: 0; }
    canvas { display: block; }
    .sr-only {
      position: absolute; width: 1px; height: 1px;
      margin: -1px; padding: 0; overflow: hidden;
      clip: rect(0 0 0 0); white-space: nowrap; border: 0;
    }
  `],
})
export class ChartComponent implements AfterViewInit, OnChanges, OnDestroy {

  /** What to draw. Build it with one of the helpers in `chart-theme.ts`. */
  @Input({ required: true }) config!: CampusChart;

  /** How tall the chart is, in pixels. The width is whatever the column gives. */
  @Input() height = 220;

  /** Read out in place of the picture. */
  @Input() ariaLabel = '';

  /** The figures as lines of text, for a screen reader. */
  @Input() summary: string[] = [];

  @ViewChild('canvas') private canvasRef?: ElementRef<HTMLCanvasElement>;

  private readonly zone = inject(NgZone);

  private chart?: Chart;

  /**
   * The type the canvas currently holds.
   *
   * <p>Kept here rather than read back off the chart: Chart.js's own
   * configuration type allows a per-dataset form that has no single type to
   * read, and this component only ever draws the one it was given.
   */
  private drawnType?: string;

  ngAfterViewInit(): void {
    this.draw();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['config'] && !changes['config'].firstChange) {
      this.draw();
    }
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
    this.chart = undefined;
    this.drawnType = undefined;
  }

  /**
   * Creates the chart, or updates the one that is already there.
   *
   * <p>Updating keeps the animation and the hover state; recreating throws
   * both away. Only a change of chart type needs the second, because a bar
   * controller cannot start drawing arcs.
   */
  private draw(): void {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas || !this.config) {
      return;
    }

    this.zone.runOutsideAngular(() => {
      if (this.chart && this.drawnType === this.config.type) {
        this.chart.data = this.config.data as Chart['data'];
        this.chart.options = (this.config.options ?? {}) as Chart['options'];
        this.chart.update();
        return;
      }

      this.chart?.destroy();
      this.chart = new Chart(canvas, this.config as ChartConfiguration);
      this.drawnType = this.config.type;
    });
  }
}
