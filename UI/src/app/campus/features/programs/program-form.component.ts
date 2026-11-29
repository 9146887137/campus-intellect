import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  AcademicPattern, Program, ProgramLevel, ProgramRequest, ProgramStatus,
} from '../../core/models/campus.models';
import { FormSectionComponent } from '../../ui/form-section.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * The create and edit form for a programme.
 *
 * "Programme" is the general word, and the form is written so it reads
 * correctly whichever kind of institution is using it: the level says what it
 * is - a class, a diploma, a degree, a certificate - and the pattern says how
 * its year is divided. A school fills in the same two fields as a university
 * and gets a class out of it.
 *
 * The terms in a year are left blank by default and worked out from the
 * pattern by the server. Asking an institution for both invites them to
 * disagree with each other.
 */
@Component({
  selector: 'cmp-program-form',
  standalone: true,
  imports: [
    FormSectionComponent, ReactiveFormsModule, SelectFieldComponent, TextFieldComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate>
      <cmp-form-section
        icon="graduation-cap-bold"
        [title]="'CI_PROGRAM_SECTION_BASIC' | t"
        [subtitle]="'CI_PROGRAM_SECTION_BASIC_SUB' | t"
        [remaining]="remainingIn(['departmentPublicId', 'name', 'code', 'level'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-select-field
            formControlName="departmentPublicId"
            controlId="program-department"
            leadingIcon="buildings-bold"
            [label]="'CI_PROGRAM_FORM_DEPARTMENT' | t"
            [options]="departmentOptions"
            [placeholder]="'CI_PROGRAM_FORM_DEPARTMENT_PLACEHOLDER' | t"
            [note]="'CI_PROGRAM_FORM_DEPARTMENT_NOTE' | t"
            [error]="errorFor('departmentPublicId')"
            required
          />

          <cmp-text-field
            formControlName="name"
            controlId="program-name"
            leadingIcon="graduation-cap-bold"
            [label]="'CI_PROGRAM_FORM_NAME' | t"
            [placeholder]="'CI_PROGRAM_FORM_NAME_PLACEHOLDER' | t"
            [error]="errorFor('name')"
            [maxLength]="200"
            required
          />

          <cmp-text-field
            formControlName="code"
            controlId="program-code"
            autocomplete="off"
            leadingIcon="hash"
            [label]="'CI_PROGRAM_FORM_CODE' | t"
            [placeholder]="'CI_PROGRAM_FORM_CODE_PLACEHOLDER' | t"
            [note]="'CI_PROGRAM_FORM_CODE_NOTE' | t"
            [error]="errorFor('code')"
            [maxLength]="20"
            required
          />

          <cmp-select-field
            formControlName="level"
            controlId="program-level"
            [label]="'CI_PROGRAM_FORM_LEVEL' | t"
            [options]="levelOptions()"
            [note]="'CI_PROGRAM_FORM_LEVEL_NOTE' | t"
            [error]="errorFor('level')"
            required
          />

          <cmp-select-field
            formControlName="status"
            controlId="program-status"
            [label]="'CI_PROGRAM_FORM_STATUS' | t"
            [options]="statusOptions()"
            [error]="errorFor('status')"
            required
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="calendar"
        tone="neutral"
        [title]="'CI_PROGRAM_SECTION_SHAPE' | t"
        [subtitle]="'CI_PROGRAM_SECTION_SHAPE_SUB' | t"
        [remaining]="remainingIn(['durationYears'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-select-field
            formControlName="academicPattern"
            controlId="program-pattern"
            [label]="'CI_PROGRAM_FORM_PATTERN' | t"
            [options]="patternOptions()"
            [note]="'CI_PROGRAM_FORM_PATTERN_NOTE' | t"
            [error]="errorFor('academicPattern')"
            required
          />

          <cmp-text-field
            formControlName="durationYears"
            controlId="program-duration"
            type="number"
            [label]="'CI_PROGRAM_FORM_DURATION' | t"
            [placeholder]="'CI_PROGRAM_FORM_DURATION_PLACEHOLDER' | t"
            [note]="'CI_PROGRAM_FORM_DURATION_NOTE' | t"
            [error]="errorFor('durationYears')"
            required
          />

          <cmp-text-field
            formControlName="termsPerYear"
            controlId="program-terms"
            type="number"
            [label]="'CI_PROGRAM_FORM_TERMS' | t"
            [note]="'CI_PROGRAM_FORM_TERMS_NOTE' | t"
            [error]="errorFor('termsPerYear')"
          />

          <cmp-text-field
            formControlName="intakeCapacity"
            controlId="program-intake"
            type="number"
            [label]="'CI_PROGRAM_FORM_INTAKE' | t"
            [note]="'CI_PROGRAM_FORM_INTAKE_NOTE' | t"
            [error]="errorFor('intakeCapacity')"
          />

          <cmp-text-field
            formControlName="totalCredits"
            controlId="program-credits"
            type="number"
            [label]="'CI_PROGRAM_FORM_CREDITS' | t"
            [note]="'CI_PROGRAM_FORM_CREDITS_NOTE' | t"
            [error]="errorFor('totalCredits')"
          />
        </div>
      </cmp-form-section>
    </form>
  `,
  styles: [`
    :host { display: block; }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
      gap: var(--cmp-s4);
    }
  `],
})
export class ProgramFormComponent implements OnInit {

  /** The programme being edited, or null when one is being opened. */
  @Input() program: Program | null = null;

  /** The departments this institute has, for the one field that is a choice. */
  @Input() departmentOptions: SelectOption[] = [];

  /** Field errors the server returned, keyed by field name. */
  @Input() set serverErrors(errors: Record<string, string>) {
    this.fieldErrors = errors ?? {};
  }

  /** Emitted whenever the form becomes valid or invalid, for the dialog's save button. */
  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  private fieldErrors: Record<string, string> = {};

  readonly form: FormGroup = this.builder.group({
    departmentPublicId: ['', [Validators.required]],
    name: ['', [Validators.required, Validators.maxLength(200)]],
    code: ['', [Validators.required, Validators.maxLength(20)]],
    level: ['UNDERGRADUATE' as ProgramLevel, [Validators.required]],
    status: ['ACTIVE' as ProgramStatus, [Validators.required]],
    academicPattern: ['SEMESTER' as AcademicPattern, [Validators.required]],
    durationYears: [null as number | null, [Validators.required, Validators.min(0.1)]],
    termsPerYear: [null as number | null, [Validators.min(1), Validators.max(6)]],
    intakeCapacity: [null as number | null, [Validators.min(0)]],
    totalCredits: [null as number | null, [Validators.min(0)]],
  });

  ngOnInit(): void {
    if (this.program) {
      this.form.patchValue({
        departmentPublicId: this.program.departmentPublicId ?? '',
        name: this.program.name,
        code: this.program.code,
        level: this.program.level,
        status: this.program.status,
        academicPattern: this.program.academicPattern,
        durationYears: this.program.durationYears,
        termsPerYear: this.program.termsPerYear,
        intakeCapacity: this.program.intakeCapacity,
        totalCredits: this.program.totalCredits,
      });
    }

    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.form.valid));
  }

  /** What the API is sent. Blank optional numbers go as null, not as zero. */
  toRequest(): ProgramRequest {
    const value = this.form.getRawValue();

    return {
      departmentPublicId: value.departmentPublicId,
      code: (value.code ?? '').trim(),
      name: (value.name ?? '').trim(),
      level: value.level,
      academicPattern: value.academicPattern,
      durationYears: Number(value.durationYears),
      termsPerYear: this.numberOrNull(value.termsPerYear),
      intakeCapacity: this.numberOrNull(value.intakeCapacity),
      totalCredits: this.numberOrNull(value.totalCredits),
      status: value.status,
    };
  }

  private numberOrNull(value: unknown): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
  }

  /**
   * The kinds of programme an institution can open.
   *
   * <p>All of them, whatever kind of institution this is: a group with a
   * school and a college under it runs both from one product, and hiding the
   * levels of the other would make that impossible.
   */
  levelOptions(): SelectOption[] {
    return [
      'PRIMARY', 'SECONDARY', 'HIGHER_SECONDARY', 'DIPLOMA',
      'UNDERGRADUATE', 'POSTGRADUATE', 'DOCTORATE', 'CERTIFICATE',
    ].map((level) => ({
      value: level,
      label: this.translations.translate(`CI_PROGRAM_LEVEL_${level}`),
    }));
  }

  patternOptions(): SelectOption[] {
    return ['ANNUAL', 'SEMESTER', 'TRIMESTER'].map((pattern) => ({
      value: pattern,
      label: this.translations.translate(`CI_PROGRAM_PATTERN_${pattern}`),
    }));
  }

  statusOptions(): SelectOption[] {
    return ['ACTIVE', 'INACTIVE', 'PHASING_OUT'].map((status) => ({
      value: status,
      label: this.translations.translate(`CI_PROGRAM_STATUS_${status}`),
    }));
  }

  /** How many required fields in a section are still empty, for its header. */
  remainingIn(names: string[]): number {
    return names.filter((name) => {
      const control = this.form.get(name);
      return control !== null && control.invalid;
    }).length;
  }

  /** The server's message for a field where there is one, else the form's own. */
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
    if (control.hasError('min') || control.hasError('max')) {
      return this.translations.translate('CI_FORM_OUT_OF_RANGE');
    }
    return this.translations.translate('CI_FORM_INVALID');
  }
}
