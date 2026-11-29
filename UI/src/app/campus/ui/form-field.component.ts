import { ChangeDetectionStrategy, Component, Input, booleanAttribute } from '@angular/core';
import { IconComponent } from './icon.component';

/**
 * The frame around one control: its label, what it is for, and what is wrong with it.
 *
 * Apart from the controls themselves so a text box, a dropdown, a date and
 * anything added later line up and announce themselves the same way. The
 * control is projected, and its id is passed in, so `for` and
 * `aria-describedby` point at the real element.
 *
 * Three things sit on the label line, each earning its place: the required
 * marker, an optional note explaining a field whose name is not enough, and -
 * at the far end - a character count, which belongs beside the label rather
 * than under the box where it would fight with the error.
 */
@Component({
  selector: 'cmp-form-field',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="field" [class.invalid]="!!error">
      @if (label) {
        <div class="top">
          <label [attr.for]="controlId">
            {{ label }}
            @if (required) {
              <span class="req" aria-hidden="true">*</span>
            }
          </label>

          @if (note) {
            <span class="note" [attr.title]="note" [attr.aria-label]="note">
              <cmp-icon name="info" [size]="13" />
            </span>
          }

          <span class="action"><ng-content select="[field-action]" /></span>
        </div>
      }

      <ng-content />

      <div class="under">
        @if (error) {
          <p class="error" [id]="controlId + '-error'" role="alert">{{ error }}</p>
        } @else if (hint) {
          <p class="hint" [id]="controlId + '-hint'">{{ hint }}</p>
        }

        @if (maxLength > 0) {
          <span class="counter" [class.full]="length >= maxLength">{{ length }} / {{ maxLength }}</span>
        }
      </div>
    </div>
  `,
  styles: [`
    :host { display: block; }
    /* Spacing is set per part rather than as one gap: the label belongs to the
       box below it, and the message belongs tight under the box, not floating
       halfway between this field and the next. */
    .field { display: flex; flex-direction: column; }
    .top { display: flex; align-items: center; gap: var(--cmp-s1); margin-bottom: 4px; }
    label {
      font: var(--cmp-small);
      font-weight: 500;
      color: var(--cmp-text);
    }
    .req { color: var(--statusDanger); margin-left: 2px; }
    .note { display: inline-flex; color: var(--cmp-text-muted); cursor: help; }
    /* Whatever a field offers for itself - generate, look up, clear - sits at
       the end of its own label line, where it cannot be mistaken for an
       action on the form as a whole. */
    /* Empty when the field offers nothing, and an empty inline-flex takes no
       room - so there is nothing to hide. */
    .action { margin-left: auto; display: inline-flex; }
    .action:not(:empty) + .counter { margin-left: var(--cmp-s3); }
    /* Under the box, with the message on the left and the count on the right -
       they are both about what was typed, and neither crowds the label. */
    .under {
      display: flex; align-items: baseline; gap: var(--cmp-s3);
      margin-top: 3px;
      /* Reserved whether or not there is a message, so a field does not jump
         when one appears - but only just, because this line repeats on every
         field and a few pixels each is a screenful over a long form. */
      min-height: 13px;
    }
    .counter { margin-left: auto; font: var(--cmp-caption); color: var(--cmp-text-muted); font-variant-numeric: tabular-nums; }
    .counter.full { color: var(--statusWarning); }
    .hint { margin: 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .error { margin: 0; font: var(--cmp-caption); color: var(--statusDanger); }
    .under:empty { display: none; }
  `],
})
export class FormFieldComponent {

  /** The caption above the control. Empty for a control that needs none. */
  @Input() label = '';

  /** The id of the projected control, so the label and messages point at it. */
  @Input({ required: true }) controlId!: string;

  @Input({ transform: booleanAttribute }) required = false;

  /** Shown under the control until there is an error to show instead. */
  @Input() hint = '';

  /** The message for this field. Empty when the field is fine. */
  @Input() error = '';

  /** A sentence behind an info icon, for a field whose label cannot say enough. */
  @Input() note = '';

  /** The cap, when the field has one. Zero hides the counter. */
  @Input() maxLength = 0;

  /** How much has been typed, for the counter. */
  @Input() length = 0;
}
