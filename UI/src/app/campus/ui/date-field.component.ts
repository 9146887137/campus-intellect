import { ChangeDetectionStrategy, ChangeDetectorRef, Component, Input, inject, booleanAttribute, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { FormFieldComponent } from './form-field.component';
import { IconComponent } from './icon.component';

/**
 * A date, on the same frame as the other controls.
 *
 * The browser's own date input, with its picker hidden behind our calendar
 * icon. A hand-built calendar would have to re-learn keyboard entry, locales
 * and screen readers, and would still be worse on a phone.
 *
 * The value is an ISO date - what the API takes and what the input already
 * speaks - so nothing has to be parsed or formatted in between.
 */
@Component({
  selector: 'cmp-date-field',
  standalone: true,
  imports: [FormFieldComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => DateFieldComponent),
    multi: true,
  }],
  template: `
    <cmp-form-field
      [label]="label"
      [controlId]="controlId"
      [required]="required"
      [hint]="hint"
      [error]="error"
      [note]="note"
    >
      <div class="box" [class.invalid]="!!error" [class.disabled]="disabled">
        <input
          [id]="controlId"
          type="date"
          [value]="value"
          [disabled]="disabled"
          [attr.min]="min || null"
          [attr.max]="max || null"
          [attr.aria-invalid]="error ? 'true' : null"
          (input)="onInput($event)"
          (blur)="onBlur()"
        />
        <cmp-icon class="calendar" name="calendar" [size]="16" />
      </div>
    </cmp-form-field>
  `,
  styles: [`
    :host { display: block; }
    .box {
      display: flex; align-items: center; gap: var(--cmp-s2);
      height: 36px;
      padding: 0 var(--cmp-s3);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-md);
    }
    .box:focus-within { border-color: var(--primaryColor500); box-shadow: var(--cmp-focus-ring); }
    .box.invalid { border-color: var(--statusDanger); }
    .box.disabled { background: var(--cmp-surface-sunken); }

    input {
      flex: 1; min-width: 0;
      border: 0; outline: none; background: transparent;
      font: var(--cmp-small); color: var(--cmp-text);
    }
    input:disabled { color: var(--cmp-text-muted); }
    /* The platform's own icon is hidden and ours drawn instead, but the picker
       it opens is kept - clicking our icon opens it, because the native one is
       still there underneath, just invisible. */
    input::-webkit-calendar-picker-indicator {
      position: absolute;
      right: var(--cmp-s3);
      width: 18px; height: 18px;
      opacity: 0;
      cursor: pointer;
    }
    .calendar { color: var(--cmp-text-secondary); flex: none; pointer-events: none; }
  `],
})
export class DateFieldComponent implements ControlValueAccessor {

  @Input({ required: true }) label!: string;
  @Input({ required: true }) controlId!: string;

  @Input() hint = '';
  @Input() error = '';
  @Input() note = '';
  @Input({ transform: booleanAttribute }) required = false;

  /** Earliest and latest dates the picker allows, as ISO dates. */
  @Input() min = '';
  @Input() max = '';

  value = '';
  disabled = false;

  private onChangeFn: (value: string | null) => void = () => undefined;
  private onTouchedFn: () => void = () => undefined;

  /**
   * Redraws after a write that did not come from the control itself.
   *
   * This component is OnPush, so a value set from the form - patched in by a
   * page, filled from a suggestion, reset - changes the field without Angular
   * having any reason to look at it again. Without this the box keeps showing
   * what was there before, which looks exactly like a save that did nothing.
   */
  private readonly changes = inject(ChangeDetectorRef);

  writeValue(value: unknown): void {
    this.value = value === null || value === undefined ? '' : String(value).slice(0, 10);
    this.changes.markForCheck();
  }

  registerOnChange(fn: (value: string | null) => void): void {
    this.onChangeFn = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouchedFn = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled = isDisabled;
    this.changes.markForCheck();
  }

  onInput(event: Event): void {
    this.value = (event.target as HTMLInputElement).value;
    this.onChangeFn(this.value === '' ? null : this.value);
  }

  onBlur(): void {
    this.onTouchedFn();
  }
}
