import { ChangeDetectionStrategy, Component, Input, OnInit, booleanAttribute, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonComponent } from './button.component';
import { DateFieldComponent } from './date-field.component';
import { IconComponent } from './icon.component';
import { ModalComponent } from './modal.component';
import { SelectFieldComponent, SelectOption } from './select-field.component';
import { TextFieldComponent } from './text-field.component';

/** What the dialog comes back with. */
export interface PersonStatusChange {
  status: string;
  /** The day it takes effect, where the dialog asked for one. */
  effectiveDate: string | null;
  /** Why, where the dialog asked for one. */
  reason: string | null;
}

/**
 * Taking somebody off the rolls, or putting them back.
 *
 * <p>One dialog for a student and for a member of staff, because it is one
 * act: what they become, from when, and why. Two near-identical dialogs drift
 * - one grows a reason field, the other does not - and then the two halves of
 * the product answer "why did this person leave?" differently.
 *
 * <p>What differs between them is which states are on offer and whether a
 * reason is kept, and both are inputs rather than copies of this file.
 *
 * <p>Built to the same shape as {@link ConfirmDialogComponent}: the ringed
 * glyph, the question in the middle, the two pill buttons centred below. This
 * asks for more than yes - a state, a date, a reason - but it is the same kind
 * of moment as retiring a department, and somebody who has met that card
 * should recognise this one rather than read it from scratch.
 */
@Component({
  selector: 'cmp-person-status-dialog',
  standalone: true,
  imports: [
    ButtonComponent, DateFieldComponent, IconComponent, ModalComponent, ReactiveFormsModule,
    SelectFieldComponent, TextFieldComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-modal centred hideHeader [title]="title" [closeLabel]="cancelLabel" (dismiss)="cancel.emit()">
      <div class="ask">
        <span class="badge">
          <cmp-icon [name]="destructive ? 'trash-bold' : 'arrow-counter-clockwise-bold'" [size]="26" />
        </span>

        <p class="message">{{ title }}</p>
        @if (subject) {
          <p class="subject">{{ subject }}</p>
        }
        @if (explain) {
          <p class="detail">{{ explain }}</p>
        }

        <form [formGroup]="form" novalidate class="fields">
          <cmp-select-field
            formControlName="status"
            controlId="person-status"
            [label]="statusLabel"
            [options]="statusOptions"
            required
          />

          @if (askForDate) {
            <cmp-date-field
              formControlName="effectiveDate"
              controlId="person-status-date"
              [label]="dateLabel"
              [note]="dateNote"
              required
            />
          }

          @if (askForReason) {
            <cmp-text-field
              formControlName="reason"
              controlId="person-status-reason"
              [label]="reasonLabel"
              [note]="reasonNote"
              [maxLength]="500"
              [required]="reasonRequired"
            />
          }
        </form>

        <div class="actions">
          <cmp-button variant="secondary" [disabled]="busy" (click)="cancel.emit()">
            {{ cancelLabel }}
          </cmp-button>
          <cmp-button
            variant="primary"
            [busy]="busy"
            [disabled]="form.invalid"
            (click)="submit()"
          >
            {{ confirmLabel }}
          </cmp-button>
        </div>
      </div>
    </cmp-modal>
  `,
  styles: [`
    /* The same card as a confirmation, because it is the same kind of
       moment - only this one needs three answers rather than one. */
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
    .message { margin: 0; font: 400 17px/26px var(--cmp-font); color: var(--cmp-text); }
    .subject { margin: var(--cmp-s1) 0 0; font: var(--cmp-body-strong); color: var(--cmp-text); }
    .detail {
      margin: var(--cmp-s2) 0 0;
      font: var(--cmp-small); color: var(--cmp-text-secondary);
      max-width: 42ch;
    }

    /* The fields read left-aligned even inside a centred card: a label
       centred over its own box is a label nobody can scan down. */
    .fields {
      width: 100%;
      margin-top: var(--cmp-s5);
      display: flex; flex-direction: column; gap: var(--cmp-s3);
      text-align: left;
    }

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
export class PersonStatusDialogComponent implements OnInit {

  @Input({ required: true }) title!: string;

  /** Who this is about, shown under the title. */
  @Input() subject = '';

  /** A sentence saying what the change does and does not do. */
  @Input() explain = '';

  @Input({ required: true }) statusOptions: SelectOption[] = [];
  @Input() statusLabel = 'Status';

  /** The state the dialog opens on. */
  @Input() initialStatus = '';

  @Input({ transform: booleanAttribute }) askForDate = false;
  @Input() dateLabel = 'Effective from';
  @Input() dateNote = '';

  @Input({ transform: booleanAttribute }) askForReason = false;
  @Input({ transform: booleanAttribute }) reasonRequired = false;
  @Input() reasonLabel = 'Reason';
  @Input() reasonNote = '';

  @Input() confirmLabel = 'Confirm';
  @Input() cancelLabel = 'Cancel';

  /** Red, for a change that takes somebody off the rolls. */
  @Input({ transform: booleanAttribute }) destructive = false;

  @Input({ transform: booleanAttribute }) busy = false;

  readonly confirm = output<PersonStatusChange>();
  readonly cancel = output<void>();

  private readonly builder = inject(FormBuilder);

  readonly form: FormGroup = this.builder.group({
    status: ['', [Validators.required]],
    effectiveDate: [new Date().toISOString().slice(0, 10)],
    reason: [''],
  });

  ngOnInit(): void {
    this.form.patchValue({
      status: this.initialStatus || this.statusOptions[0]?.value || '',
    });

    if (this.askForDate) {
      this.form.get('effectiveDate')?.addValidators(Validators.required);
    }
    if (this.askForReason && this.reasonRequired) {
      this.form.get('reason')?.addValidators(Validators.required);
    }
    this.form.updateValueAndValidity();
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    this.confirm.emit({
      status: value.status,
      effectiveDate: this.askForDate ? value.effectiveDate : null,
      reason: this.askForReason && value.reason?.trim() ? value.reason.trim() : null,
    });
  }
}
