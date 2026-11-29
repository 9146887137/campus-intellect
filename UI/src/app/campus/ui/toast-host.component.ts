import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';
import { ToastService } from './toast.service';

/**
 * Where the messages are drawn. Mounted once, by the shell.
 *
 * At the top, where campus-core puts its own: somebody who has just pressed a
 * button is looking at the top of the screen, not at the far corner, and the
 * two applications should answer in the same place.
 *
 * Centred rather than tucked to the right, because inside the shell the right
 * of the frame is where core's own messages appear - two stacks in one corner
 * would overlap.
 *
 * role="status" rather than "alert": these report what just happened, and an
 * alert would interrupt whatever a screen reader was in the middle of saying.
 */
@Component({
  selector: 'cmp-toast-host',
  standalone: true,
  imports: [ButtonComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="stack" role="status" aria-live="polite">
      @for (toast of toasts(); track toast.id) {
        <div class="toast" [class]="'toast ' + toast.tone">
          <cmp-icon [name]="iconFor(toast.tone)" [size]="16" />
          <span class="text">{{ toast.message }}</span>
          <cmp-button variant="ghost" size="sm" iconOnly ariaLabel="Dismiss" (click)="toasts().length && service.dismiss(toast.id)">
            <cmp-icon name="close" [size]="14" />
          </cmp-button>
        </div>
      }
    </div>
  `,
  styles: [`
    .stack {
      position: fixed; z-index: 200;
      top: var(--cmp-s4); left: 50%;
      transform: translateX(-50%);
      display: flex; flex-direction: column; align-items: center; gap: var(--cmp-s2);
      pointer-events: none;
    }
    .toast {
      pointer-events: auto;
      display: flex; align-items: center; gap: var(--cmp-s2);
      min-width: 280px; max-width: 480px;
      padding: var(--cmp-s3) var(--cmp-s2) var(--cmp-s3) var(--cmp-s4);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-left-width: 3px;
      border-radius: var(--cmp-r-md);
      box-shadow: var(--cmp-shadow-lg);
      font: var(--cmp-small);
      color: var(--cmp-text);
      /* Drops in from above, so it is noticed without the page moving. */
      animation: drop var(--cmp-normal) var(--cmp-ease);
    }
    @keyframes drop {
      from { opacity: 0; transform: translateY(-8px); }
      to { opacity: 1; transform: translateY(0); }
    }
    @media (prefers-reduced-motion: reduce) { .toast { animation: none; } }
    .text { flex: 1; min-width: 0; }
    .success { border-left-color: var(--statusSuccess); }
    .success cmp-icon { color: var(--statusSuccess); }
    .danger  { border-left-color: var(--statusDanger); }
    .danger cmp-icon  { color: var(--statusDanger); }
    .info    { border-left-color: var(--statusInfo); }
    .info cmp-icon    { color: var(--statusInfo); }
  `],
})
export class ToastHostComponent {
  readonly service = inject(ToastService);
  readonly toasts = this.service.toasts;

  iconFor(tone: string): string {
    return tone === 'success' ? 'check-circle-bold' : tone === 'danger' ? 'warning-bold' : 'bell';
  }
}
