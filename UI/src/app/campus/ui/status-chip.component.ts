import { ChangeDetectionStrategy, Component, Input, computed, signal } from '@angular/core';

/** How a chip should read. */
export type ChipTone = 'success' | 'warning' | 'danger' | 'info' | 'neutral';

/**
 * A short status, coloured by what it means.
 *
 * The tone is passed in rather than guessed from the text, because the same
 * word means different things in different places - a PENDING admission is
 * normal, a PENDING fee invoice is not - and a component that guesses will
 * eventually guess wrong in the one case somebody notices.
 */
@Component({
  selector: 'cmp-status-chip',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="chip" [class]="tone">{{ label }}</span>`,
  styles: [`
    .chip {
      display: inline-flex;
      align-items: center;
      font: var(--cmp-caption);
      font-size: 12px;
      letter-spacing: .02em;
      /* Sentence case, as core's own chips are: ACTIVE shouts, Active states. */
      padding: 3px var(--cmp-s3);
      border-radius: var(--cmp-r-full);
      white-space: nowrap;
    }
    .success { color: var(--statusSuccess); background: var(--statusSuccessBg); }
    .warning { color: var(--statusWarning); background: var(--statusWarningBg); }
    .danger  { color: var(--statusDanger);  background: var(--statusDangerBg); }
    .info    { color: var(--statusInfo);    background: var(--statusInfoBg); }
    .neutral { color: var(--statusNeutral); background: var(--statusNeutralBg); }
  `],
})
export class StatusChipComponent {
  @Input({ required: true }) label!: string;
  @Input() tone: ChipTone = 'neutral';
}
