import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Batch, Department, Program, Student, StudentRequest } from '../../core/models/campus.models';
import { DateFieldComponent } from '../../ui/date-field.component';
import { FormSectionComponent } from '../../ui/form-section.component';
import { PhoneFieldComponent } from '../../ui/phone-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * The form for a student the institution already has.
 *
 * <p>A new intake comes through admissions; this is the administrator's path
 * for the students who were already studying when the product was adopted,
 * and for transfers in.
 *
 * <p>Three questions in order, and the order matters: who they are, what they
 * are studying, and how they came in. The middle one narrows as it goes -
 * department, then its programmes, then that programme's batches - because
 * offering every batch in the institution and refusing the wrong one on save
 * teaches administrators to guess.
 *
 * <p>The identity numbers carry the warning they deserve. They are what stops
 * one person becoming two records, the server refuses a number another
 * student already holds, and the note under them says so.
 */
@Component({
  selector: 'cmp-student-form',
  standalone: true,
  imports: [
    DateFieldComponent, FormSectionComponent, PhoneFieldComponent, ReactiveFormsModule,
    SelectFieldComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate>
      <cmp-form-section
        icon="student-bold"
        [title]="'CI_STUDENT_SECTION_PERSON' | t"
        [subtitle]="'CI_STUDENT_SECTION_PERSON_SUB' | t"
        [remaining]="remainingIn(['firstName'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="firstName"
            controlId="student-first-name"
            [label]="'CI_STUDENT_FORM_FIRST_NAME' | t"
            [error]="errorFor('firstName')"
            [maxLength]="80"
            required
          />
          <cmp-text-field
            formControlName="lastName"
            controlId="student-last-name"
            [label]="'CI_STUDENT_FORM_LAST_NAME' | t"
            [error]="errorFor('lastName')"
            [maxLength]="80"
          />
          <cmp-date-field
            formControlName="dateOfBirth"
            controlId="student-dob"
            [label]="'CI_STUDENT_FORM_DOB' | t"
            [error]="errorFor('dateOfBirth')"
            [max]="today"
          />
          <cmp-select-field
            formControlName="gender"
            controlId="student-gender"
            [label]="'CI_STUDENT_FORM_GENDER' | t"
            [options]="genderOptions()"
            [placeholder]="'CI_STUDENT_FORM_GENDER_PLACEHOLDER' | t"
            [error]="errorFor('gender')"
          />
        </div>
      </cmp-form-section>

      <!--
        Closed to begin with. The two blocks above it are what a clerk must
        fill in; these two are what they often have and sometimes do not, and
        a form that opens four screens long reads as four screens of work.
      -->
      <cmp-form-section
        icon="identification-badge-bold"
        tone="neutral"
        [expanded]="false"
        [title]="'CI_STUDENT_SECTION_IDENTITY' | t"
        [subtitle]="'CI_STUDENT_SECTION_IDENTITY_SUB' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="aadhaarNumber"
            controlId="student-aadhaar"
            autocomplete="off"
            [label]="'CI_STUDENT_FORM_AADHAAR' | t"
            [placeholder]="'CI_STUDENT_FORM_AADHAAR_PLACEHOLDER' | t"
            [note]="'CI_STUDENT_FORM_AADHAAR_NOTE' | t"
            [error]="errorFor('aadhaarNumber')"
            [maxLength]="14"
          />
          <cmp-text-field
            formControlName="panNumber"
            controlId="student-pan"
            autocomplete="off"
            [label]="'CI_STUDENT_FORM_PAN' | t"
            [placeholder]="'CI_STUDENT_FORM_PAN_PLACEHOLDER' | t"
            [note]="'CI_STUDENT_FORM_PAN_NOTE' | t"
            [error]="errorFor('panNumber')"
            [maxLength]="10"
          />
          <cmp-text-field
            formControlName="personalEmail"
            controlId="student-email"
            type="email"
            leadingIcon="envelope"
            [label]="'CI_STUDENT_FORM_EMAIL' | t"
            [error]="errorFor('personalEmail')"
            [maxLength]="255"
          />
          <cmp-phone-field
            formControlName="personalPhone"
            controlId="student-phone"
            [label]="'CI_STUDENT_FORM_PHONE' | t"
            [error]="errorFor('personalPhone')"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="graduation-cap-bold"
        [title]="'CI_STUDENT_SECTION_STUDY' | t"
        [subtitle]="'CI_STUDENT_SECTION_STUDY_SUB' | t"
        [remaining]="remainingIn(['programPublicId', 'batchPublicId', 'currentYearOfStudy'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-select-field
            formControlName="departmentPublicId"
            controlId="student-department"
            leadingIcon="buildings-bold"
            [label]="'CI_STUDENT_FORM_DEPARTMENT' | t"
            [options]="departmentOptions"
            [placeholder]="'CI_STUDENT_FORM_DEPARTMENT_PLACEHOLDER' | t"
            [note]="'CI_STUDENT_FORM_DEPARTMENT_NOTE' | t"
          />

          <cmp-select-field
            formControlName="programPublicId"
            controlId="student-program"
            leadingIcon="graduation-cap-bold"
            [label]="'CI_STUDENT_FORM_PROGRAMME' | t"
            [options]="programOptions()"
            [placeholder]="programPlaceholder()"
            [error]="errorFor('programPublicId')"
            required
          />

          <cmp-select-field
            formControlName="batchPublicId"
            controlId="student-batch"
            leadingIcon="users-bold"
            [label]="'CI_STUDENT_FORM_BATCH' | t"
            [options]="batchOptions()"
            [placeholder]="batchPlaceholder()"
            [note]="'CI_STUDENT_FORM_BATCH_NOTE' | t"
            [error]="errorFor('batchPublicId')"
            required
          />

          <cmp-text-field
            formControlName="currentYearOfStudy"
            controlId="student-year"
            type="number"
            [label]="'CI_STUDENT_FORM_YEAR' | t"
            [note]="'CI_STUDENT_FORM_YEAR_NOTE' | t"
            [error]="errorFor('currentYearOfStudy')"
            required
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="note-bold"
        tone="neutral"
        [expanded]="false"
        [title]="'CI_STUDENT_SECTION_ADMISSION' | t"
        [subtitle]="codeNote()"
        [remaining]="remainingIn(['admissionDate'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="registrationNumber"
            controlId="student-registration"
            autocomplete="off"
            leadingIcon="hash"
            [label]="'CI_STUDENT_FORM_REGISTRATION' | t"
            [note]="'CI_STUDENT_FORM_REGISTRATION_NOTE' | t"
            [error]="errorFor('registrationNumber')"
            [maxLength]="40"
          />

          <cmp-text-field
            formControlName="rollNumber"
            controlId="student-roll"
            autocomplete="off"
            [label]="'CI_STUDENT_FORM_ROLL' | t"
            [note]="'CI_STUDENT_FORM_ROLL_NOTE' | t"
            [error]="errorFor('rollNumber')"
            [maxLength]="30"
          />

          <cmp-date-field
            formControlName="admissionDate"
            controlId="student-admitted"
            [label]="'CI_STUDENT_FORM_ADMITTED' | t"
            [note]="'CI_STUDENT_FORM_ADMITTED_NOTE' | t"
            [error]="errorFor('admissionDate')"
            [max]="today"
            required
          />

          <cmp-select-field
            formControlName="admissionType"
            controlId="student-admission-type"
            [label]="'CI_STUDENT_FORM_ADMISSION_TYPE' | t"
            [options]="admissionTypeOptions()"
            [error]="errorFor('admissionType')"
          />

          <cmp-select-field
            formControlName="status"
            controlId="student-status"
            [label]="'CI_STUDENT_FORM_STATUS' | t"
            [options]="statusOptions()"
            [note]="'CI_STUDENT_FORM_STATUS_NOTE' | t"
            [error]="errorFor('status')"
          />
        </div>
      </cmp-form-section>
    </form>
  `,
  styles: [`
    :host { display: block; }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: var(--cmp-s4);
    }
  `],
})
export class StudentFormComponent implements OnInit {

  /** The student being edited, or null when one is being entered. */
  @Input() student: Student | null = null;

  /** The departments, which narrow the programmes. */
  @Input() departmentOptions: SelectOption[] = [];

  /** Every active programme, narrowed here by the chosen department. */
  @Input() programs: Program[] = [];

  /** The batches of the chosen programme, fetched by the page as it changes. */
  @Input() batches: Batch[] = [];

  /**
   * The code this student will be given, from the server.
   *
   * <p>Filled in rather than left blank, so an administrator sees what the
   * record will be called instead of wondering. Still editable: an
   * institution migrating from another system may bring its own.
   */
  @Input() set suggestedCode(code: string) {
    if (code && !this.student && !this.form.get('studentCode')?.value) {
      this.form.patchValue({ studentCode: code });
    }
  }

  /** Field errors the server returned, keyed by field name. */
  @Input() set serverErrors(errors: Record<string, string>) {
    this.fieldErrors = errors ?? {};
  }

  /** Emitted when the chosen programme changes, so the page can fetch its batches. */
  readonly programChange = output<string>();

  /** Emitted whenever the form becomes valid or invalid. */
  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  private fieldErrors: Record<string, string> = {};

  readonly today = new Date().toISOString().slice(0, 10);

  readonly form: FormGroup = this.builder.group({
    firstName: ['', [Validators.required, Validators.maxLength(80)]],
    lastName: ['', [Validators.maxLength(80)]],
    dateOfBirth: [null as string | null],
    gender: [''],

    aadhaarNumber: ['', [Validators.pattern(/^$|^[0-9]{12}$/)]],
    panNumber: ['', [Validators.pattern(/^$|^[A-Za-z]{5}[0-9]{4}[A-Za-z]$/)]],
    personalEmail: ['', [Validators.email]],
    personalPhone: [''],

    departmentPublicId: [''],
    programPublicId: ['', [Validators.required]],
    batchPublicId: ['', [Validators.required]],
    currentYearOfStudy: [1, [Validators.required, Validators.min(1), Validators.max(10)]],

    registrationNumber: [''],
    studentCode: [''],
    rollNumber: [''],
    admissionDate: [this.today, [Validators.required]],
    admissionType: ['REGULAR'],
    status: ['ACTIVE'],
  });

  ngOnInit(): void {
    if (this.student) {
      this.form.patchValue({
        programPublicId: this.student.programPublicId ?? '',
        batchPublicId: this.student.batchPublicId ?? '',
        currentYearOfStudy: this.student.currentYearOfStudy ?? 1,
        registrationNumber: this.student.registrationNumber ?? '',
        studentCode: this.student.studentCode,
        rollNumber: this.student.rollNumber ?? '',
        admissionDate: this.student.admissionDate ?? this.today,
        admissionType: this.student.admissionType ?? 'REGULAR',
        status: this.student.status,
        personalEmail: this.student.personalEmail ?? '',
        personalPhone: this.student.personalPhone ?? '',
        panNumber: this.student.panNumber ?? '',
        firstName: (this.student.fullName ?? '').split(' ')[0] ?? '',
        lastName: (this.student.fullName ?? '').split(' ').slice(1).join(' '),
      });

      /* The code is theirs once it has been allotted: changing it would leave
         every document already printed with it pointing at nobody. */
      this.form.get('studentCode')?.disable();
    }

    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.form.valid));

    /* Choosing a department narrows the programmes; choosing a programme
       sends for its batches. Each clears what it invalidates, so a batch from
       the programme before cannot be left selected. */
    this.form.get('departmentPublicId')?.valueChanges.subscribe(() => {
      this.form.patchValue({ programPublicId: '', batchPublicId: '' }, { emitEvent: false });
    });

    this.form.get('programPublicId')?.valueChanges.subscribe((programPublicId: string) => {
      this.form.patchValue({ batchPublicId: '' }, { emitEvent: false });
      if (programPublicId) {
        this.programChange.emit(programPublicId);
      }
    });
  }

  /**
   * What the new record will be called, said in the section's subtitle.
   *
   * <p>The code is allotted rather than typed - it is this product's own
   * identifier and an institution has no opinion about it - so the form
   * tells the reader what it will be instead of offering a box for it.
   */
  codeNote(): string {
    const allotted = this.form.get('studentCode')?.value;
    if (!allotted) {
      return this.translations.translate('CI_STUDENT_SECTION_ADMISSION_SUB');
    }
    return `${this.translations.translate('CI_STUDENT_FORM_CODE')}: ${allotted}`;
  }

  /** What the API is sent. Blank optional fields go as null rather than as "". */
  toRequest(): StudentRequest {
    const value = this.form.getRawValue();

    return {
      firstName: (value.firstName ?? '').trim(),
      lastName: this.textOrNull(value.lastName),
      dateOfBirth: value.dateOfBirth || null,
      gender: this.textOrNull(value.gender),
      aadhaarNumber: this.textOrNull(value.aadhaarNumber),
      panNumber: this.textOrNull(value.panNumber),
      personalEmail: this.textOrNull(value.personalEmail),
      personalPhone: this.textOrNull(value.personalPhone),
      programPublicId: value.programPublicId,
      batchPublicId: value.batchPublicId,
      currentYearOfStudy: Number(value.currentYearOfStudy),
      studentCode: this.textOrNull(value.studentCode),
      registrationNumber: this.textOrNull(value.registrationNumber),
      rollNumber: this.textOrNull(value.rollNumber),
      admissionDate: value.admissionDate,
      admissionType: value.admissionType || 'REGULAR',
      status: value.status || 'ACTIVE',
    };
  }

  private textOrNull(value: unknown): string | null {
    const text = typeof value === 'string' ? value.trim() : '';
    return text === '' ? null : text;
  }

  // ---- The narrowing choices ---------------------------------------------

  /** The programmes of the chosen department, or all of them while none is chosen. */
  programOptions(): SelectOption[] {
    const department = this.form.get('departmentPublicId')?.value;

    return this.programs
      .filter((program) => !department || program.departmentPublicId === department)
      .map((program) => ({ value: program.publicId, label: program.name }));
  }

  programPlaceholder(): string {
    return this.translations.translate(this.programOptions().length === 0
      ? 'CI_STUDENT_FORM_PROGRAMME_NONE' : 'CI_STUDENT_FORM_PROGRAMME_PLACEHOLDER');
  }

  /** The batches of the chosen programme, with how many places are left. */
  batchOptions(): SelectOption[] {
    return this.batches.map((batch) => ({
      value: batch.publicId,
      label: `${batch.name} · ${batch.placesLeft} ${this.translations.translate('CI_BATCHES_PLACES_LEFT')}`,
    }));
  }

  batchPlaceholder(): string {
    if (!this.form.get('programPublicId')?.value) {
      return this.translations.translate('CI_STUDENT_FORM_BATCH_PICK_PROGRAMME');
    }
    return this.translations.translate(this.batches.length === 0
      ? 'CI_STUDENT_FORM_BATCH_NONE' : 'CI_STUDENT_FORM_BATCH_PLACEHOLDER');
  }

  genderOptions(): SelectOption[] {
    return ['MALE', 'FEMALE', 'OTHER'].map((gender) => ({
      value: gender,
      label: this.translations.translate(`CI_GENDER_${gender}`),
    }));
  }

  admissionTypeOptions(): SelectOption[] {
    return ['REGULAR', 'LATERAL_ENTRY', 'TRANSFER', 'MANAGEMENT', 'NRI'].map((type) => ({
      value: type,
      label: this.translations.translate(`CI_ADMISSION_TYPE_${type}`),
    }));
  }

  statusOptions(): SelectOption[] {
    return ['ACTIVE', 'PROVISIONAL', 'ON_HOLD'].map((status) => ({
      value: status,
      label: this.translations.translate(`CI_STUDENT_STATUS_${status}`),
    }));
  }

  // ---- Words --------------------------------------------------------------

  remainingIn(names: string[]): number {
    return names.filter((name) => {
      const control = this.form.get(name);
      return control !== null && control.invalid;
    }).length;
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
      return this.translations.translate(name === 'aadhaarNumber'
        ? 'CI_STUDENT_FORM_AADHAAR_INVALID' : 'CI_STUDENT_FORM_PAN_INVALID');
    }
    if (control.hasError('min') || control.hasError('max')) {
      return this.translations.translate('CI_FORM_OUT_OF_RANGE');
    }
    return this.translations.translate('CI_FORM_INVALID');
  }
}
