import { ChangeDetectionStrategy, Component, Input, booleanAttribute, output } from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';
import { ModalComponent } from './modal.component';

/** How serious the thing being confirmed is. */
export type ConfirmTone = 'danger' | 'warning';

/**
 * The card that asks before something cannot be taken back.
 *
 * Built to the shape campus-core uses for its own confirmations - a thin grey
 * ring around a black glyph, the question in the middle, the two pill buttons
 * centred below - and placed in the middle of the window, so a person who has
 * met core's sign-out prompt recognises this one.
 *
 * The glyph is black, not red. Core's prompt does not colour its icon, and a
 * red one here would make a routine retirement look like a catastrophe; what
 * makes this careful is that it is asked at all.
 *
 * It asks; it does not act. The page owns the call and the busy state, because
 * the page is what knows whether the request succeeded.
 */
@Component({
  selector: 'cmp-confirm-dialog',
  standalone: true,
  imports: [ButtonComponent, IconComponent, ModalComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-modal centred hideHeader [title]="message" [closeLabel]="cancelLabel" (dismiss)="cancel.emit()">
      <div class="ask">
        <span class="badge">
          <cmp-icon [name]="tone === 'warning' ? 'warning-bold' : 'trash-bold'" [size]="26" />
        </span>

        <p class="message">{{ message }}</p>
        @if (detail) {
          <p class="detail">{{ detail }}</p>
        }

        <div class="actions">
          <cmp-button variant="secondary" [disabled]="busy" (click)="cancel.emit()">
            {{ cancelLabel }}
          </cmp-button>
          <cmp-button variant="primary" [busy]="busy" (click)="confirm.emit()">
            {{ confirmLabel }}
          </cmp-button>
        </div>
      </div>
    </cmp-modal>
  `,
  styles: [`
    .ask {
      display: flex;
      flex-direction: column;
      align-items: center;
      text-align: center;
      padding: var(--cmp-s6) var(--cmp-s4) var(--cmp-s2);
    }
    .badge {
      display: inline-flex; align-items: center; justify-content: center;
      width: 76px; height: 76px;
      margin-bottom: var(--cmp-s5);
      border-radius: 50%;
      border: 1px solid var(--cmp-border);
      background: var(--cmp-surface);
      color: var(--cmp-text);
    }
    .message {
      margin: 0;
      font: 400 17px/26px var(--cmp-font);
      color: var(--cmp-text);
    }
    .detail {
      margin: var(--cmp-s2) 0 0;
      font: var(--cmp-small);
      color: var(--cmp-text-secondary);
      max-width: 42ch;
    }
    /* Pills, as core's prompt uses, and wide enough to be hit without aiming. */
    .actions {
      display: flex; justify-content: center; gap: var(--cmp-s3);
      margin-top: var(--cmp-s6);
    }
    .actions cmp-button ::ng-deep .btn {
      border-radius: var(--cmp-r-full);
      min-width: 108px;
      height: 38px;
    }
  `],
})
export class ConfirmDialogComponent {

  /** The question, in one line. */
  @Input({ required: true }) message!: string;

  /** What happens if they go ahead. Optional, but usually worth saying. */
  @Input() detail = '';

  @Input({ required: true }) confirmLabel!: string;
  @Input({ required: true }) cancelLabel!: string;

  /** Which badge to show. */
  @Input() tone: ConfirmTone = 'danger';

  /** The request is out. */
  @Input({ transform: booleanAttribute }) busy = false;

  readonly confirm = output<void>();
  readonly cancel = output<void>();
}
