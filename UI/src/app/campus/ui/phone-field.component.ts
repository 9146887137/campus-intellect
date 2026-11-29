import { ChangeDetectionStrategy, ChangeDetectorRef, Component, Input, inject, booleanAttribute, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { FormFieldComponent } from './form-field.component';
import { IconComponent } from './icon.component';

/** A dialling code the form offers. */
export interface CountryCode {
  /** The code as it is dialled and stored, with its plus. */
  code: string;
  /** What to show beside it. */
  label: string;
}

/**
 * A phone number: a dialling code beside the digits.
 *
 * One control rather than two fields, because the value stored is one string
 * in international form - which is what the API accepts and what the database
 * checks. Splitting the two in the interface and joining them here is the only
 * way to let somebody type a local number without having to remember the plus.
 *
 * The codes are a short list, not the world's: a form that offers two hundred
 * countries to an institute that teaches in one is a scroll, not a service.
 * Pass your own where that is wrong.
 */
@Component({
  selector: 'cmp-phone-field',
  standalone: true,
  imports: [FormFieldComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => PhoneFieldComponent),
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
      [maxLength]="maxDigits"
      [length]="digits.length"
    >
      <div class="box" [class.invalid]="!!error" [class.disabled]="disabled">
        <select
          class="code"
          [attr.aria-label]="codeLabel"
          [disabled]="disabled"
          (change)="onCodeChange($event)"
        >
          @for (country of countries; track country.code) {
            <option [value]="country.code" [selected]="country.code === dialCode">{{ country.label }}</option>
          }
        </select>
        <cmp-icon class="caret" name="chevron-down" [size]="14" />

        <span class="divider" aria-hidden="true"></span>

        <input
          [id]="controlId"
          type="tel"
          inputmode="numeric"
          [value]="digits"
          [disabled]="disabled"
          [attr.placeholder]="placeholder || null"
          [attr.maxlength]="maxDigits"
          [attr.aria-invalid]="error ? 'true' : null"
          (input)="onDigitsChange($event)"
          (blur)="onBlur()"
        />
      </div>
    </cmp-form-field>
  `,
  styles: [`
    :host { display: block; }
    .box {
      display: flex;
      align-items: center;
      height: 36px;
      padding: 0 var(--cmp-s3) 0 var(--cmp-s2);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-md);
    }
    .box:focus-within { border-color: var(--primaryColor500); box-shadow: var(--cmp-focus-ring); }
    .box.invalid { border-color: var(--statusDanger); }
    .box.disabled { background: var(--cmp-surface-sunken); }

    .code {
      appearance: none;
      border: 0;
      outline: none;
      background: transparent;
      font: var(--cmp-body);
      color: var(--cmp-text);
      padding: 0 var(--cmp-s1) 0 var(--cmp-s2);
      max-width: 92px;
    }
    .caret { color: var(--cmp-text-secondary); flex: none; pointer-events: none; }
    /* Separates the code from the number, so the two read as one value in two
       parts rather than as two controls crammed together. */
    .divider { width: 1px; height: 20px; background: var(--cmp-border); margin: 0 var(--cmp-s3); flex: none; }

    input {
      flex: 1; min-width: 0;
      border: 0; outline: none; background: transparent;
      font: var(--cmp-small); color: var(--cmp-text);
    }
    input::placeholder { color: var(--cmp-text-muted); }
  `],
})
export class PhoneFieldComponent implements ControlValueAccessor {

  @Input({ required: true }) label!: string;
  @Input({ required: true }) controlId!: string;

  @Input() placeholder = '';
  @Input() hint = '';
  @Input() error = '';
  @Input() note = '';
  @Input({ transform: booleanAttribute }) required = false;

  /** What the code selector is called aloud. */
  @Input() codeLabel = 'Country code';

  /** How many digits the number itself may have. */
  @Input() maxDigits = 14;

  /** The codes on offer. */
  @Input() countries: CountryCode[] = [
    { code: '+91', label: '🇮🇳 +91' },
    { code: '+1', label: '🇺🇸 +1' },
    { code: '+44', label: '🇬🇧 +44' },
    { code: '+61', label: '🇦🇺 +61' },
    { code: '+971', label: '🇦🇪 +971' },
  ];

  dialCode = '+91';
  digits = '';
  disabled = false;

  private onChangeFn: (value: string | null) => void = () => undefined;
  private onTouchedFn: () => void = () => undefined;

  /**
   * Splits a stored number back into its two parts.
   *
   * Matched against the codes on offer, longest first, so +91 is not read as
   * +9 when both are listed.
   */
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
    const text = value === null || value === undefined ? '' : String(value);
    if (!text.startsWith('+')) {
      this.digits = text.replace(/\D/g, '');
      this.changes.markForCheck();
      return;
    }

    const match = [...this.countries]
      .sort((left, right) => right.code.length - left.code.length)
      .find((country) => text.startsWith(country.code));

    this.dialCode = match ? match.code : this.dialCode;
    this.digits = match ? text.slice(match.code.length) : text.replace(/\D/g, '');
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

  onCodeChange(event: Event): void {
    this.dialCode = (event.target as HTMLSelectElement).value;
    this.emit();
  }

  /** Digits only: a number with brackets and dashes in it fails at the database. */
  onDigitsChange(event: Event): void {
    this.digits = (event.target as HTMLInputElement).value.replace(/\D/g, '');
    this.emit();
  }

  onBlur(): void {
    this.onTouchedFn();
  }

  /** Null while there are no digits, so an untouched field is "not given". */
  private emit(): void {
    this.onChangeFn(this.digits === '' ? null : this.dialCode + this.digits);
  }
}
