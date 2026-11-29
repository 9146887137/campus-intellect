import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  AddressRequest,
  Department,
  QualificationRequest,
  Staff,
  StaffRequest,
} from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { DateFieldComponent } from '../../ui/date-field.component';
import { FormSectionComponent } from '../../ui/form-section.component';
import { IconComponent } from '../../ui/icon.component';
import { PhoneFieldComponent } from '../../ui/phone-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * The appointment form: one person and one post, filled in together.
 *
 * Three blocks in the order an administrator thinks in - who the person is,
 * what they have been appointed to, and what they bring - rather than one run
 * of boxes. A form read as three short questions is filled in faster than the
 * same fields in a column.
 *
 * The person's block writes to campus-core and the rest to campus-management,
 * but that is the server's business: asking somebody to create a user in one
 * screen and an appointment in another would be asking them to do the
 * integration by hand.
 *
 * Validation happens twice, deliberately. The rules here mirror the API's so
 * an obvious mistake is caught without a round trip, and the API's answer is
 * still shown per field when it rejects something this form could not know
 * about - a code somebody else holds, a department that was retired.
 */
@Component({
  selector: 'cmp-staff-form',
  standalone: true,
  imports: [
    ButtonComponent, DateFieldComponent, FormSectionComponent, IconComponent, PhoneFieldComponent,
    ReactiveFormsModule, SelectFieldComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate>
      <cmp-form-section
        icon="user-bold"
        [title]="'CI_STAFF_SECTION_PERSON' | t"
        [subtitle]="'CI_STAFF_SECTION_PERSON_SUB' | t"
        [remaining]="remainingIn(['firstName', 'lastName'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="firstName"
            controlId="staff-first-name"
            leadingIcon="user-bold"
            [label]="'CI_STAFF_FORM_FIRST_NAME' | t"
            [placeholder]="'CI_STAFF_FORM_FIRST_NAME_PLACEHOLDER' | t"
            [error]="errorFor('firstName')"
            [maxLength]="100"
            required
          />

          <cmp-text-field
            formControlName="middleName"
            controlId="staff-middle-name"
            [label]="'CI_STAFF_FORM_MIDDLE_NAME' | t"
            [error]="errorFor('middleName')"
            [maxLength]="100"
          />

          <cmp-text-field
            formControlName="lastName"
            controlId="staff-last-name"
            [label]="'CI_STAFF_FORM_LAST_NAME' | t"
            [placeholder]="'CI_STAFF_FORM_LAST_NAME_PLACEHOLDER' | t"
            [error]="errorFor('lastName')"
            [maxLength]="100"
            required
          />

          <cmp-date-field
            formControlName="dateOfBirth"
            controlId="staff-dob"
            [label]="'CI_STAFF_FORM_DOB' | t"
            [error]="errorFor('dateOfBirth')"
            [max]="today"
          />

          <cmp-select-field
            formControlName="gender"
            controlId="staff-gender"
            [label]="'CI_STAFF_FORM_GENDER' | t"
            [options]="genderOptions()"
            [placeholder]="'CI_STAFF_FORM_NOT_SAID' | t"
            [error]="errorFor('gender')"
          />

          <cmp-text-field
            formControlName="personalEmail"
            controlId="staff-personal-email"
            type="email"
            autocomplete="off"
            leadingIcon="envelope"
            [label]="'CI_STAFF_FORM_PERSONAL_EMAIL' | t"
            [placeholder]="'CI_STAFF_FORM_PERSONAL_EMAIL_PLACEHOLDER' | t"
            [note]="'CI_STAFF_FORM_PERSONAL_EMAIL_NOTE' | t"
            [error]="errorFor('personalEmail')"
            [maxLength]="255"
          />

          <cmp-text-field
            formControlName="photoUrl"
            controlId="staff-photo"
            type="url"
            autocomplete="off"
            leadingIcon="user-bold"
            [label]="'CI_STAFF_FORM_PHOTO' | t"
            [placeholder]="'CI_STAFF_FORM_PHOTO_PLACEHOLDER' | t"
            [note]="'CI_STAFF_FORM_PHOTO_NOTE' | t"
            [error]="errorFor('photoUrl')"
            [maxLength]="500"
          />

          <cmp-phone-field
            formControlName="personalPhone"
            controlId="staff-personal-phone"
            [label]="'CI_STAFF_FORM_PERSONAL_PHONE' | t"
            [placeholder]="'CI_STAFF_FORM_PHONE_PLACEHOLDER' | t"
            [codeLabel]="'CI_DEPT_FORM_PHONE_CODE' | t"
            [error]="errorFor('personalPhone')"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="identification-badge-bold"
        tone="neutral"
        [title]="'CI_STAFF_SECTION_POST' | t"
        [subtitle]="'CI_STAFF_SECTION_POST_SUB' | t"
        [remaining]="remainingIn(['employeeCode', 'designation', 'joiningDate'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="employeeCode"
            controlId="staff-code"
            autocomplete="off"
            leadingIcon="hash"
            [label]="'CI_STAFF_FORM_CODE' | t"
            [placeholder]="'CI_STAFF_FORM_CODE_PLACEHOLDER' | t"
            [note]="'CI_STAFF_FORM_CODE_HINT' | t"
            [error]="errorFor('employeeCode')"
            [maxLength]="30"
            required
          >
            <cmp-button
              field-action
              variant="secondary"
              size="sm"
              [busy]="generatingCode"
              [ariaLabel]="'CI_CODE_GENERATE_HINT' | t"
              (click)="generateCode.emit()"
            >
              <cmp-icon name="sparkle" [size]="14" />
              {{ 'CI_CODE_GENERATE' | t }}
            </cmp-button>
          </cmp-text-field>

          <cmp-select-field
            formControlName="staffCategory"
            controlId="staff-category"
            [label]="'CI_STAFF_FORM_CATEGORY' | t"
            [options]="categoryOptions()"
            [error]="errorFor('staffCategory')"
            required
          />

          <cmp-text-field
            formControlName="designation"
            controlId="staff-designation"
            leadingIcon="chalkboard-teacher-bold"
            [label]="'CI_STAFF_FORM_DESIGNATION' | t"
            [placeholder]="'CI_STAFF_FORM_DESIGNATION_PLACEHOLDER' | t"
            [error]="errorFor('designation')"
            [maxLength]="60"
            required
          />

          <cmp-select-field
            formControlName="departmentPublicId"
            controlId="staff-department"
            leadingIcon="buildings-bold"
            [label]="'CI_STAFF_FORM_DEPARTMENT' | t"
            [options]="departmentOptions()"
            [placeholder]="'CI_STAFF_FORM_NO_DEPARTMENT' | t"
            [note]="'CI_STAFF_FORM_DEPARTMENT_NOTE' | t"
            [error]="errorFor('departmentPublicId')"
          />

          <cmp-select-field
            formControlName="employmentType"
            controlId="staff-employment-type"
            [label]="'CI_STAFF_FORM_EMPLOYMENT_TYPE' | t"
            [options]="employmentTypeOptions()"
            [error]="errorFor('employmentType')"
            required
          />

          <cmp-select-field
            formControlName="status"
            controlId="staff-status"
            [label]="'CI_STAFF_FORM_STATUS' | t"
            [options]="statusOptions()"
            [note]="'CI_STAFF_FORM_STATUS_NOTE' | t"
            [error]="errorFor('status')"
            required
          />

          <cmp-date-field
            formControlName="joiningDate"
            controlId="staff-joining"
            [label]="'CI_STAFF_FORM_JOINING' | t"
            [error]="errorFor('joiningDate')"
            required
          />

          <cmp-date-field
            formControlName="confirmationDate"
            controlId="staff-confirmation"
            [label]="'CI_STAFF_FORM_CONFIRMATION' | t"
            [note]="'CI_STAFF_FORM_CONFIRMATION_NOTE' | t"
            [error]="errorFor('confirmationDate')"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="certificate-bold"
        tone="neutral"
        [title]="'CI_STAFF_SECTION_ACADEMIC' | t"
        [subtitle]="'CI_STAFF_SECTION_ACADEMIC_SUB' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="highestQualification"
            controlId="staff-qualification"
            leadingIcon="certificate-bold"
            [label]="'CI_STAFF_FORM_QUALIFICATION' | t"
            [placeholder]="'CI_STAFF_FORM_QUALIFICATION_PLACEHOLDER' | t"
            [error]="errorFor('highestQualification')"
            [maxLength]="80"
          />

          <cmp-text-field
            formControlName="specialization"
            controlId="staff-specialization"
            [label]="'CI_STAFF_FORM_SPECIALIZATION' | t"
            [placeholder]="'CI_STAFF_FORM_SPECIALIZATION_PLACEHOLDER' | t"
            [error]="errorFor('specialization')"
            [maxLength]="150"
          />

          <cmp-text-field
            formControlName="priorExperienceMonths"
            controlId="staff-experience"
            type="number"
            [label]="'CI_STAFF_FORM_EXPERIENCE' | t"
            [note]="'CI_STAFF_FORM_EXPERIENCE_NOTE' | t"
            [error]="errorFor('priorExperienceMonths')"
          />

          <cmp-text-field
            formControlName="teachingLoadHoursPerWeek"
            controlId="staff-load"
            type="number"
            [label]="'CI_STAFF_FORM_LOAD' | t"
            [note]="'CI_STAFF_FORM_LOAD_NOTE' | t"
            [error]="errorFor('teachingLoadHoursPerWeek')"
          />

          <cmp-text-field
            formControlName="officialEmail"
            controlId="staff-official-email"
            type="email"
            autocomplete="off"
            leadingIcon="envelope"
            [label]="'CI_STAFF_FORM_OFFICIAL_EMAIL' | t"
            [placeholder]="'CI_STAFF_FORM_OFFICIAL_EMAIL_PLACEHOLDER' | t"
            [error]="errorFor('officialEmail')"
            [maxLength]="255"
          />

          <cmp-phone-field
            formControlName="officialPhone"
            controlId="staff-official-phone"
            [label]="'CI_STAFF_FORM_OFFICIAL_PHONE' | t"
            [placeholder]="'CI_STAFF_FORM_PHONE_PLACEHOLDER' | t"
            [codeLabel]="'CI_DEPT_FORM_PHONE_CODE' | t"
            [error]="errorFor('officialPhone')"
          />
        </div>
      </cmp-form-section>


      <cmp-form-section
        icon="buildings-bold"
        tone="neutral"
        [title]="'CI_STAFF_SECTION_ADDRESS' | t"
        [subtitle]="'CI_STAFF_SECTION_ADDRESS_SUB' | t"
      >
        <!--
          Two addresses, each in its own block. A person has a home and a
          place they are living now, and the two are different facts: one
          block with a "type" dropdown would make an administrator fill the
          form twice to say both.
        -->
        @for (group of addressGroups(); track group.kind; let index = $index) {
          <div class="address" [formGroup]="addressAt(index)">
            <div class="address-head">
              <h4>{{ group.label | t }}</h4>
              @if (index === 1) {
                <cmp-button variant="ghost" size="sm" (click)="copyCurrentAddress()">
                  {{ 'CI_STAFF_ADDRESS_SAME' | t }}
                </cmp-button>
              }
            </div>

            <div class="grid">
              <cmp-text-field
                class="span2"
                formControlName="addressLine1"
                [controlId]="'staff-address-line1-' + index"
                leadingIcon="buildings-bold"
                [label]="'CI_ADDRESS_LINE1' | t"
                [placeholder]="'CI_ADDRESS_LINE1_PLACEHOLDER' | t"
                [maxLength]="200"
              />

              <cmp-text-field
                formControlName="addressLine2"
                [controlId]="'staff-address-line2-' + index"
                [label]="'CI_ADDRESS_LINE2' | t"
                [maxLength]="200"
              />

              <cmp-text-field
                formControlName="landmark"
                [controlId]="'staff-address-landmark-' + index"
                [label]="'CI_ADDRESS_LANDMARK' | t"
                [maxLength]="120"
              />

              <cmp-text-field
                formControlName="city"
                [controlId]="'staff-address-city-' + index"
                [label]="'CI_ADDRESS_CITY' | t"
                [maxLength]="100"
              />

              <cmp-text-field
                formControlName="district"
                [controlId]="'staff-address-district-' + index"
                [label]="'CI_ADDRESS_DISTRICT' | t"
                [maxLength]="100"
              />

              <cmp-text-field
                formControlName="state"
                [controlId]="'staff-address-state-' + index"
                [label]="'CI_ADDRESS_STATE' | t"
                [maxLength]="100"
              />

              <cmp-text-field
                formControlName="postcode"
                [controlId]="'staff-address-postcode-' + index"
                [label]="'CI_ADDRESS_POSTCODE' | t"
                [maxLength]="16"
              />

              <cmp-text-field
                formControlName="country"
                [controlId]="'staff-address-country-' + index"
                [label]="'CI_ADDRESS_COUNTRY' | t"
                [maxLength]="100"
              />
            </div>
          </div>
        }

        <p class="hint">{{ 'CI_STAFF_ADDRESS_HINT' | t }}</p>
      </cmp-form-section>

      <cmp-form-section
        icon="certificate-bold"
        tone="neutral"
        [title]="'CI_STAFF_SECTION_EDUCATION' | t"
        [subtitle]="'CI_STAFF_SECTION_EDUCATION_SUB' | t"
      >
        <!--
          A list, because people hold several and an institution cares which.
          Rows are added and removed here rather than on a separate screen:
          an education history is part of appointing somebody, not an
          afterthought.
        -->
        @for (row of qualificationRows().controls; track row; let index = $index) {
          <div class="qualification" [formGroup]="qualificationAt(index)">
            <div class="grid">
              <cmp-select-field
                formControlName="level"
                [controlId]="'staff-qual-level-' + index"
                [label]="'CI_QUALIFICATION_LEVEL' | t"
                [options]="levelOptions()"
              />

              <cmp-text-field
                formControlName="degree"
                [controlId]="'staff-qual-degree-' + index"
                leadingIcon="certificate-bold"
                [label]="'CI_QUALIFICATION_DEGREE' | t"
                [placeholder]="'CI_QUALIFICATION_DEGREE_PLACEHOLDER' | t"
                [maxLength]="100"
              />

              <cmp-text-field
                formControlName="discipline"
                [controlId]="'staff-qual-discipline-' + index"
                [label]="'CI_QUALIFICATION_DISCIPLINE' | t"
                [maxLength]="120"
              />

              <cmp-text-field
                formControlName="institutionName"
                [controlId]="'staff-qual-college-' + index"
                [label]="'CI_QUALIFICATION_COLLEGE' | t"
                [maxLength]="200"
              />

              <cmp-text-field
                formControlName="universityName"
                [controlId]="'staff-qual-university-' + index"
                [label]="'CI_QUALIFICATION_UNIVERSITY' | t"
                [maxLength]="200"
              />

              <cmp-text-field
                formControlName="completionYear"
                [controlId]="'staff-qual-year-' + index"
                type="number"
                [label]="'CI_QUALIFICATION_YEAR' | t"
              />

              <cmp-text-field
                formControlName="percentage"
                [controlId]="'staff-qual-percentage-' + index"
                type="number"
                [label]="'CI_QUALIFICATION_PERCENTAGE' | t"
                [note]="'CI_QUALIFICATION_PERCENTAGE_NOTE' | t"
              />
            </div>

            <cmp-button variant="ghost" size="sm" (click)="removeQualification(index)">
              <cmp-icon name="trash-bold" [size]="14" />
              {{ 'CI_QUALIFICATION_REMOVE' | t }}
            </cmp-button>
          </div>
        }

        @if (qualificationRows().length === 0) {
          <p class="hint">{{ 'CI_QUALIFICATION_NONE' | t }}</p>
        }

        <cmp-button variant="secondary" size="sm" (click)="addQualification()">
          <cmp-icon name="plus" [size]="14" />
          {{ 'CI_QUALIFICATION_ADD' | t }}
        </cmp-button>
      </cmp-form-section>

      @if (generalError) {
        <p class="form-error" role="alert">{{ generalError }}</p>
      }
    </form>
  `,
  styles: [`
    :host { display: block; }
    /* Three columns, as core's forms are, collapsing rather than squeezing. */
    .grid {
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: var(--cmp-s2) var(--cmp-s4);
    }
    @media (max-width: 900px) {
      .grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    }
    @media (max-width: 620px) {
      .grid { grid-template-columns: 1fr; }
    }
    form { display: flex; flex-direction: column; gap: var(--cmp-s2); }

    .span2 { grid-column: span 2; }
    @media (max-width: 620px) { .span2 { grid-column: span 1; } }

    .address + .address, .qualification + .qualification {
      margin-top: var(--cmp-s3);
      padding-top: var(--cmp-s3);
      border-top: 1px solid var(--cmp-border-subtle);
    }
    .address-head { display: flex; align-items: center; justify-content: space-between; }
    .address-head h4, .qualification h4 {
      margin: 0 0 var(--cmp-s1); font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-secondary); text-transform: uppercase; letter-spacing: .04em;
    }
    .qualification { display: flex; flex-direction: column; gap: var(--cmp-s1); align-items: flex-start; }
    .hint { margin: var(--cmp-s2) 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .form-error {
      margin: 0;
      padding: var(--cmp-s2) var(--cmp-s3);
      background: var(--statusDangerBg);
      color: var(--statusDanger);
      border-radius: var(--cmp-r-md);
      font: var(--cmp-small);
    }
  `],
})
export class StaffFormComponent implements OnInit {

  /** The member of staff being edited, or null to appoint somebody. */
  @Input() member: Staff | null = null;

  /** The departments somebody can be appointed to. */
  @Input() departments: readonly Department[] = [];

  /**
   * What they have studied, as the profile already read it.
   *
   * <p>Passed in rather than fetched here: the page has it, and a form that
   * went and got its own copy would show something different from the tab
   * behind it.
   */
  @Input() qualifications: readonly {
    level: string;
    degree: string | null;
    discipline: string | null;
    institutionName: string | null;
    universityName: string | null;
    completionYear: number | null;
    percentage: number | null;
  }[] = [];

  /** Per-field messages from the last rejected save. */
  @Input() serverErrors: Readonly<Record<string, string>> = {};

  /** The message from a failure that belongs to no single field. */
  @Input() generalError = '';

  /** Whether a code is being generated. */
  @Input() generatingCode = false;

  /** The person asked for a generated employee code. */
  readonly generateCode = output<void>();

  /** The form became valid or invalid, so the dialog can enable its save. */
  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  form!: FormGroup;

  /** Nobody was born tomorrow, and nobody joined tomorrow either. */
  readonly today = new Date().toISOString().slice(0, 10);

  ngOnInit(): void {
    this.form = this.buildForm();
    this.announce();
    this.form.valueChanges.subscribe(() => this.announce());
  }

  /** What the form holds, for the page to send. */
  toRequest(): StaffRequest {
    const value = this.form.value as Record<string, string | number | null>;

    return {
      firstName: this.text(value['firstName']) ?? '',
      middleName: this.text(value['middleName']),
      lastName: this.text(value['lastName']) ?? '',
      dateOfBirth: this.text(value['dateOfBirth']),
      gender: this.text(value['gender']),
      personalEmail: this.text(value['personalEmail']),
      personalPhone: this.text(value['personalPhone']),
      photoUrl: this.text(value['photoUrl']),

      departmentPublicId: this.text(value['departmentPublicId']),
      employeeCode: (this.text(value['employeeCode']) ?? '').toUpperCase(),
      staffCategory: (value['staffCategory'] ?? 'TEACHING') as StaffRequest['staffCategory'],
      designation: this.text(value['designation']) ?? '',
      employmentType: (value['employmentType'] ?? 'PERMANENT') as StaffRequest['employmentType'],
      joiningDate: this.text(value['joiningDate']) ?? '',
      confirmationDate: this.text(value['confirmationDate']),
      highestQualification: this.text(value['highestQualification']),
      specialization: this.text(value['specialization']),
      priorExperienceMonths: this.number(value['priorExperienceMonths']),
      teachingLoadHoursPerWeek: this.number(value['teachingLoadHoursPerWeek']),
      officialEmail: this.text(value['officialEmail']),
      officialPhone: this.text(value['officialPhone']),
      status: (value['status'] ?? 'ACTIVE') as StaffRequest['status'],

      addresses: this.addressesIn(),
      qualifications: this.qualificationsIn(),
    };
  }

  // ---- Where they live ----------------------------------------------------

  /** The two address blocks the form draws, in order. */
  addressGroups(): { kind: 'CURRENT' | 'PERMANENT'; label: string }[] {
    return [
      { kind: 'CURRENT', label: 'CI_ADDRESS_CURRENT' },
      { kind: 'PERMANENT', label: 'CI_ADDRESS_PERMANENT' },
    ];
  }

  addressRows(): FormArray {
    return this.form.get('addresses') as FormArray;
  }

  addressAt(index: number): FormGroup {
    return this.addressRows().at(index) as FormGroup;
  }

  /**
   * Copies the current address into the permanent one.
   *
   * <p>Most people's are the same, and typing eight fields twice is how a
   * form teaches somebody to leave the second one empty.
   */
  copyCurrentAddress(): void {
    const current = this.addressAt(0).value as Record<string, string>;
    this.addressAt(1).patchValue({ ...current });
    this.addressAt(1).markAsDirty();
  }

  /**
   * The addresses worth sending.
   *
   * <p>A block with no street and no city was never filled in, and sending it
   * would store an address that says nothing. The first one filled in is the
   * primary, which is what the profile shows where it has room for one.
   */
  private addressesIn(): AddressRequest[] {
    const rows = this.addressRows().value as Record<string, string>[];
    const kinds = this.addressGroups();

    return rows
      .map((row, index) => ({ row, kind: kinds[index].kind }))
      .filter(({ row }) => this.text(row['addressLine1']) !== null && this.text(row['city']) !== null)
      .map(({ row, kind }, position) => ({
        addressType: kind,
        addressLine1: this.text(row['addressLine1']) ?? '',
        addressLine2: this.text(row['addressLine2']),
        landmark: this.text(row['landmark']),
        city: this.text(row['city']) ?? '',
        district: this.text(row['district']),
        state: this.text(row['state']) ?? '',
        country: this.text(row['country']),
        postcode: this.text(row['postcode']),
        primaryAddress: position === 0,
      }));
  }

  // ---- What they studied --------------------------------------------------

  qualificationRows(): FormArray {
    return this.form.get('qualifications') as FormArray;
  }

  qualificationAt(index: number): FormGroup {
    return this.qualificationRows().at(index) as FormGroup;
  }

  addQualification(): void {
    this.qualificationRows().push(this.newQualificationGroup());
  }

  removeQualification(index: number): void {
    this.qualificationRows().removeAt(index);
  }

  levelOptions(): SelectOption[] {
    return [
      { value: 'PHD', label: this.translations.translate('CI_QUALIFICATION_PHD') },
      { value: 'MPHIL', label: this.translations.translate('CI_QUALIFICATION_MPHIL') },
      { value: 'MASTER', label: this.translations.translate('CI_QUALIFICATION_MASTER') },
      { value: 'BACHELOR', label: this.translations.translate('CI_QUALIFICATION_BACHELOR') },
      { value: 'DIPLOMA', label: this.translations.translate('CI_QUALIFICATION_DIPLOMA') },
      { value: 'CERTIFICATION', label: this.translations.translate('CI_QUALIFICATION_CERTIFICATION') },
    ];
  }

  /**
   * The qualifications worth sending.
   *
   * <p>A row with no degree was added and never filled in; it is dropped
   * rather than stored as a blank line in somebody's education history.
   */
  private qualificationsIn(): QualificationRequest[] {
    const rows = this.qualificationRows().value as Record<string, string | number | null>[];

    return rows
      .filter((row) => this.text(row['degree']) !== null)
      .map((row) => ({
        level: String(row['level'] ?? 'BACHELOR'),
        degree: this.text(row['degree']) ?? '',
        discipline: this.text(row['discipline']),
        institutionName: this.text(row['institutionName']),
        universityName: this.text(row['universityName']),
        completionYear: this.number(row['completionYear']),
        percentage: this.number(row['percentage']),
      }));
  }

  /** The category currently chosen, which decides what a generated code looks like. */
  chosenCategory(): string {
    return String(this.form?.get('staffCategory')?.value ?? 'TEACHING');
  }

  /**
   * Drops a generated code into the code box.
   *
   * Marked dirty, not saved: it is the person's to keep or change, and the
   * server checks it again when they save.
   */
  applyCode(code: string): void {
    this.form.patchValue({ employeeCode: code });
    this.form.get('employeeCode')?.markAsDirty();
  }

  /** Touches everything, so a save pressed early shows which fields are missing. */
  revealErrors(): void {
    this.form.markAllAsTouched();
  }

  /** How many of this block's required fields are still empty. */
  remainingIn(fields: string[]): number {
    return fields.filter((field) => {
      const control = this.form?.get(field);
      return control !== null && control !== undefined && control.invalid;
    }).length;
  }

  departmentOptions(): SelectOption[] {
    return this.departments.map((department) => ({
      value: String(department.publicId),
      label: `${department.name} (${department.code})`,
    }));
  }

  categoryOptions(): SelectOption[] {
    return [
      { value: 'TEACHING', label: this.translations.translate('CI_STAFF_CATEGORY_TEACHING') },
      { value: 'NON_TEACHING', label: this.translations.translate('CI_STAFF_CATEGORY_NON_TEACHING') },
      { value: 'ADMINISTRATIVE', label: this.translations.translate('CI_STAFF_CATEGORY_ADMINISTRATIVE') },
      { value: 'SUPPORT', label: this.translations.translate('CI_STAFF_CATEGORY_SUPPORT') },
    ];
  }

  employmentTypeOptions(): SelectOption[] {
    return [
      { value: 'PERMANENT', label: this.translations.translate('CI_EMPLOYMENT_PERMANENT') },
      { value: 'CONTRACT', label: this.translations.translate('CI_EMPLOYMENT_CONTRACT') },
      { value: 'VISITING', label: this.translations.translate('CI_EMPLOYMENT_VISITING') },
      { value: 'GUEST', label: this.translations.translate('CI_EMPLOYMENT_GUEST') },
      { value: 'PROBATION', label: this.translations.translate('CI_EMPLOYMENT_PROBATION') },
      { value: 'INTERN', label: this.translations.translate('CI_EMPLOYMENT_INTERN') },
    ];
  }

  /**
   * The statuses an edit may set.
   *
   * The three that mean somebody has left are absent on purpose: leaving
   * needs a date with it, which the relieve dialog asks for. The server
   * refuses them here too, so this is not the only guard.
   */
  statusOptions(): SelectOption[] {
    return [
      { value: 'ACTIVE', label: this.translations.translate('CI_STAFF_STATUS_ACTIVE') },
      { value: 'ON_LEAVE', label: this.translations.translate('CI_STAFF_STATUS_ON_LEAVE') },
      { value: 'SUSPENDED', label: this.translations.translate('CI_STAFF_STATUS_SUSPENDED') },
    ];
  }

  genderOptions(): SelectOption[] {
    return [
      { value: 'FEMALE', label: this.translations.translate('CI_GENDER_FEMALE') },
      { value: 'MALE', label: this.translations.translate('CI_GENDER_MALE') },
      { value: 'OTHER', label: this.translations.translate('CI_GENDER_OTHER') },
    ];
  }

  /**
   * The message to show under a control, or an empty string for none.
   *
   * The server's message wins: it knows things this form cannot, and when it
   * has rejected a field there is no point repeating a rule the value now
   * satisfies.
   */
  errorFor(name: string): string {
    const fromServer = this.serverErrors[name];
    if (fromServer) {
      return fromServer;
    }

    const control = this.form?.get(name);
    if (!control || control.valid || !control.touched) {
      return '';
    }
    return this.messageFor(control.errors ?? {});
  }

  /** Which rule to report when a control breaks more than one. */
  private messageFor(errors: Record<string, unknown>): string {
    if (errors['required']) {
      return this.translations.translate('CI_FORM_REQUIRED');
    }
    if (errors['maxlength']) {
      return this.translations.translate('CI_FORM_TOO_LONG');
    }
    if (errors['email']) {
      return this.translations.translate('CI_FORM_INVALID_EMAIL');
    }
    if (errors['pattern']) {
      return this.translations.translate('CI_FORM_INVALID_PATTERN');
    }
    if (errors['min'] || errors['max']) {
      return this.translations.translate('CI_FORM_OUT_OF_RANGE');
    }
    return this.translations.translate('CI_FORM_INVALID');
  }

  /** Tells the dialog whether the form can be saved. */
  private announce(): void {
    this.validityChange.emit(this.form.valid);
  }

  /**
   * The form, filled in from the appointment when there is one.
   *
   * There is no institution control. A person works at one institute, and the
   * server files what they create under it - so asking would be a question
   * with one answer that the screen is in no position to check.
   */
  private buildForm(): FormGroup {
    const existing = this.member;

    return this.builder.group({
      firstName: [existing?.firstName ?? '', [Validators.required, Validators.maxLength(100)]],
      middleName: ['', [Validators.maxLength(100)]],
      lastName: [existing?.lastName ?? '', [Validators.required, Validators.maxLength(100)]],
      dateOfBirth: [existing?.dateOfBirth ?? ''],
      gender: [existing?.gender ?? ''],
      personalEmail: [existing?.personalEmail ?? '', [Validators.email, Validators.maxLength(255)]],
      personalPhone: [existing?.personalPhone ?? ''],
      photoUrl: [existing?.photoUrl ?? '', [Validators.maxLength(500)]],

      departmentPublicId: [existing?.departmentPublicId ?? ''],
      employeeCode: [
        existing?.employeeCode ?? '',
        [Validators.required, Validators.maxLength(30), Validators.pattern(/^[A-Za-z0-9-]+$/)],
      ],
      staffCategory: [existing?.staffCategory ?? 'TEACHING', [Validators.required]],
      designation: [existing?.designation ?? '', [Validators.required, Validators.maxLength(60)]],
      employmentType: [existing?.employmentType ?? 'PERMANENT', [Validators.required]],
      joiningDate: [existing?.joiningDate ?? '', [Validators.required]],
      confirmationDate: [existing?.confirmationDate ?? ''],
      highestQualification: [existing?.highestQualification ?? '', [Validators.maxLength(80)]],
      specialization: [existing?.specialization ?? '', [Validators.maxLength(150)]],
      priorExperienceMonths: [
        existing?.priorExperienceMonths ?? null,
        [Validators.min(0), Validators.max(900)],
      ],
      teachingLoadHoursPerWeek: [
        existing?.teachingLoadHoursPerWeek ?? null,
        [Validators.min(0), Validators.max(60)],
      ],
      officialEmail: [existing?.officialEmail ?? '', [Validators.email, Validators.maxLength(255)]],
      officialPhone: [existing?.officialPhone ?? ''],
      status: [this.editableStatusOf(existing), [Validators.required]],

      addresses: this.builder.array([
        this.newAddressGroup(this.addressOf(existing, 'CURRENT')),
        this.newAddressGroup(this.addressOf(existing, 'PERMANENT')),
      ]),
      qualifications: this.builder.array(
        (this.qualifications ?? []).map((row) => this.newQualificationGroup(row))),
    });
  }

  /** The address of one kind the record already holds, or null. */
  private addressOf(existing: Staff | null, kind: string) {
    return (existing?.addresses ?? []).find((address) => address.addressType === kind) ?? null;
  }

  /** One address block, empty or filled in from what is on file. */
  private newAddressGroup(existing: NonNullable<Staff['addresses']>[number] | null): FormGroup {
    return this.builder.group({
      addressLine1: [existing?.addressLine1 ?? '', [Validators.maxLength(200)]],
      addressLine2: [existing?.addressLine2 ?? '', [Validators.maxLength(200)]],
      landmark: [existing?.landmark ?? '', [Validators.maxLength(120)]],
      city: [existing?.city ?? '', [Validators.maxLength(100)]],
      district: [existing?.district ?? '', [Validators.maxLength(100)]],
      state: [existing?.state ?? '', [Validators.maxLength(100)]],
      postcode: [existing?.postcode ?? '', [Validators.maxLength(16)]],
      country: [existing?.country ?? 'India', [Validators.maxLength(100)]],
    });
  }

  /** One qualification row, empty or filled in from what is on file. */
  private newQualificationGroup(existing?: {
    level: string;
    degree: string | null;
    discipline: string | null;
    institutionName: string | null;
    universityName: string | null;
    completionYear: number | null;
    percentage: number | null;
  }): FormGroup {
    return this.builder.group({
      level: [existing?.level ?? 'MASTER', [Validators.required]],
      degree: [existing?.degree ?? '', [Validators.maxLength(100)]],
      discipline: [existing?.discipline ?? '', [Validators.maxLength(120)]],
      institutionName: [existing?.institutionName ?? '', [Validators.maxLength(200)]],
      universityName: [existing?.universityName ?? '', [Validators.maxLength(200)]],
      completionYear: [existing?.completionYear ?? null,
        [Validators.min(1900), Validators.max(2100)]],
      percentage: [existing?.percentage ?? null, [Validators.min(0), Validators.max(100)]],
    });
  }

  /**
   * The status the form starts on.
   *
   * Somebody who has already left is shown as active rather than with a
   * status this form cannot set: the dropdown offers only the three a running
   * employment can be in, and an edit of a relieved record is re-engagement.
   */
  private editableStatusOf(existing: Staff | null): string {
    const status = existing?.status ?? 'ACTIVE';
    return ['ACTIVE', 'ON_LEAVE', 'SUSPENDED'].includes(status) ? status : 'ACTIVE';
  }

  private text(value: string | number | null): string | null {
    const text = value === null || value === undefined ? '' : String(value).trim();
    return text === '' ? null : text;
  }

  private number(value: string | number | null): number | null {
    const text = this.text(value);
    if (text === null) {
      return null;
    }
    const parsed = Number(text);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
