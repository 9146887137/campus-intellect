import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  Input,
  booleanAttribute,
  inject,
  forwardRef,
  output,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { FormFieldComponent } from './form-field.component';
import { IconComponent } from './icon.component';

/** One choice in a dropdown. The label is already translated by the caller. */
export interface SelectOption {
  value: string;
  label: string;
}

/**
 * A dropdown, on the same frame as the text controls.
 *
 * A native select rather than a custom popup: it is reachable from the
 * keyboard, it does the right thing on a phone, and it never ends up scrolled
 * out of a dialog. The browser's own arrow is hidden and ours drawn in its
 * place, so the control matches the rest of the form on every platform.
 */
@Component({
  selector: 'cmp-select-field',
  standalone: true,
  imports: [FormFieldComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => SelectFieldComponent),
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
      <div class="box" [class.invalid]="!!error" [class.disabled]="disabled" [class.dense]="dense">
        @if (leadingIcon) {
          <cmp-icon class="leading" [name]="leadingIcon" [size]="16" />
        }

        <select
          [id]="controlId"
          [disabled]="disabled"
          [attr.aria-invalid]="error ? 'true' : null"
          [attr.aria-describedby]="error ? controlId + '-error' : (hint ? controlId + '-hint' : null)"
          (change)="onChangeEvent($event)"
          (blur)="onBlur()"
        >
          @if (placeholder) {
            <option value="" [selected]="value === ''">{{ placeholder }}</option>
          }
          @for (option of options; track option.value) {
            <option [value]="option.value" [selected]="option.value === value">{{ option.label }}</option>
          }
        </select>

        <cmp-icon class="caret" name="chevron-down" [size]="16" />
      </div>
    </cmp-form-field>
  `,
  styles: [`
    :host { display: block; }
    .box {
      position: relative;
      display: flex;
      align-items: center;
      gap: var(--cmp-s2);
      padding: 0 var(--cmp-s3);
      height: 36px;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-md);
    }
    .box.dense { height: 32px; padding: 0 var(--cmp-s2); }
    .box:focus-within { border-color: var(--primaryColor500); box-shadow: var(--cmp-focus-ring); }
    .box.invalid { border-color: var(--statusDanger); }
    .box.disabled { background: var(--cmp-surface-sunken); }
    .leading { color: var(--cmp-text-muted); flex: none; }
    .caret { color: var(--cmp-text-secondary); flex: none; pointer-events: none; }

    select {
      flex: 1;
      min-width: 0;
      border: 0;
      outline: none;
      background: transparent;
      font: var(--cmp-body);
      color: var(--cmp-text);
      /* The platform arrow is hidden so ours can sit where every other
         control's does; the select still opens the platform's own list. */
      appearance: none;
      padding: 0;
    }
    select:disabled { color: var(--cmp-text-muted); }
  `],
})
export class SelectFieldComponent implements ControlValueAccessor {

  @Input({ required: true }) label!: string;
  @Input({ required: true }) controlId!: string;
  @Input({ required: true }) options: SelectOption[] = [];

  /** The empty first choice. Omit it to require one of the options. */
  @Input() placeholder = '';
  @Input() hint = '';
  @Input() error = '';
  @Input() note = '';
  @Input() leadingIcon = '';
  @Input({ transform: booleanAttribute }) required = false;

  /** A tighter field, to match a dense text field beside it. */
  @Input({ transform: booleanAttribute }) dense = false;

  /**
   * The chosen value, for a dropdown used outside a form.
   *
   * A list filter is not part of a form and has no FormControl, so it listens
   * to this instead of going through the value accessor.
   */
  readonly selectionChange = output<string>();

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
    this.value = value === null || value === undefined ? '' : String(value);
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

  onChangeEvent(event: Event): void {
    this.value = (event.target as HTMLSelectElement).value;
    this.onChangeFn(this.value === '' ? null : this.value);
    this.selectionChange.emit(this.value);
  }

  onBlur(): void {
    this.onTouchedFn();
  }
}
