import { ChangeDetectionStrategy, Component, Input, OnInit, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonComponent } from '../../ui/button.component';
import { DateFieldComponent } from '../../ui/date-field.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { CoreRole, CoreRoleRequest, CoreUser } from './core-admin.service';

/**
 * The statuses each kind of role may be in.
 *
 * <p>Core validates the status against the enum belonging to the role, and
 * the three roles without an enum of their own take whatever they are sent.
 * Offering a free-text box for those three would invite typos into a field
 * other screens switch on, so they get the same three states a person has.
 */
const STATUSES: Record<string, string[]> = {
  STUDENT: ['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED', 'SUSPENDED', 'DROPPED_OUT'],
  TEACHER: ['ACTIVE', 'INACTIVE', 'RETIRED', 'RESIGNED', 'SUSPENDED'],
  PRINCIPAL: ['ACTIVE', 'INACTIVE', 'RETIRED', 'RESIGNED', 'SUSPENDED'],
  ADMIN: ['ACTIVE', 'INACTIVE', 'SUSPENDED'],
  STAFF: ['ACTIVE', 'INACTIVE', 'SUSPENDED'],
  PARENT: ['ACTIVE', 'INACTIVE', 'SUSPENDED'],
};

/** What each role lets somebody do, in one line, at the point of granting it. */
const EXPLAINS: Record<string, string> = {
  PRINCIPAL: 'CI_ROLE_EXPLAIN_PRINCIPAL',
  ADMIN: 'CI_ROLE_EXPLAIN_ADMIN',
  TEACHER: 'CI_ROLE_EXPLAIN_TEACHER',
  STAFF: 'CI_ROLE_EXPLAIN_STAFF',
  STUDENT: 'CI_ROLE_EXPLAIN_STUDENT',
  PARENT: 'CI_ROLE_EXPLAIN_PARENT',
};

/** What the dialog hands back when it is saved. */
export interface RoleEdit {
  institutionRoleId: number | null;
  request: CoreRoleRequest;
}

/**
 * Grants a role, or changes one already held.
 *
 * <p>One dialog for both because the payload is the same on either verb -
 * core takes the whole role and applies the fields it was sent. The only
 * difference the form makes is that the role type is fixed once granted: a
 * teacher is not turned into a student in place, they are granted the second
 * role and, if they have truly left, the first is revoked.
 */
