import { ChangeDetectionStrategy, Component, Input, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { SelectOption } from './select-field.component';

/**
 * A choice between two or three options, all of them visible.
 *
 * For a question where seeing the alternatives is part of answering it -
 * which access level, which kind of entry. A dropdown hides them behind a
 * click and makes a two-way choice feel like a list of twenty.
 *
 * Above three or four options this is the wrong control; use a dropdown.
 */
@Component({
  selector: 'cmp-segmented',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => SegmentedComponent),
    multi: true,
  }],
  template: `
    <div class="segmented" role="radiogroup" [attr.aria-label]="label">
      @for (option of options; track option.value) {
        <button
          type="button"
          role="radio"
          [attr.aria-checked]="option.value === value"
          [class.selected]="option.value === value"
          [disabled]="disabled"
          (click)="choose(option.value)"
        >
          {{ option.label }}
        </button>
      }
    </div>
  `,
  styles: [`
    :host { display: inline-block; }
    .segmented {
      display: inline-flex;
      padding: 3px;
      gap: 2px;
      background: var(--cmp-surface-sunken);
      border-radius: var(--cmp-r-md);
    }
    button {
      padding: 5px var(--cmp-s4);
      border: 0;
      border-radius: var(--cmp-r-sm);
      background: transparent;
      font: var(--cmp-small);
      color: var(--cmp-text-secondary);
      cursor: pointer;
      white-space: nowrap;
    }
    button:hover:not(:disabled):not(.selected) { color: var(--cmp-text); }
    button:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); }
    button:disabled { opacity: .55; cursor: not-allowed; }
    /* The selected one is lifted out of the track, as core draws it. */
    .selected {
      background: var(--primaryColor500);
      color: var(--cmp-text-inverse);
      font-weight: 500;
    }
  `],
})
export class SegmentedComponent implements ControlValueAccessor {

  /** The options, left to right. */
  @Input({ required: true }) options: SelectOption[] = [];

  /** What the group is called aloud. */
  @Input() label = '';

  value = '';
  disabled = false;

  private onChangeFn: (value: string) => void = () => undefined;
  private onTouchedFn: () => void = () => undefined;

  writeValue(value: unknown): void {
    this.value = value === null || value === undefined ? '' : String(value);
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onChangeFn = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouchedFn = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled = isDisabled;
  }

  choose(value: string): void {
    if (this.disabled) {
      return;
    }
    this.value = value;
    this.onChangeFn(value);
    this.onTouchedFn();
  }
}
