import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { IconComponent } from './icon.component';

/**
 * One headline number.
 *
 * The change against the previous period is coloured by whether it is an
 * improvement, not by its sign: attendance falling 4% and fee arrears falling
 * 4% are not the same news, and a tile that paints every decrease red says the
 * wrong thing about the second one.
 */
@Component({
  selector: 'cmp-stat-tile',
  standalone: true,
  imports: [DecimalPipe, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <p class="label">{{ label }}</p>
    <p class="value">
      @if (isNumber) { {{ $any(value) | number }} } @else { {{ value }} }
    </p>
    @if (deltaPercent !== null && deltaPercent !== undefined) {
      <p class="delta" [class.good]="isGood" [class.bad]="isBad">
        <cmp-icon [name]="deltaPercent >= 0 ? 'chart' : 'chart'" [size]="13" />
        <span>{{ deltaPercent > 0 ? '+' : '' }}{{ deltaPercent }}% {{ periodLabel }}</span>
      </p>
    }
  `,
  styles: [`
    :host {
      display: block;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-sm);
      padding: var(--cmp-s4) var(--cmp-s5);
    }
    .label { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .value { font: var(--cmp-display); color: var(--cmp-text); margin-top: var(--cmp-s1); }
    .delta {
      display: inline-flex; align-items: center; gap: 4px;
      font: var(--cmp-caption); text-transform: none; letter-spacing: 0;
      color: var(--cmp-text-muted); margin-top: var(--cmp-s2);
    }
    .delta.good { color: var(--statusSuccess); }
    .delta.bad  { color: var(--statusDanger); }
  `],
})
export class StatTileComponent {
  @Input({ required: true }) label!: string;
  @Input({ required: true }) value!: number | string;

  /** Change against the previous period. Null hides the line entirely. */
  @Input() deltaPercent: number | null = null;

  /** Which direction counts as better. */
  @Input() improvement: 'UP_IS_GOOD' | 'DOWN_IS_GOOD' | 'NEUTRAL' = 'NEUTRAL';

  /** What the change is measured against, for example "vs last term". */
  @Input() periodLabel = '';

  get isNumber(): boolean {
    return typeof this.value === 'number';
  }

  get isGood(): boolean {
    if (this.deltaPercent === null || this.improvement === 'NEUTRAL' || this.deltaPercent === 0) return false;
    return this.improvement === 'UP_IS_GOOD' ? this.deltaPercent > 0 : this.deltaPercent < 0;
  }

  get isBad(): boolean {
    if (this.deltaPercent === null || this.improvement === 'NEUTRAL' || this.deltaPercent === 0) return false;
    return !this.isGood;
  }
}
