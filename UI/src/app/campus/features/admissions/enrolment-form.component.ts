import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { EnrolmentRequest } from '../../core/models/campus.models';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * Turning an accepted offer into a student.
 *
 * <p>The last step of the process and the only one that creates a student
 * record, which is why the dialog says plainly what is about to exist. Before
 * this the person is an applicant; after it they are on the rolls, with a
 * code, a roll number and a place in a batch.
 *
 * <p>The roll number is left empty by default. The server allots the next one
 * in the batch, which is what keeps a class numbered in sequence rather than
 * in the order somebody typed.
 */
@Component({
  selector: 'cmp-enrolment-form',
  standalone: true,
  imports: [ReactiveFormsModule, SelectFieldComponent, TextFieldComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="fields">
      <p class="explain">{{ 'CI_ENROL_EXPLAIN' | t }}</p>

      <cmp-select-field
        formControlName="admissionType"
        controlId="enrol-admission-type"
        leadingIcon="student-bold"
        [label]="'CI_ENROL_ADMISSION_TYPE' | t"
        [options]="admissionTypeOptions()"
        required
      />

      <cmp-text-field
        formControlName="rollNumber"
        controlId="enrol-roll-number"
        leadingIcon="hash"
        [label]="'CI_ENROL_ROLL' | t"
        [hint]="'CI_ENROL_ROLL_HINT' | t"
        [maxLength]="40"
      />

      <div class="choices">
        <label>
          <input type="checkbox" formControlName="hosteller" />
          <span>{{ 'CI_ENROL_HOSTELLER' | t }}</span>
        </label>
        <label>
          <input type="checkbox" formControlName="usesTransport" />
          <span>{{ 'CI_ENROL_TRANSPORT' | t }}</span>
        </label>
      </div>
    </form>
  `,
  styles: [`
    :host { display: block; }
    .fields { display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .explain { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .choices { display: flex; flex-wrap: wrap; gap: var(--cmp-s4); }
    .choices label {
      display: flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-small); color: var(--cmp-text);
    }
  `],
})
export class EnrolmentFormComponent implements OnInit {

  readonly validityChange = output<boolean>();

  /** Field errors the server sent back, by field name. */
  @Input() fieldErrors: Record<string, string> = {};

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    admissionType: ['REGULAR'],
    rollNumber: [''],
    hosteller: [false],
    usesTransport: [false],
  });

  ngOnInit(): void {
    this.validityChange.emit(true);
  }

  toRequest(): EnrolmentRequest {
    const value = this.form.getRawValue();
    return {
      admissionType: value.admissionType,
      hosteller: value.hosteller === true,
      usesTransport: value.usesTransport === true,
      /* Empty means "allot the next one", which is the usual case. */
      rollNumber: (value.rollNumber ?? '').trim() === '' ? null : value.rollNumber.trim(),
    };
  }

  admissionTypeOptions(): SelectOption[] {
    return ['REGULAR', 'LATERAL_ENTRY', 'TRANSFER', 'MANAGEMENT', 'NRI'].map((type) => ({
      value: type,
      label: this.translations.translate(`CI_ADMISSION_TYPE_${type}`),
    }));
  }
}
