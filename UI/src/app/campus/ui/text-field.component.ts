import { ChangeDetectionStrategy, ChangeDetectorRef, Component, Input, inject, booleanAttribute, forwardRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { FormFieldComponent } from './form-field.component';
import { IconComponent } from './icon.component';

/** Which keyboard and which validation the browser should apply. */
export type TextFieldType = 'text' | 'email' | 'tel' | 'number' | 'url';

/**
 * A single-line or multi-line text control.
 *
 * Works with reactive forms through ControlValueAccessor, so a page describes
 * its form once as a FormGroup rather than wiring value and touched state by
 * hand on every input.
 *
 * `rows` decides the element: zero gives an input, more gives a textarea. One
 * component rather than two, because label, note, counter, error, focus ring
 * and disabled behave identically either way.
 *
 * A leading icon is optional and worth using where it says something the
 * label does not repeat - an envelope on an email, a hash on a code.
 */
@Component({
  selector: 'cmp-text-field',
  standalone: true,
  imports: [FormFieldComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => TextFieldComponent),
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
      [maxLength]="dense ? 0 : maxLength"
      [length]="value.length"
    >
      <!-- A real element carrying the attribute the frame selects on. Angular
           matches projection against elements, not against an ng-content, so
           re-projecting through one lands in the default slot and the action
           ends up above the box instead of beside its label. -->
      <span field-action><ng-content select="[field-action]" /></span>

      <div
        class="box"
        [class.invalid]="!!error"
        [class.disabled]="disabled"
        [class.multiline]="rows > 0"
        [class.dense]="dense"
      >
        @if (leadingIcon && rows === 0) {
          <cmp-icon class="leading" [name]="leadingIcon" [size]="16" />
        }

        @if (rows > 0) {
          <textarea
            [id]="controlId"
            [rows]="rows"
            [value]="value"
            [disabled]="disabled"
            [attr.placeholder]="placeholder || null"
            [attr.maxlength]="maxLength || null"
            [attr.aria-invalid]="error ? 'true' : null"
            [attr.aria-describedby]="describedBy"
            (input)="onInput($event)"
            (blur)="onBlur()"
          ></textarea>
        } @else {
          <input
            [id]="controlId"
            [type]="type"
            [value]="value"
            [disabled]="disabled"
            [attr.placeholder]="placeholder || null"
            [attr.maxlength]="maxLength || null"
            [attr.min]="min"
            [attr.max]="max"
            [attr.inputmode]="type === 'number' ? 'numeric' : null"
            [attr.autocomplete]="autocomplete || null"
            [attr.aria-invalid]="error ? 'true' : null"
            [attr.aria-describedby]="describedBy"
            (input)="onInput($event)"
            (blur)="onBlur()"
          />
        }
      </div>
    </cmp-form-field>
  `,
  styles: [`
    :host { display: block; }
    /* The box is the control; the input inside it is bare. That way an icon, a
       prefix or a button can sit in the same frame without a nested border. */
    .box {
      display: flex;
      align-items: center;
      gap: var(--cmp-s2);
      padding: 0 var(--cmp-s3);
      height: 36px;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-md);
      transition: border-color var(--cmp-fast) var(--cmp-ease), box-shadow var(--cmp-fast) var(--cmp-ease);
    }
    .box.multiline { height: auto; padding: var(--cmp-s2) var(--cmp-s3); align-items: flex-start; }
    /* A shorter box for a form with a lot of fields, where the standard
       height turns twenty of them into a page of scrolling. */
    .box.dense { height: 32px; padding: 0 var(--cmp-s2); }
    .box:focus-within { border-color: var(--primaryColor500); box-shadow: var(--cmp-focus-ring); }
    .box.invalid { border-color: var(--statusDanger); }
    .box.disabled { background: var(--cmp-surface-sunken); }
    .leading { color: var(--cmp-text-muted); flex: none; }

    input, textarea {
      flex: 1;
      min-width: 0;
      border: 0;
      outline: none;
      background: transparent;
      font: var(--cmp-small);
      color: var(--cmp-text);
      padding: 0;
    }
    textarea { resize: vertical; min-height: 48px; line-height: 1.45; }
    input::placeholder, textarea::placeholder { color: var(--cmp-text-muted); }
    input:disabled, textarea:disabled { color: var(--cmp-text-muted); }
  `],
})
export class TextFieldComponent implements ControlValueAccessor {

  @Input({ required: true }) label!: string;
  @Input({ required: true }) controlId!: string;

  @Input() type: TextFieldType = 'text';
  @Input() placeholder = '';
  @Input() hint = '';
  @Input() error = '';
  @Input() note = '';
  @Input() autocomplete = '';
  @Input() leadingIcon = '';
  @Input({ transform: booleanAttribute }) required = false;

  /**
   * A tighter field, for a form with many of them.
   *
   * <p>Shorter box, and no character counter: the cap still applies, but a
   * running count under every one of twenty fields is a line of noise per
   * field and a screenful over the form.
   */
  @Input({ transform: booleanAttribute }) dense = false;

  /** Zero for a single-line input; the number of rows for a textarea. */
  @Input() rows = 0;

  @Input() maxLength = 0;
  @Input() min?: number;
  @Input() max?: number;

  value = '';
  disabled = false;

  private onChangeFn: (value: string | number | null) => void = () => undefined;
  private onTouchedFn: () => void = () => undefined;

  /** The messages this control is described by, or null when it has none. */
  get describedBy(): string | null {
    if (this.error) {
      return `${this.controlId}-error`;
    }
    return this.hint ? `${this.controlId}-hint` : null;
  }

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

  registerOnChange(fn: (value: string | number | null) => void): void {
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
    this.value = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
    this.onChangeFn(this.toModelValue());
  }

  onBlur(): void {
    this.onTouchedFn();
  }

  /**
   * The value as the form should hold it.
   *
   * A number field gives the form a number, so a validator can compare it and
   * the request does not send "2019" where the API expects 2019. An empty box
   * is null rather than an empty string: the API treats the two differently.
   */
  private toModelValue(): string | number | null {
    if (this.value === '') {
      return null;
    }
    if (this.type !== 'number') {
      return this.value;
    }
    const parsed = Number(this.value);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
