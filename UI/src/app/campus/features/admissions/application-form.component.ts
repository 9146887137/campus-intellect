import {
  ChangeDetectionStrategy, Component, Input, OnInit, booleanAttribute, inject, output,
} from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  AdmissionApplication, AdmissionApplicationRequest, AdmissionCycle, Program,
} from '../../core/models/campus.models';
import { DateFieldComponent } from '../../ui/date-field.component';
import { FormSectionComponent } from '../../ui/form-section.component';
import { PhoneFieldComponent } from '../../ui/phone-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * Taking an application, and correcting one.
 *
 * <p>Only the intake and a first name are required, because that is what a
 * walk-in enquiry actually arrives with: a name at a desk and nothing else.
 * The server makes the rest required at submission, which is the point the
 * institution is committing to consider the person.
 *
 * <p>The Aadhaar is write-only. What comes back is its last four digits, so
 * an edit that left the box empty is an edit that did not touch the number -
 * never one that wipes it.
 */
@Component({
  selector: 'cmp-application-form',
  standalone: true,
  imports: [
    DateFieldComponent, FormSectionComponent, PhoneFieldComponent, ReactiveFormsModule,
    SelectFieldComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="blocks">
      <cmp-form-section
        icon="user-list-bold"
        [title]="'CI_APPLICATION_SECTION_WHO' | t"
        [subtitle]="'CI_APPLICATION_SECTION_WHO_SUB' | t"
      >
        <div class="grid">
          <cmp-text-field
            class="span6"
            formControlName="applicantFirstName"
            controlId="application-first-name"
            leadingIcon="user-bold"
            dense
            [label]="'CI_APPLICATION_FIRST_NAME' | t"
            [error]="errorFor('applicantFirstName')"
            [maxLength]="80"
            required
          />
          <cmp-text-field
            class="span6"
            formControlName="applicantLastName"
            controlId="application-last-name"
            leadingIcon="user-bold"
            dense
            [label]="'CI_APPLICATION_LAST_NAME' | t"
            [error]="errorFor('applicantLastName')"
            [maxLength]="80"
          />
          <cmp-text-field
            class="span6"
            formControlName="applicantEmail"
            controlId="application-email"
            type="email"
            leadingIcon="envelope"
            dense
            [label]="'CI_APPLICATION_EMAIL' | t"
            [error]="errorFor('applicantEmail')"
            [maxLength]="120"
          />
          <cmp-phone-field
            class="span6"
            formControlName="applicantPhone"
            controlId="application-phone"
            [label]="'CI_APPLICATION_PHONE' | t"
            [error]="errorFor('applicantPhone')"
          />
          <cmp-date-field
            class="span4"
            formControlName="applicantDateOfBirth"
            controlId="application-dob"
            [label]="'CI_APPLICATION_DOB' | t"
            [error]="errorFor('applicantDateOfBirth')"
            [max]="today"
          />
          <cmp-select-field
            class="span4"
            formControlName="applicantGender"
            controlId="application-gender"
            dense
            [label]="'CI_APPLICATION_GENDER' | t"
            [options]="genderOptions()"
            [placeholder]="'CI_APPLICATION_GENDER_PLACEHOLDER' | t"
          />
          <cmp-select-field
            class="span4"
            formControlName="source"
            controlId="application-source"
            dense
            [label]="'CI_APPLICATION_SOURCE' | t"
            [options]="sourceOptions()"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="graduation-cap-bold"
        [title]="'CI_APPLICATION_SECTION_WHAT' | t"
        [subtitle]="'CI_APPLICATION_SECTION_WHAT_SUB' | t"
      >
        <div class="grid">
          <cmp-select-field
            class="span6"
            formControlName="cyclePublicId"
            controlId="application-cycle"
            dense
            [label]="'CI_APPLICATION_CYCLE' | t"
            [options]="cycleOptions()"
            [error]="errorFor('cyclePublicId')"
            [placeholder]="'CI_APPLICATION_CYCLE_PLACEHOLDER' | t"
            required
          />
          <cmp-select-field
            class="span6"
            formControlName="programPublicId"
            controlId="application-program"
            dense
            [label]="'CI_APPLICATION_PROGRAMME' | t"
            [options]="programOptions()"
            [placeholder]="'CI_APPLICATION_PROGRAMME_PLACEHOLDER' | t"
            [hint]="'CI_APPLICATION_PROGRAMME_HINT' | t"
          />
          <cmp-text-field
            class="span6"
            formControlName="appliedQuota"
            controlId="application-quota"
            leadingIcon="users-bold"
            dense
            [label]="'CI_APPLICATION_QUOTA' | t"
            [maxLength]="40"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="identification-badge-bold"
        tone="neutral"
        [expanded]="readOnly"
        [title]="'CI_APPLICATION_SECTION_IDENTITY' | t"
        [subtitle]="identityNote()"
      >
        <div class="grid">
          <cmp-text-field
            class="span6"
            formControlName="applicantAadhaar"
            controlId="application-aadhaar"
            leadingIcon="identification-badge-bold"
            dense
            [label]="'CI_APPLICATION_AADHAAR' | t"
            [error]="errorFor('applicantAadhaar')"
            [hint]="aadhaarHint()"
            [maxLength]="12"
          />
          <cmp-text-field
            class="span6"
            formControlName="applicantPan"
            controlId="application-pan"
            leadingIcon="identification-badge-bold"
            dense
            [label]="'CI_APPLICATION_PAN' | t"
            [error]="errorFor('applicantPan')"
            [maxLength]="10"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="exam-bold"
        tone="neutral"
        [expanded]="readOnly"
        [title]="'CI_APPLICATION_SECTION_ENTRANCE' | t"
        [subtitle]="'CI_APPLICATION_SECTION_ENTRANCE_SUB' | t"
      >
        <div class="grid">
          <cmp-text-field
            class="span6"
            formControlName="entranceExamName"
            controlId="application-exam"
            leadingIcon="exam-bold"
            dense
            [label]="'CI_APPLICATION_EXAM' | t"
            [maxLength]="80"
          />
          <cmp-text-field
            class="span6"
            formControlName="entranceRollNo"
            controlId="application-exam-roll"
            leadingIcon="hash"
            dense
            [label]="'CI_APPLICATION_EXAM_ROLL' | t"
            [maxLength]="40"
          />
          <cmp-text-field
            class="span3"
            formControlName="entranceScore"
            controlId="application-exam-score"
            type="number"
            leadingIcon="chart-bar-bold"
            dense
            [label]="'CI_APPLICATION_EXAM_SCORE' | t"
            [error]="errorFor('entranceScore')"
            [min]="0"
          />
          <cmp-text-field
            class="span3"
            formControlName="entranceRank"
            controlId="application-exam-rank"
            type="number"
            leadingIcon="chart-line-bold"
            dense
            [label]="'CI_APPLICATION_EXAM_RANK' | t"
            [error]="errorFor('entranceRank')"
            [min]="1"
          />
        </div>
      </cmp-form-section>
    </form>
  `,
  styles: [`
    :host { display: block; }
    .blocks { display: flex; flex-direction: column; gap: var(--cmp-s4); }
    .grid {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      column-gap: var(--cmp-s4);
      row-gap: var(--cmp-s3);
      align-items: start;
    }
    .span3 { grid-column: span 3; }
    .span4 { grid-column: span 4; }
    .span6 { grid-column: span 6; }
    @media (max-width: 720px) { .grid > * { grid-column: 1 / -1; } }
  `],
})
export class ApplicationFormComponent implements OnInit {

  /** The application being corrected, or null while one is being taken. */
  @Input() application: AdmissionApplication | null = null;

  /** The intakes that can be applied to. */
  @Input() cycles: AdmissionCycle[] = [];

  /** The programmes this institution runs. */
  @Input() programs: Program[] = [];

  /** The intake to start on, where the list is filtered to one. */
  @Input() cyclePublicId = '';

  /** Field errors the server sent back, by field name. */
  @Input() fieldErrors: Record<string, string> = {};

  /**
   * Shown rather than edited.
   *
   * <p>The same form, disabled: somebody reviewing an application is looking
   * at the thing the applicant filled in, and a reviewer who then edits it
   * should be looking at the boxes they will type into, in the places they
   * will type. A second read-only layout would drift from this one.
   */
  @Input({ transform: booleanAttribute }) readOnly = false;

  /** Emitted whenever the form becomes valid or invalid. */
  readonly validityChange = output<boolean>();

  readonly today = new Date().toISOString().slice(0, 10);

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    cyclePublicId: ['', [Validators.required]],
    programPublicId: [''],
    applicantFirstName: ['', [Validators.required, Validators.maxLength(80)]],
    applicantLastName: ['', [Validators.maxLength(80)]],
    applicantEmail: ['', [Validators.email, Validators.maxLength(120)]],
    applicantPhone: [''],
    applicantDateOfBirth: [''],
    applicantGender: [''],
    applicantAadhaar: ['', [Validators.pattern(/^$|^[0-9]{12}$/)]],
    applicantPan: ['', [Validators.pattern(/^$|^[A-Za-z]{5}[0-9]{4}[A-Za-z]$/)]],
    source: ['WALK_IN'],
    entranceExamName: ['', [Validators.maxLength(80)]],
    entranceRollNo: ['', [Validators.maxLength(40)]],
    entranceScore: [null as number | null, [Validators.min(0)]],
    entranceRank: [null as number | null, [Validators.min(1)]],
    appliedQuota: ['', [Validators.maxLength(40)]],
  });

  ngOnInit(): void {
    const application = this.application;
    if (application !== null) {
      this.form.patchValue({
        cyclePublicId: application.cyclePublicId ?? '',
        programPublicId: application.programPublicId ?? '',
        applicantFirstName: application.applicantFirstName ?? '',
        applicantLastName: application.applicantLastName ?? '',
        applicantEmail: application.applicantEmail ?? '',
        applicantPhone: application.applicantPhone ?? '',
        applicantDateOfBirth: application.applicantDateOfBirth ?? '',
        applicantGender: application.applicantGender ?? '',
        applicantPan: application.applicantPan ?? '',
        source: application.source ?? 'WALK_IN',
        entranceExamName: application.entranceExamName ?? '',
        entranceRollNo: application.entranceRollNo ?? '',
        entranceScore: application.entranceScore,
        entranceRank: application.entranceRank,
        appliedQuota: application.appliedQuota ?? '',
      });
    } else if (this.cyclePublicId !== '') {
      this.form.patchValue({ cyclePublicId: this.cyclePublicId });
    }

    if (this.readOnly) {
      this.form.disable({ emitEvent: false });
    }

    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.form.valid));
  }

  /** What the API is sent. */
  toRequest(): AdmissionApplicationRequest {
    const value = this.form.getRawValue();
    return {
      cyclePublicId: value.cyclePublicId,
      programPublicId: this.textOrNull(value.programPublicId),
      applicantFirstName: (value.applicantFirstName ?? '').trim(),
      applicantLastName: this.textOrNull(value.applicantLastName),
      applicantEmail: this.textOrNull(value.applicantEmail),
      applicantPhone: this.textOrNull(value.applicantPhone),
      applicantDateOfBirth: this.textOrNull(value.applicantDateOfBirth),
      applicantGender: this.textOrNull(value.applicantGender),
      /* Left empty on an edit, the number already on file stands. The server
         never sends it back, so an empty box is "unchanged", not "delete". */
      applicantAadhaar: this.textOrNull(value.applicantAadhaar),
      applicantPan: this.textOrNull(value.applicantPan)?.toUpperCase() ?? null,
      source: this.textOrNull(value.source) as AdmissionApplicationRequest['source'],
      entranceExamName: this.textOrNull(value.entranceExamName),
      entranceRollNo: this.textOrNull(value.entranceRollNo),
      entranceScore: this.numberOrNull(value.entranceScore),
      entranceRank: this.numberOrNull(value.entranceRank),
      appliedQuota: this.textOrNull(value.appliedQuota),
    };
  }

  markTouched(): void {
    this.form.markAllAsTouched();
  }

  // ---- Words --------------------------------------------------------------

  cycleOptions(): SelectOption[] {
    return this.cycles.map((cycle) => ({
      value: cycle.publicId,
      label: `${cycle.name} (${cycle.code})`,
    }));
  }

  programOptions(): SelectOption[] {
    return this.programs.map((program) => ({
      value: program.publicId,
      label: program.departmentName ? `${program.name} · ${program.departmentName}` : program.name,
    }));
  }

  genderOptions(): SelectOption[] {
    return ['MALE', 'FEMALE', 'OTHER'].map((gender) => ({
      value: gender,
      label: this.translations.translate(`CI_GENDER_${gender}`),
    }));
  }

  sourceOptions(): SelectOption[] {
    return ['WALK_IN', 'ONLINE', 'AGENT', 'REFERRAL', 'CAMPAIGN'].map((source) => ({
      value: source,
      label: this.translations.translate(`CI_APPLICATION_SOURCE_${source}`),
    }));
  }

  /** What the identity block says about itself. */
  identityNote(): string {
    return this.translations.translate('CI_APPLICATION_SECTION_IDENTITY_SUB');
  }

  /** On an edit, what is already on file - which is four digits of it. */
  aadhaarHint(): string {
    const lastFour = this.application?.applicantAadhaarLastFour;
    if (!lastFour) {
      return '';
    }
    return `${this.translations.translate('CI_APPLICATION_AADHAAR_ON_FILE')} •••• •••• ${lastFour}`;
  }

  errorFor(name: string): string {
    if (this.fieldErrors[name]) {
      return this.fieldErrors[name];
    }

    const control = this.form.get(name);
    if (control === null || control.valid || !(control.touched || control.dirty)) {
      return '';
    }
    if (control.hasError('required')) {
      return this.translations.translate('CI_FORM_REQUIRED');
    }
    if (control.hasError('maxlength')) {
      return this.translations.translate('CI_FORM_TOO_LONG');
    }
    if (control.hasError('email')) {
      return this.translations.translate('CI_FORM_INVALID_EMAIL');
    }
    if (control.hasError('pattern')) {
      return this.translations.translate(name === 'applicantAadhaar'
        ? 'CI_STUDENT_FORM_AADHAAR_INVALID' : 'CI_STUDENT_FORM_PAN_INVALID');
    }
    if (control.hasError('min') || control.hasError('max')) {
      return this.translations.translate('CI_FORM_OUT_OF_RANGE');
    }
    return this.translations.translate('CI_FORM_INVALID');
  }

  private textOrNull(value: unknown): string | null {
    const text = typeof value === 'string' ? value.trim() : '';
    return text === '' ? null : text;
  }

  private numberOrNull(value: unknown): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
