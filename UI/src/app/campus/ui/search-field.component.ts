import { ChangeDetectionStrategy, Component, Input, output } from '@angular/core';
import { IconComponent } from './icon.component';

/**
 * The search box above a list.
 *
 * Typing does not fire a request per keystroke: the term is emitted on a short
 * debounce, and immediately on Enter for anyone who would rather not wait.
 */
@Component({
  selector: 'cmp-search-field',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <label class="field">
      <cmp-icon name="search" [size]="16" />
      <input
        type="search"
        [attr.placeholder]="placeholder"
        [attr.aria-label]="placeholder"
        [value]="value"
        (input)="onInput($event)"
        (keydown.enter)="flush()"
      />
    </label>
  `,
  styles: [`
    .field {
      display: inline-flex;
      align-items: center;
      gap: var(--cmp-s2);
      height: 32px;
      padding: 0 var(--cmp-s3);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-sm);
      color: var(--cmp-text-muted);
      min-width: 240px;
    }
    .field:focus-within {
      border-color: var(--accentColor500);
      box-shadow: var(--cmp-focus-ring);
    }
    input {
      border: 0; outline: none; background: transparent;
      font: var(--cmp-small); color: var(--cmp-text); width: 100%;
    }
    input::placeholder { color: var(--cmp-text-muted); }
    /* The browser's own clear button is a different shape on every platform. */
    input::-webkit-search-cancel-button { appearance: none; }
  `],
})
export class SearchFieldComponent {
  @Input() placeholder = 'Search';
  @Input() value = '';

  /** How long to wait after the last keystroke, in milliseconds. */
  @Input() debounceMs = 300;

  /** The term to search for. */
  readonly search = output<string>();

  private pending = '';
  private timer: ReturnType<typeof setTimeout> | null = null;

  onInput(event: Event): void {
    this.pending = (event.target as HTMLInputElement).value;
    if (this.timer) {
      clearTimeout(this.timer);
    }
    this.timer = setTimeout(() => this.flush(), this.debounceMs);
  }

  /** Emits the current term now, cancelling any pending debounce. */
  flush(): void {
    if (this.timer) {
      clearTimeout(this.timer);
      this.timer = null;
    }
    this.search.emit(this.pending.trim());
  }
}
