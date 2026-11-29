import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { Batch, Department, Program, Student, StudentStatus } from '../../core/models/campus.models';
import { BatchService } from '../batches/batch.service';
import { DepartmentService } from '../departments/department.service';
import { ProgramService } from '../programs/program.service';
import { StudentFormComponent } from './student-form.component';
import { PersonStatusDialogComponent } from '../../ui/person-status-dialog.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { ModalComponent } from '../../ui/modal.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SelectFieldComponent, SelectOption as SelectFieldOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';
import { ButtonComponent } from '../../ui/button.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { SelectOption } from '../../ui/select-field.component';
import { ToastService } from '../../ui/toast.service';
import { CardComponent } from '../../ui/card.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { StudentService } from './student.service';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';

/** The students enrolled at this institute. */
@Component({
  selector: 'cmp-students-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, DataTableComponent, FilterPopoverComponent,
    FormDialogComponent, IconComponent, ModalComponent, PageHeaderComponent,
    PersonStatusDialogComponent, RowMenuComponent, SearchFieldComponent, SelectFieldComponent,
    StatusChipComponent, StudentFormComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_STUDENTS_TITLE' | t"
      [description]="'CI_STUDENTS_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" (click)="openCreate()">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_STUDENTS_ADD' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="count">{{ countLabel }}</span>
        <cmp-search-field [placeholder]="'CI_STUDENTS_SEARCH' | t" (search)="onSearch($event)" />

        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="departmentFilter() !== '' || programFilter() !== '' || statusFilter() !== ''"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="student-department-filter"
              [label]="'CI_STUDENT_FORM_DEPARTMENT' | t"
              [options]="departmentOptions()"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onDepartmentFilter($event)"
            />
            <cmp-select-field
              controlId="student-program-filter"
              [label]="'CI_STUDENT_FORM_PROGRAMME' | t"
              [options]="programFilterOptions()"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onProgramFilter($event)"
            />
            <cmp-select-field
              controlId="student-status-filter"
              [label]="'CI_STUDENTS_COL_STATUS' | t"
              [options]="statusFilterOptions()"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onStatusFilter($event)"
            />
          </cmp-filter-popover>
        </div>
      </div>

      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        rowClickable
        (rowActivate)="openDetail($event)"
        [emptyTitle]="'CI_STUDENTS_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_STUDENTS_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-student let-column="column">
          @switch (column.key) {
            @case ('name') {
              <div class="identity">
                <span class="avatar" aria-hidden="true">{{ initialsOf(student.fullName || student.studentCode) }}</span>
                <div class="lines">
                  <span class="line1">{{ student.fullName || ('CI_STUDENTS_NO_NAME' | t) }}</span>
                  <span class="line2">{{ student.studentCode }}{{ student.registrationNumber ? ' · ' + student.registrationNumber : '' }}</span>
                </div>
              </div>
            }
            @case ('batch') {
              {{ student.batchName || '—' }}
            }
            @case ('actions') {
              <cmp-row-menu
                [items]="rowMenuItems(student)"
                [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                (select)="onRowAction($event, student)"
              />
            }
            @case ('status') {
              <cmp-status-chip [label]="statusKeyFor(student.status) | t" [tone]="toneFor(student.status)" />
            }
            @case ('year') {
              {{ student.currentYearOfStudy ? (('CI_STUDENTS_YEAR_PREFIX' | t) + ' ' + student.currentYearOfStudy) : '—' }}
            }
            @default {
              {{ student[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (viewing(); as student) {
      <cmp-modal
        size="md"
        [title]="student.fullName || student.studentCode"
        [subtitle]="student.studentCode + (student.registrationNumber ? ' · ' + student.registrationNumber : '')"
        [closeLabel]="'CI_ACTION_CLOSE' | t"
        (dismiss)="viewing.set(null)"
      >
        <dl class="details">
          <dt>{{ 'CI_STUDENTS_COL_PROGRAMME' | t }}</dt>
          <dd>{{ student.programName || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_BATCH' | t }}</dt>
          <dd>{{ student.batchName || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_ROLL' | t }}</dt>
          <dd>{{ student.rollNumber || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_YEAR' | t }}</dt>
          <dd>{{ student.currentYearOfStudy ?? '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_ADMITTED' | t }}</dt>
          <dd>{{ student.admissionDate || '—' }}</dd>

          <dt>{{ 'CI_STUDENT_FORM_ADMISSION_TYPE' | t }}</dt>
          <dd>{{ student.admissionType ? (admissionTypeKeyFor(student.admissionType) | t) : '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_STATUS' | t }}</dt>
          <dd>
            <cmp-status-chip
              [label]="statusKeyFor(student.status) | t"
              [tone]="toneFor(student.status)"
            />
          </dd>

          <dt>{{ 'CI_STUDENT_FORM_EMAIL' | t }}</dt>
          <dd>{{ student.personalEmail || '—' }}</dd>

          <dt>{{ 'CI_STUDENT_FORM_PHONE' | t }}</dt>
          <dd>{{ student.personalPhone || '—' }}</dd>

          <!-- Only the last four digits, which is all this API ever returns of
               an Aadhaar number. -->
          <dt>{{ 'CI_STUDENT_FORM_AADHAAR' | t }}</dt>
          <dd>{{ student.aadhaarLastFour ? ('•••• •••• ' + student.aadhaarLastFour) : '—' }}</dd>

          <dt>{{ 'CI_STUDENT_FORM_PAN' | t }}</dt>
          <dd>{{ student.panNumber || '—' }}</dd>
        </dl>

        <div modalFooter class="footer">
          <cmp-button variant="ghost" (click)="viewing.set(null)">{{ 'CI_ACTION_CLOSE' | t }}</cmp-button>
          <cmp-button variant="secondary" (click)="openEdit(student); viewing.set(null)">
            {{ 'CI_ACTION_EDIT' | t }}
          </cmp-button>
        </div>
      </cmp-modal>
    }

    @if (changingStatus(); as student) {
      <cmp-person-status-dialog
        destructive
        askForReason
        reasonRequired
        [title]="'CI_STUDENTS_DEACTIVATE' | t"
        [subject]="student.fullName || student.studentCode"
        [explain]="'CI_STUDENTS_DEACTIVATE_NOTE' | t"
        [statusOptions]="deactivationOptions()"
        [statusLabel]="'CI_STUDENTS_DEACTIVATE_STATUS' | t"
        initialStatus="ON_HOLD"
        [reasonLabel]="'CI_STUDENTS_DEACTIVATE_REASON' | t"
        [reasonNote]="'CI_STUDENTS_DEACTIVATE_REASON_NOTE' | t"
        [confirmLabel]="'CI_STUDENTS_DEACTIVATE' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [busy]="saving()"
        (confirm)="applyStatus(student, $any($event.status), $event.reason ?? '')"
        (cancel)="changingStatus.set(null)"
      />
    }

    @if (editing()) {
      <cmp-form-dialog
        icon="student-bold"
        size="xl"
        [title]="(editingStudent() ? 'CI_STUDENTS_EDIT' : 'CI_STUDENTS_ADD') | t"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editingStudent() ? 'CI_ACTION_SAVE' : 'CI_ACTION_CREATE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="save()"
        (cancel)="closeForm()"
      >
        <cmp-student-form
          [student]="editingStudent()"
          [departmentOptions]="departmentOptions()"
          [programs]="programs()"
          [batches]="batches()"
          [suggestedCode]="suggestedCode()"
          [serverErrors]="serverErrors()"
          (programChange)="loadBatches($event)"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }
  `,
  styles: [`
    /* The page is a column: the heading and the toolbar stay put and the rows
       scroll inside the card. A list of four hundred students that scrolls the
       whole window takes the search box and the filters off the screen with
       it, which is exactly when somebody wants them. */
    :host {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-height: 0;
      gap: var(--cmp-s5);
    }
    cmp-card { flex: 1; min-height: 0; }

    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s4);
      padding: var(--cmp-s3) var(--cmp-s5);
      border-bottom: 1px solid var(--cmp-border-subtle);
      flex-wrap: wrap;
    }
    .count { font: var(--cmp-small); color: var(--cmp-text-muted); white-space: nowrap; }
    .tools { margin-left: auto; display: flex; align-items: center; gap: var(--cmp-s2); }

    .details { display: grid; grid-template-columns: 150px minmax(0, 1fr); gap: var(--cmp-s2) var(--cmp-s4); margin: 0; }
    .details dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .note { margin: 0 0 var(--cmp-s3); font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .footer { display: flex; justify-content: flex-end; gap: var(--cmp-s2); }

    .identity { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .avatar {
      display: grid; place-items: center;
      width: 30px; height: 30px; flex: none;
      border-radius: 50%;
      background: var(--accentColor50);
      color: var(--primaryColor500);
      font: var(--cmp-caption);
    }
    .lines { display: flex; flex-direction: column; min-width: 0; line-height: 1.25; }
    .line1 { font: var(--cmp-body-strong); overflow: hidden; text-overflow: ellipsis; }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }

    .primary-button {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      height: 34px; padding: 0 var(--cmp-s4);
      background: var(--primaryColor500); color: #fff;
      border: 0; border-radius: var(--cmp-r-md);
      font: var(--cmp-body-strong);
    }
    .primary-button:hover { background: var(--primaryColor600); }
  `],
})
export class StudentsPage implements OnInit {

  private readonly students = inject(StudentService);
  private readonly router = inject(Router);
  private readonly departments = inject(DepartmentService);
  private readonly programService = inject(ProgramService);
  private readonly batchService = inject(BatchService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  @ViewChild(StudentFormComponent) private formComponent?: StudentFormComponent;

  readonly state = signal<AsyncState<Student[]>>({ status: 'idle' });

  /** What the form needs to offer a department, a programme and a batch. */
  readonly departmentList = signal<Department[]>([]);
  readonly programs = signal<Program[]>([]);
  readonly batches = signal<Batch[]>([]);

  readonly departmentFilter = signal('');
  readonly programFilter = signal('');
  readonly statusFilter = signal('');

  readonly viewing = signal<Student | null>(null);
  readonly changingStatus = signal<Student | null>(null);


  /** What the next student will be called, asked for when the form opens. */
  readonly suggestedCode = signal('');

  readonly editing = signal(false);
  readonly editingStudent = signal<Student | null>(null);
  readonly formValid = signal(false);
  readonly saving = signal(false);
  readonly serverErrors = signal<Record<string, string>>({});

  private searchTerm = '';
  private total = 0;

  readonly columns: TableColumn<Student>[] = [
    { header: 'CI_STUDENTS_COL_ADMISSION',  key: 'name',     width: 'minmax(200px, 1.4fr)' },
    { header: 'CI_STUDENTS_COL_ROLL',       key: 'roll',     field: 'rollNumber', width: '120px' },
    { header: 'CI_STUDENTS_COL_PROGRAMME',  key: 'prog',     field: 'programName', width: 'minmax(180px, 1.4fr)' },
    { header: 'CI_STUDENTS_COL_BATCH',      key: 'batch',    width: 'minmax(140px, 1fr)' },
    { header: 'CI_STUDENTS_COL_YEAR',       key: 'year',     width: '100px' },
    { header: 'CI_STUDENTS_COL_ADMITTED',   key: 'admitted', field: 'admissionDate', width: '140px' },
    { header: 'CI_STUDENTS_COL_STATUS',     key: 'status',   width: '130px' },
    { header: 'CI_STUDENTS_COL_ACTIONS',    key: 'actions',  width: '72px' },
  ];

  ngOnInit(): void {
    this.load();
    this.loadChoices();
  }

  /**
   * The departments and programmes the form offers.
   *
   * <p>Loaded with the page rather than when the form opens: an administrator
   * who clicks Add should see the choices, not a spinner inside a dialog.
   */
  private loadChoices(): void {
    this.departments.search({ status: 'ACTIVE', limit: 200 }).subscribe({
      next: (page) => this.departmentList.set(page.content),
      error: () => this.departmentList.set([]),
    });

    this.programService.search({ status: 'ACTIVE', size: 200 }).subscribe({
      next: (page) => this.programs.set(page.content),
      error: () => this.programs.set([]),
    });
  }

  /** The batches of the chosen programme, which is the only list that changes. */
  loadBatches(programPublicId: string): void {
    this.batches.set([]);
    this.batchService.findAll(programPublicId, true).subscribe({
      next: (batches) => this.batches.set(batches),
      error: () => this.batches.set([]),
    });
  }

  departmentOptions(): SelectOption[] {
    return this.departmentList().map((department) => ({
      value: department.publicId,
      label: department.name,
    }));
  }

  // ---- Entering a student -------------------------------------------------

  openCreate(): void {
    this.editingStudent.set(null);
    this.serverErrors.set({});
    this.formValid.set(false);
    this.batches.set([]);
    this.suggestedCode.set('');
    this.editing.set(true);

    /* Asked for as the form opens rather than held in advance: two
       administrators adding a student at the same time should each see a
       free code, and the check on save settles it either way. */
    this.students.suggestCode().subscribe({
      next: (suggestion) => this.suggestedCode.set(suggestion.code),
      error: () => this.suggestedCode.set(''),
    });
  }

  closeForm(): void {
    this.editing.set(false);
    this.editingStudent.set(null);
  }

  save(): void {
    const form = this.formComponent;
    if (!form || !this.formValid()) {
      return;
    }

    const request = form.toRequest();
    const existing = this.editingStudent();

    this.saving.set(true);
    this.serverErrors.set({});

    const call = existing
      ? this.students.update(existing.publicId, request)
      : this.students.create(request);

    call.subscribe({
      next: (student) => {
        this.saving.set(false);
        this.closeForm();
        this.toasts.success(`${student.fullName || student.studentCode} ${this.translations.translate(
          existing ? 'CI_STUDENTS_SAVED' : 'CI_STUDENTS_CREATED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        /* The server's own words: "already a student here under Aadhaar
           ending 1234" is the one message an administrator can act on. */
        if (error instanceof ApiRequestError && error.hasFieldErrors) {
          this.serverErrors.set({ ...error.fields });
        }
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  load(): void {
    this.state.set(loading());
    this.students.search({
      search: this.searchTerm,
      departmentPublicId: this.departmentFilter() || undefined,
      programPublicId: this.programFilter() || undefined,
      status: this.statusFilter() || undefined,
      size: 100,
    }).subscribe({
      next: (page) => {
        this.total = page.totalElements;
        this.state.set(loaded(page.content));
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  onSearch(term: string): void {
    this.searchTerm = term;
    this.load();
  }

  // ---- Filters ------------------------------------------------------------

  onDepartmentFilter(value: string): void {
    this.departmentFilter.set(value ?? '');
    /* A programme of the department just left behind would filter everything
       out and read as "no students", so it goes with it. */
    this.programFilter.set('');
    this.load();
  }

  onProgramFilter(value: string): void {
    this.programFilter.set(value ?? '');
    this.load();
  }

  onStatusFilter(value: string): void {
    this.statusFilter.set(value ?? '');
    this.load();
  }

  clearFilters(): void {
    this.departmentFilter.set('');
    this.programFilter.set('');
    this.statusFilter.set('');
    this.load();
  }

  /** The programmes of the chosen department, or all of them while none is chosen. */
  programFilterOptions(): SelectOption[] {
    const department = this.departmentFilter();
    return this.programs()
      .filter((program) => !department || program.departmentPublicId === department)
      .map((program) => ({ value: program.publicId, label: program.name }));
  }

  statusFilterOptions(): SelectOption[] {
    return ['ACTIVE', 'PROVISIONAL', 'ON_HOLD', 'SUSPENDED', 'DETAINED',
      'GRADUATED', 'TRANSFERRED', 'DROPPED_OUT', 'CANCELLED']
      .map((status) => ({
        value: status,
        label: this.translations.translate(`CI_STUDENT_STATUS_${status}`),
      }));
  }

  // ---- What a row offers --------------------------------------------------

  rowMenuItems(student: Student): RowMenuItem[] {
    const items: RowMenuItem[] = [
      { key: 'view', label: this.translations.translate('CI_ACTION_VIEW'), icon: 'eye-bold' },
      { key: 'edit', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
    ];

    /* Deactivating somebody who is already out, or reactivating somebody who
       is already here, are both offers that do nothing. */
    if (student.status === 'ACTIVE' || student.status === 'PROVISIONAL') {
      items.push({
        key: 'deactivate',
        label: this.translations.translate('CI_STUDENTS_DEACTIVATE'),
        icon: 'logout',
        danger: true,
      });
    } else {
      items.push({
        key: 'activate',
        label: this.translations.translate('CI_STUDENTS_ACTIVATE'),
        icon: 'check-circle-bold',
      });
    }
    return items;
  }

  onRowAction(action: string, student: Student): void {
    if (action === 'view') {
      this.openDetail(student);
    }
    if (action === 'edit') {
      this.openEdit(student);
    }
    if (action === 'deactivate') {
      this.changingStatus.set(student);
    }
    if (action === 'activate') {
      this.applyStatus(student, 'ACTIVE', this.translations.translate('CI_STUDENTS_REACTIVATED_REASON'));
    }
  }

  /** Their whole record, on its own page. */
  openDetail(student: Student): void {
    this.router.navigate(['/students/directory', student.publicId]);
  }

  openEdit(student: Student): void {
    this.editingStudent.set(student);
    this.serverErrors.set({});
    this.formValid.set(false);
    this.batches.set([]);

    if (student.programPublicId) {
      this.loadBatches(student.programPublicId);
    }
    this.editing.set(true);
  }

  // ---- Deactivating and reactivating --------------------------------------

  /** The states a student can be moved into when they stop attending. */
  deactivationOptions(): SelectOption[] {
    return ['ON_HOLD', 'SUSPENDED', 'DETAINED', 'DROPPED_OUT', 'TRANSFERRED', 'GRADUATED']
      .map((status) => ({
        value: status,
        label: this.translations.translate(`CI_STUDENT_STATUS_${status}`),
      }));
  }

  applyStatus(student: Student, status: StudentStatus, reason: string): void {
    this.saving.set(true);
    this.students.changeStatus(student.publicId, status, reason).subscribe({
      next: (updated) => {
        this.saving.set(false);
        this.changingStatus.set(null);
        this.toasts.success(`${updated.fullName || updated.studentCode} · ${this.translations
          .translate(`CI_STUDENT_STATUS_${updated.status}`)}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  get countLabel(): string {
    if (this.state().status !== 'loaded') {
      return '';
    }
    return this.total === 1
      ? this.translations.translate('CI_STUDENTS_COUNT_ONE')
      : `${this.total} ${this.translations.translate('CI_STUDENTS_COUNT_MANY')}`;
  }

  initialsOf(name: string): string {
    const parts = (name ?? '').trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) return '?';
    const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (parts[0][0] + last).toUpperCase();
  }

  /**
   * The label key for a status.
   *
   * Built from the value: the nine states come straight from the column's own
   * enum and every key is named after one, so a state added to the database
   * needs a label in campus-core rather than a branch here.
   */
  admissionTypeKeyFor(type: string): string {
    return `CI_ADMISSION_TYPE_${type}`;
  }

  statusKeyFor(status: StudentStatus): string {
    return `CI_STUDENT_STATUS_${status}`;
  }

  /**
   * The colour a status should read in.
   *
   * Mapped explicitly rather than derived, so adding a status to the backend
   * forces a decision here instead of silently defaulting to grey.
   */
  toneFor(status: StudentStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'GRADUATED': return 'info';
      case 'PROVISIONAL': return 'warning';
      case 'ON_HOLD': return 'warning';
      case 'DETAINED': return 'danger';
      case 'SUSPENDED': return 'danger';
      default: return 'neutral';
    }
  }
}
