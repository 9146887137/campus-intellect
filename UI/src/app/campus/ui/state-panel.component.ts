import { ChangeDetectionStrategy, Component, Input, output } from '@angular/core';
import { IconComponent } from './icon.component';
import { TranslatePipe } from '../core/i18n/translate.pipe';

/**
 * What a page shows when it has no rows to show.
 *
 * Three situations, one component, because they are easy to confuse and the
 * difference matters to whoever is looking:
 *
 *   loading - the answer is on its way
 *   empty   - the server answered, and there is genuinely nothing
 *   failed  - the server did not answer, so we do not know
 *
 * An interface that renders "No students found" when the request actually
 * failed teaches people to distrust it. Keeping the three apart, and offering
 * Retry only on the third, is the whole point.
 */
@Component({
  selector: 'cmp-state-panel',
  standalone: true,
  imports: [IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="panel" [class.failed]="mode === 'failed'">
      @switch (mode) {
        @case ('loading') {
          <div class="spinner" role="status" aria-live="polite">
            <span class="cmp-sr-only">{{ 'CI_STATE_LOADING' | t }}</span>
          </div>
          <p class="title">{{ title || ('CI_STATE_LOADING' | t) }}</p>
        }
        @case ('empty') {
          <span class="glyph"><cmp-icon name="folder-open" [size]="24" /></span>
          <p class="headline">{{ title || ('CI_STATE_EMPTY_TITLE' | t) }}</p>
          @if (message) { <p class="message">{{ message }}</p> }
        }
        @case ('failed') {
          <cmp-icon name="alert" [size]="28" />
          <p class="title">{{ title || ('CI_STATE_FAILED_TITLE' | t) }}</p>
          @if (message) { <p class="message">{{ message }}</p> }
          <button type="button" class="retry" (click)="retry.emit()">
            <cmp-icon name="refresh" [size]="15" /> {{ 'CI_STATE_RETRY' | t }}
          </button>
        }
      }
    </div>
  `,
  styles: [`
    .panel {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: var(--cmp-s2);
      /* Tall on purpose: a list that came back empty keeps the shape of the
         list it would have been, so the page does not jump as rows arrive. */
      min-height: 320px;
      padding: var(--cmp-s10) var(--cmp-s5);
      color: var(--cmp-text-muted);
      text-align: center;
    }
    /* The soft square the empty glyph sits in, as core draws it. */
    .glyph {
      display: inline-flex; align-items: center; justify-content: center;
      width: 52px; height: 52px;
      margin-bottom: var(--cmp-s2);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      color: var(--cmp-text-secondary);
    }
    .headline {
      margin: 0;
      font: 600 26px/34px var(--cmp-font);
      color: var(--cmp-text);
    }
    .panel.failed { color: var(--statusDanger); }
    .title { font: var(--cmp-body-strong); color: var(--cmp-text-secondary); }
    .panel.failed .title { color: var(--statusDanger); }
    .message { font: var(--cmp-small); color: var(--cmp-text-muted); max-width: 46ch; }
    .retry {
      display: inline-flex; align-items: center; gap: var(--cmp-s1);
      margin-top: var(--cmp-s2);
      padding: 6px var(--cmp-s3);
      font: var(--cmp-body-strong);
      color: var(--primaryColor500);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-md);
    }
    .retry:hover { background: var(--neutral50); }
    .spinner {
      width: 26px; height: 26px; border-radius: 50%;
      border: 2.5px solid var(--neutral200);
      border-top-color: var(--accentColor500);
      animation: spin .7s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }
    @media (prefers-reduced-motion: reduce) {
      .spinner { animation-duration: 2s; }
    }
  `],
})
export class StatePanelComponent {
  @Input({ required: true }) mode!: 'loading' | 'empty' | 'failed';
  @Input() title?: string;
  @Input() message?: string;

  /** Emitted by the Retry button, which only appears on a failure. */
  readonly retry = output<void>();
}