@Component({
  selector: 'cmp-role-editor',
  standalone: true,
  imports: [
    ButtonComponent, DateFieldComponent, IconComponent, ModalComponent, ReactiveFormsModule,
    SelectFieldComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-modal
      size="md"
      [title]="(editing ? 'CI_ROLE_EDIT_TITLE' : 'CI_ROLE_GRANT_TITLE') | t"
      [subtitle]="person.fullName || ''"
      [closeLabel]="'CI_ACTION_CANCEL' | t"
      (dismiss)="cancelled.emit()"
    >
      <form [formGroup]="form" class="grid">
        <cmp-select-field
          class="span"
          controlId="role-type"
          [label]="'CI_ROLE_FIELD_ROLE' | t"
          [options]="roleOptions"
          formControlName="role"
          required
          [note]="(editing ? 'CI_ROLE_TYPE_FIXED' : explainFor(form.controls.role.value)) | t"
          (selectionChange)="onRoleChange($event)"
        />

        <cmp-select-field
          controlId="role-institute"
          [label]="'CI_ROLE_FIELD_INSTITUTE' | t"
          [options]="instituteOptions"
          formControlName="institutionCode"
          required
        />

        <cmp-select-field
          controlId="role-status"
          [label]="'CI_ROLE_FIELD_STATUS' | t"
          [options]="statusOptions()"
          formControlName="roleStatus"
          required
        />

        <cmp-select-field
          controlId="role-department"
          [label]="'CI_ROLE_FIELD_DEPARTMENT' | t"
          [options]="departmentOptions"
          formControlName="departmentName"
          [placeholder]="'CI_ROLE_WHOLE_INSTITUTION' | t"
          [note]="'CI_ROLE_DEPARTMENT_NOTE' | t"
        />

        <cmp-text-field
          controlId="role-code"
          [label]="codeLabel() | t"
          formControlName="roleCode"
          [hint]="'CI_ROLE_CODE_HINT' | t"
        />

        <cmp-text-field
          controlId="role-designation"
          [label]="'CI_ROLE_FIELD_DESIGNATION' | t"
          formControlName="designation"
          [hint]="'CI_ROLE_DESIGNATION_HINT' | t"
        />

        <cmp-date-field
          controlId="role-appointed"
          [label]="'CI_ROLE_FIELD_APPOINTED' | t"
          formControlName="appointmentDate"
        />

        <label class="primary span" [class.on]="form.controls.primaryRole.value">
          <input type="checkbox" formControlName="primaryRole" />
          <span class="box"><cmp-icon name="check-circle-bold" [size]="14" /></span>
          <span class="text">
            <b>{{ 'CI_ROLE_FIELD_PRIMARY' | t }}</b>
            <small>{{ 'CI_ROLE_PRIMARY_HINT' | t }}</small>
          </span>
        </label>
      </form>

      @if (error) {
        <p class="error"><cmp-icon name="warning-bold" [size]="14" /> {{ error }}</p>
      }

      <div modalFooter class="footer">
        <cmp-button variant="secondary" [disabled]="busy" (click)="cancelled.emit()">
          {{ 'CI_ACTION_CANCEL' | t }}
        </cmp-button>
        <cmp-button variant="primary" [busy]="busy" [disabled]="form.invalid" (click)="save()">
          {{ (editing ? 'CI_ROLE_SAVE' : 'CI_ROLE_GRANT') | t }}
        </cmp-button>
      </div>
    </cmp-modal>
  `,
  styles: [`
    .grid { display: grid; grid-template-columns: 1fr 1fr; gap: var(--cmp-s3) var(--cmp-s4); }
    .span { grid-column: 1 / -1; }
    @media (max-width: 640px) { .grid { grid-template-columns: 1fr; } }

    .primary {
      display: flex; align-items: flex-start; gap: var(--cmp-s3); cursor: pointer;
      padding: var(--cmp-s3); border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md); background: var(--cmp-surface-sunken);
    }
    .primary.on { border-color: var(--primaryColor300); background: var(--primaryColor50); }
    .primary input { position: absolute; opacity: 0; pointer-events: none; }
    .box {
      width: 20px; height: 20px; flex: none; display: grid; place-items: center;
      border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-sm);
      background: var(--cmp-surface); color: transparent;
    }
    .primary.on .box {
      background: var(--primaryColor600); border-color: var(--primaryColor600); color: #fff;
    }
    .text { display: flex; flex-direction: column; gap: 2px; }
    .text b { font: var(--cmp-small); font-weight: 600; }
    .text small { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .error {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: var(--cmp-s3) 0 0; padding: var(--cmp-s2) var(--cmp-s3);
      border-radius: var(--cmp-r-sm);
      background: var(--statusDangerBg); color: var(--statusDanger);
      font: var(--cmp-caption);
    }
    .footer { display: flex; justify-content: flex-end; gap: var(--cmp-s2); }
  `],
})
export class RoleEditorComponent implements OnInit {

  /** The person the role belongs to. */
  @Input({ required: true }) person!: CoreUser;

  /** The role being changed, or null when one is being granted. */
  @Input() role: CoreRole | null = null;

  /** Institutes the signed-in administrator may grant a role at. */
  @Input() instituteOptions: SelectOption[] = [];

  /** Departments of this institute, for the roles that sit inside one. */
  @Input() departmentOptions: SelectOption[] = [];

  /** Core's refusal, shown in the dialog rather than as a toast that outlives it. */
  @Input() error = '';

  @Input() busy = false;

  readonly saved = output<RoleEdit>();
  readonly cancelled = output<void>();

  readonly form = new FormGroup({
    role: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    institutionCode: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    roleStatus: new FormControl('ACTIVE', { nonNullable: true, validators: [Validators.required] }),
    departmentName: new FormControl(''),
    roleCode: new FormControl(''),
    designation: new FormControl(''),
    appointmentDate: new FormControl(''),
    primaryRole: new FormControl(false),
  });

  get editing(): boolean {
    return this.role !== null;
  }

  readonly roleOptions: SelectOption[] =
    ['PRINCIPAL', 'ADMIN', 'TEACHER', 'STAFF', 'STUDENT', 'PARENT']
      .map((role) => ({ value: role, label: titleCase(role) }));

  ngOnInit(): void {
    const role = this.role;
    if (role) {
      this.form.patchValue({
        role: role.role ?? '',
        institutionCode: role.institutionCode ?? '',
        roleStatus: role.roleStatus ?? 'ACTIVE',
        departmentName: role.departmentName ?? '',
        roleCode: role.roleCode ?? '',
        designation: role.designation ?? '',
        appointmentDate: role.appointmentDate ?? '',
        primaryRole: role.primaryRole ?? false,
      });
      this.form.controls.role.disable();
    } else {
      this.form.controls.role.setValue('TEACHER');
      this.form.controls.institutionCode.setValue(
        String(this.instituteOptions[0]?.value ?? ''));
      this.form.controls.primaryRole.setValue(
        (this.person.institutionRoles ?? []).length === 0);
    }
  }

  onRoleChange(role: string): void {
    // The status the form is holding may not exist for the role just picked -
    // GRADUATED means nothing for a member of staff - so fall back to ACTIVE,
    // which every role has.
    const allowed = STATUSES[role] ?? ['ACTIVE'];
    if (!allowed.includes(this.form.controls.roleStatus.value)) {
      this.form.controls.roleStatus.setValue('ACTIVE');
    }
  }

  statusOptions(): SelectOption[] {
    const role = this.form.getRawValue().role;
    return (STATUSES[role] ?? ['ACTIVE', 'INACTIVE', 'SUSPENDED'])
      .map((status) => ({ value: status, label: titleCase(status) }));
  }

  codeLabel(): string {
    return this.form.getRawValue().role === 'STUDENT'
      ? 'CI_ROLE_FIELD_ENROLMENT'
      : 'CI_ROLE_FIELD_EMPLOYEE_CODE';
  }

  explainFor(role: string): string {
    return EXPLAINS[role] ?? 'CI_ROLE_EXPLAIN_NONE';
  }

  save(): void {
    const value = this.form.getRawValue();
    const institute = this.instituteOptions
      .find((option) => option.value === value.institutionCode);

    this.saved.emit({
      institutionRoleId: this.role?.institutionRoleId ?? null,
      request: {
        baseUserId: this.person.userId,
        role: value.role,
        institutionCode: value.institutionCode,
        institutionName: institute?.label ?? null,
        roleStatus: value.roleStatus,
        departmentName: blankToNull(value.departmentName),
        roleCode: blankToNull(value.roleCode),
        designation: blankToNull(value.designation),
        appointmentDate: blankToNull(value.appointmentDate),
        primaryRole: value.primaryRole ?? false,
      },
    });
  }
}

function blankToNull(value: string | null | undefined): string | null {
  const trimmed = (value ?? '').trim();
  return trimmed === '' ? null : trimmed;
}

function titleCase(value: string): string {
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ');
}
