import { Component, Input, OnChanges, SimpleChanges, NgZone } from '@angular/core';

@Component({
  selector: 'app-stats-card',
  templateUrl: './stats-card.component.html',
  styleUrls: ['./stats-card.component.scss']
})
export class StatsCardComponent implements OnChanges {
  @Input() title: string = '';
  @Input() value: string | number = '';
  @Input() icon: string = '';
  @Input() color: string = 'primary';
  @Input() trend?: number;
  @Input() subtitle?: string;

  displayValue: string | number = '';
  Math = Math;

  constructor(private ngZone: NgZone) {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['value']) {
      const delay = changes['value'].firstChange ? 300 : 0;
      setTimeout(() => this.animateValue(changes['value'].currentValue), delay);
    }
  }

  private animateValue(target: string | number): void {
    if (typeof target === 'string') {
      const match = String(target).match(/^([\d.]+)(.*)$/);
      if (match) {
        this.runCountUp(parseFloat(match[1]), match[2]);
      } else {
        this.displayValue = target;
      }
    } else if (typeof target === 'number') {
      this.runCountUp(target, '');
    } else {
      this.displayValue = target;
    }
  }

  private runCountUp(to: number, suffix: string): void {
    if (to === 0) { this.displayValue = suffix ? `0${suffix}` : 0; return; }
    const duration = 900;
    const start = performance.now();
    const isDecimal = (to % 1 !== 0);

    this.ngZone.runOutsideAngular(() => {
      const tick = (now: number) => {
        const elapsed = now - start;
        const progress = Math.min(elapsed / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);
        const current = to * eased;
        const formatted = isDecimal ? current.toFixed(1) : Math.round(current).toString();

        this.ngZone.run(() => {
          this.displayValue = suffix ? formatted + suffix : formatted;
        });

        if (progress < 1) {
          requestAnimationFrame(tick);
        } else {
          this.ngZone.run(() => {
            this.displayValue = suffix ? (isDecimal ? to.toFixed(1) : to.toString()) + suffix : to;
          });
        }
      };
      requestAnimationFrame(tick);
    });
  }
}
