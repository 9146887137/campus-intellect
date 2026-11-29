import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Department, DepartmentRequest } from '../../core/models/campus.models';
import { DepartmentDraft } from './department-ai.service';
import { ButtonComponent } from '../../ui/button.component';
import { DateFieldComponent } from '../../ui/date-field.component';
import { FormSectionComponent } from '../../ui/form-section.component';
import { IconComponent } from '../../ui/icon.component';
import { PhoneFieldComponent } from '../../ui/phone-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * The create and edit form for a department.
 *
 * One component for both: the fields, the rules and the layout are the same,
 * and the only difference is whether it starts empty.
 *
 * Laid out as blocks - what it is, how to reach it, where it sits - rather
 * than one run of boxes, because a form read in three short questions is
 * filled in faster than the same fields in a column. The dialog around it
 * counts what is still required; this component says which fields those are.
 *
 * Validation happens twice, deliberately. The rules here mirror the API's so
 * an obvious mistake is caught without a round trip, and the API's answer is
 * still shown per field when it rejects something this form could not know
 * about - a code another department already holds, a parent that was retired.
 */
@Component({
  selector: 'cmp-department-form',
  standalone: true,
  imports: [
    ButtonComponent, DateFieldComponent, FormSectionComponent, IconComponent, PhoneFieldComponent,
    ReactiveFormsModule, SelectFieldComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate>
      <cmp-form-section
        icon="buildings-bold"
        [title]="'CI_DEPT_SECTION_BASIC' | t"
        [subtitle]="'CI_DEPT_SECTION_BASIC_SUB' | t"
        [remaining]="remainingIn(['code', 'name'])"
        [remainingLabel]="'CI_FORM_REQUIRED_LEFT' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="name"
            controlId="dept-name"
            leadingIcon="buildings-bold"
            [label]="'CI_DEPT_FORM_NAME' | t"
            [placeholder]="'CI_DEPT_FORM_NAME_PLACEHOLDER' | t"
            [error]="errorFor('name')"
            [maxLength]="150"
            required
          />

          <cmp-text-field
            formControlName="code"
            controlId="dept-code"
            autocomplete="off"
            leadingIcon="hash"
            [label]="'CI_DEPT_FORM_CODE' | t"
            [placeholder]="'CI_DEPT_FORM_CODE_PLACEHOLDER' | t"
            [note]="'CI_DEPT_FORM_CODE_HINT' | t"
            [error]="errorFor('code')"
            [maxLength]="20"
            required
          >
            <cmp-button
              field-action
              variant="secondary"
              size="sm"
              [busy]="generatingCode"
              [disabled]="!canSuggest()"
              [ariaLabel]="'CI_CODE_GENERATE_HINT' | t"
              (click)="generateCode.emit()"
            >
              <cmp-icon name="sparkle" [size]="14" />
              {{ 'CI_CODE_GENERATE' | t }}
            </cmp-button>
          </cmp-text-field>

          <cmp-select-field
            formControlName="status"
            controlId="dept-status"
            [label]="'CI_DEPT_FORM_STATUS' | t"
            [options]="statusOptions()"
            [error]="errorFor('status')"
            required
          />

          <cmp-select-field
            formControlName="parentDepartmentPublicId"
            controlId="dept-parent"
            leadingIcon="tree-structure-bold"
            [label]="'CI_DEPT_FORM_PARENT' | t"
            [options]="parentOptions()"
            [placeholder]="'CI_DEPT_FORM_PARENT_NONE' | t"
            [note]="'CI_DEPT_FORM_PARENT_NOTE' | t"
            [error]="errorFor('parentDepartmentPublicId')"
          />

          <cmp-date-field
            formControlName="establishedOn"
            controlId="dept-established"
            [label]="'CI_DEPT_FORM_ESTABLISHED' | t"
            [note]="'CI_DEPT_FORM_ESTABLISHED_NOTE' | t"
            [error]="errorFor('establishedOn')"
            [max]="today"
          />
        </div>
      </cmp-form-section>

      <cmp-form-section
        icon="chats-circle-bold"
        tone="neutral"
        [title]="'CI_DEPT_SECTION_CONTACT' | t"
        [subtitle]="'CI_DEPT_SECTION_CONTACT_SUB' | t"
      >
        <div class="grid">
          <cmp-text-field
            formControlName="email"
            controlId="dept-email"
            type="email"
            autocomplete="off"
            leadingIcon="envelope"
            [label]="'CI_DEPT_FORM_EMAIL' | t"
            [placeholder]="'CI_DEPT_FORM_EMAIL_PLACEHOLDER' | t"
            [error]="errorFor('email')"
            [maxLength]="255"
          />

          <cmp-phone-field
            formControlName="phone"
            controlId="dept-phone"
            [label]="'CI_DEPT_FORM_PHONE' | t"
            [placeholder]="'CI_DEPT_FORM_PHONE_PLACEHOLDER' | t"
            [codeLabel]="'CI_DEPT_FORM_PHONE_CODE' | t"
            [error]="errorFor('phone')"
          />

          <cmp-text-field
            class="span3"
            formControlName="description"
            controlId="dept-description"
            [rows]="2"
            [label]="'CI_DEPT_FORM_DESCRIPTION' | t"
            [placeholder]="'CI_DEPT_FORM_DESCRIPTION_PLACEHOLDER' | t"
            [error]="errorFor('description')"
            [maxLength]="500"
          >
            <cmp-button
              field-action
              variant="secondary"
              size="sm"
              [busy]="suggesting"
              [disabled]="!canSuggest()"
              [ariaLabel]="'CI_AI_SUGGEST_HINT' | t"
              (click)="suggest.emit()"
            >
              <cmp-icon name="sparkle" [size]="14" />
              {{ 'CI_AI_SUGGEST' | t }}
            </cmp-button>
          </cmp-text-field>
        </div>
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
    .span3 { grid-column: 1 / -1; }
    @media (max-width: 900px) {
      .grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
      .span3 { grid-column: 1 / -1; }
    }
    @media (max-width: 620px) {
      .grid { grid-template-columns: 1fr; }
    }
    form { display: flex; flex-direction: column; gap: var(--cmp-s2); }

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
export class DepartmentFormComponent implements OnInit {

  /** The department being edited, or null to create one. */
  @Input() department: Department | null = null;

  /** Departments that could be the parent of this one. */
  @Input() candidateParents: readonly Department[] = [];

  /** Per-field messages from the last rejected save. */
  @Input() serverErrors: Readonly<Record<string, string>> = {};

  /** The message from a failure that belongs to no single field. */
  @Input() generalError = '';

  /** Whether a suggestion is on its way. */
  @Input() suggesting = false;

  /** Whether a code is being generated. */
  @Input() generatingCode = false;

  /** The person asked for a generated code. */
  readonly generateCode = output<void>();

  /** The person asked for a suggested description. */
  readonly suggest = output<void>();

  /** The form became valid or invalid, so the dialog can enable its save. */
  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  /** The required fields, named once: the progress count and the blocks share them. */
  static readonly REQUIRED = ['code', 'name', 'status'];

  form!: FormGroup;

  /** Nothing can have been established tomorrow. */
  readonly today = new Date().toISOString().slice(0, 10);

  ngOnInit(): void {
    this.form = this.buildForm();
    this.announce();
    this.form.valueChanges.subscribe(() => this.announce());
  }

  /**
   * Whether there is enough to write a description from.
   *
   * The name, and nothing else: that is what the assistant is given and what
   * it needs. Offering the button before anything is typed would promise a
   * suggestion the model cannot make.
   */
  canSuggest(): boolean {
    const name = this.form?.get('name')?.value;
    return typeof name === 'string' && name.trim().length > 0;
  }

  /** What the form currently holds, for the assistant to write from. */
  toDraft(): DepartmentDraft {
    const value = this.form.value as Record<string, string | number | null>;
    const parent = this.candidateParents
      .find((candidate) => candidate.publicId === value['parentDepartmentPublicId']);

    return {
      name: String(value['name'] ?? '').trim(),
      code: this.toText(value['code']),
      status: this.toText(value['status']),
      parentDepartmentName: parent ? parent.name : null,
      establishedYear: this.yearOf(value['establishedOn']),
    };
  }

  /** What the form holds, for the page to send. */
  toRequest(): DepartmentRequest {
    const value = this.form.value as Record<string, string | number | null>;

    return {
      parentDepartmentPublicId: this.toText(value['parentDepartmentPublicId']),
      code: String(value['code'] ?? '').trim().toUpperCase(),
      name: String(value['name'] ?? '').trim(),
      description: this.toText(value['description']),
      email: this.toText(value['email']),
      phone: this.toText(value['phone']),
      establishedYear: this.yearOf(value['establishedOn']),
      status: (value['status'] ?? 'ACTIVE') as DepartmentRequest['status'],
    };
  }

  /**
   * Drops a generated code into the code box.
   *
   * Marked dirty, not saved: it is the person's to keep or change, and the
   * server will check it again when they save.
   */
  applyCode(code: string): void {
    this.form.patchValue({ code });
    this.form.get('code')?.markAsDirty();
  }

  /**
   * Drops a suggestion into the description box.
   *
   * Marked dirty, not saved: it is now the person's text to keep or change,
   * and nothing has been written anywhere.
   */
  applySuggestion(text: string): void {
    this.form.patchValue({ description: text });
    this.form.get('description')?.markAsDirty();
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

  parentOptions(): SelectOption[] {
    return this.candidateParents.map((candidate) => ({
      value: String(candidate.publicId),
      label: `${candidate.name} (${candidate.code})`,
    }));
  }

  statusOptions(): SelectOption[] {
    return [
      { value: 'ACTIVE', label: this.translations.translate('CI_STATUS_ACTIVE') },
      { value: 'INACTIVE', label: this.translations.translate('CI_STATUS_INACTIVE') },
      { value: 'MERGED', label: this.translations.translate('CI_STATUS_MERGED') },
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
    return this.translations.translate('CI_FORM_INVALID');
  }

  /** Tells the dialog whether the form can be saved. */
  private announce(): void {
    this.validityChange.emit(this.form.valid);
  }

  /**
   * The form, filled in from the department when there is one.
   *
   * There is no institution control. A person works at one institute, and the
   * server files what they create under it - so asking would be a question
   * with one answer that the screen is in no position to check.
   */
  private buildForm(): FormGroup {
    const existing = this.department;

    return this.builder.group({
      code: [
        existing?.code ?? '',
        [Validators.required, Validators.maxLength(20), Validators.pattern(/^[A-Za-z0-9-]+$/)],
      ],
      name: [existing?.name ?? '', [Validators.required, Validators.maxLength(150)]],
      status: [existing?.status ?? 'ACTIVE', [Validators.required]],
      parentDepartmentPublicId: [existing?.parentDepartmentPublicId ?? ''],
      establishedOn: [this.dateOf(existing?.establishedYear ?? null)],
      email: [existing?.email ?? '', [Validators.email, Validators.maxLength(255)]],
      phone: [existing?.phone ?? ''],
      description: [existing?.description ?? '', [Validators.maxLength(500)]],
    });
  }

  /**
   * The year as a date the picker can show.
   *
   * The API keeps a year; the control is a date. The first of January stands
   * for the year, and only the year is sent back - so nothing invents a
   * founding day that was never recorded.
   */
  private dateOf(year: number | null): string {
    return year === null ? '' : `${year}-01-01`;
  }

  private yearOf(value: string | number | null): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const year = Number(String(value).slice(0, 4));
    return Number.isFinite(year) ? year : null;
  }

  private toText(value: string | number | null): string | null {
    const text = value === null || value === undefined ? '' : String(value).trim();
    return text === '' ? null : text;
  }
}
