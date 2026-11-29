import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Department, Program, ProgramRequest } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { DepartmentService } from '../departments/department.service';
import { ProgramFormComponent } from './program-form.component';
import { ProgramService } from './program.service';

/**
 * The programmes this institute runs: list, search, filter, open, edit, retire.
 *
 * <p>A programme is what a student is admitted to, which makes this page a
 * precondition for the student pages rather than a reference list. Until a
 * department has one, nobody can be admitted into that department.
 *
 * <p>The word is general on purpose. The same screen opens a B.Tech in an
 * engineering college, Class VIII in a school, a diploma in a polytechnic and
 * a six-month certificate course in a skills institute - the level and the
 * academic pattern are what differ, and both are fields rather than forks.
 */
@Component({
  selector: 'cmp-programs-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, ConfirmDialogComponent, DataTableComponent,
    FilterPopoverComponent, FormDialogComponent, IconComponent, ModalComponent,
    PageHeaderComponent, ProgramFormComponent, RowMenuComponent, SearchFieldComponent,
    SelectFieldComponent, StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_PROGRAMS_TITLE' | t"
      [description]="'CI_PROGRAMS_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" (click)="openCreate()">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_PROGRAMS_ADD' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="showing">{{ showingLabel() }}</span>
        <cmp-search-field [placeholder]="'CI_PROGRAMS_SEARCH' | t" (search)="onSearch($event)" />

        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="departmentFilter() !== '' || levelFilter() !== ''"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="program-department-filter"
              [label]="'CI_PROGRAM_FORM_DEPARTMENT' | t"
              [options]="departmentOptions()"
              [placeholder]="'CI_PROGRAMS_FILTER_ALL' | t"
              (selectionChange)="onDepartmentFilter($event)"
            />
            <cmp-select-field
              controlId="program-level-filter"
              [label]="'CI_PROGRAM_FORM_LEVEL' | t"
              [options]="levelFilterOptions()"
              [placeholder]="'CI_PROGRAMS_FILTER_ALL' | t"
              (selectionChange)="onLevelFilter($event)"
            />
          </cmp-filter-popover>
        </div>
      </div>

      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        rowKey="publicId"
        [emptyTitle]="'CI_PROGRAMS_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_PROGRAMS_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-program let-column="column">
          @switch (column.key) {
            @case ('name') {
              <div class="lines">
                <span class="line1">{{ program.name }}</span>
                <span class="line2">{{ program.code }}</span>
              </div>
            }
            @case ('department') {
              {{ program.departmentName || ('CI_PROGRAMS_NO_DEPARTMENT' | t) }}
            }
            @case ('level') {
              <div class="lines">
                <span class="line1">{{ levelKeyFor(program.level) | t }}</span>
                <span class="line2">{{ patternKeyFor(program.academicPattern) | t }}</span>
              </div>
            }
            @case ('duration') {
              {{ durationLabel(program) }}
            }
            @case ('intake') {
              {{ program.intakeCapacity ?? '—' }}
            }
            @case ('status') {
              <cmp-status-chip
                [label]="statusKeyFor(program.status) | t"
                [tone]="toneFor(program.status)"
              />
            }
            @case ('actions') {
              <cmp-row-menu
                [items]="rowMenuItems()"
                [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                (select)="onRowAction($event, program)"
              />
            }
            @default {
              {{ program[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (editing()) {
      <cmp-form-dialog
        icon="graduation-cap-bold"
        [title]="(editingProgram() ? 'CI_PROGRAMS_EDIT' : 'CI_PROGRAMS_ADD') | t"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editingProgram() ? 'CI_ACTION_SAVE' : 'CI_ACTION_CREATE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="save()"
        (cancel)="closeForm()"
      >
        <cmp-program-form
          [program]="editingProgram()"
          [departmentOptions]="departmentOptions()"
          [serverErrors]="serverErrors()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }

    @if (retiring(); as program) {
      <cmp-modal
        hideHeader
        centred
        [title]="'CI_PROGRAMS_RETIRE' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (dismiss)="retiring.set(null)"
      >
        <cmp-confirm-dialog
          [message]="'CI_PROGRAMS_RETIRE_CONFIRM' | t"
          [detail]="program.name"
          [confirmLabel]="'CI_PROGRAMS_RETIRE' | t"
          [cancelLabel]="'CI_ACTION_CANCEL' | t"
          [busy]="saving()"
          (confirm)="retire(program)"
          (cancel)="retiring.set(null)"
        />
      </cmp-modal>
    }
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); flex: 1; min-height: 0; }
    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4);
      border-bottom: 1px solid var(--cmp-border-subtle);
      flex-wrap: wrap;
    }
    .showing { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .tools { margin-left: auto; display: flex; align-items: center; gap: var(--cmp-s2); }
    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); }
  `],
})
export class ProgramsPage implements OnInit {

  private readonly programs = inject(ProgramService);
  private readonly departments = inject(DepartmentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  @ViewChild(ProgramFormComponent) private formComponent?: ProgramFormComponent;

  readonly state = signal<AsyncState<Program[]>>({ status: 'idle' });
  readonly total = signal(0);

  readonly search = signal('');
  readonly departmentFilter = signal('');
  readonly levelFilter = signal('');

  readonly departmentList = signal<Department[]>([]);

  readonly editing = signal(false);
  readonly editingProgram = signal<Program | null>(null);
  readonly formValid = signal(false);
  readonly saving = signal(false);
  readonly serverErrors = signal<Record<string, string>>({});
  readonly retiring = signal<Program | null>(null);

  readonly columns: TableColumn<Program>[] = [
    { header: 'CI_PROGRAMS_COL_NAME', key: 'name', width: 'minmax(200px, 1.6fr)' },
    { header: 'CI_PROGRAMS_COL_DEPARTMENT', key: 'department', width: 'minmax(160px, 1.2fr)' },
    { header: 'CI_PROGRAMS_COL_LEVEL', key: 'level', width: 'minmax(150px, 1fr)' },
    { header: 'CI_PROGRAMS_COL_DURATION', key: 'duration', width: '140px' },
    { header: 'CI_PROGRAMS_COL_INTAKE', key: 'intake', width: '100px', numeric: true },
    { header: 'CI_PROGRAMS_COL_STATUS', key: 'status', width: '130px' },
    { header: 'CI_PROGRAMS_COL_ACTIONS', key: 'actions', width: '72px' },
  ];

  ngOnInit(): void {
    this.loadDepartments();
    this.load();
  }

  // ---- Reading ------------------------------------------------------------

  load(): void {
    this.state.set(loading());
    this.programs.search({
      search: this.search() || undefined,
      departmentPublicId: this.departmentFilter() || undefined,
      level: this.levelFilter() || undefined,
      size: 100,
    }).subscribe({
      next: (page) => {
        this.total.set(page.totalElements);
        this.state.set(loaded(page.content));
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  /** The departments, for the filter and for the one choice on the form. */
  private loadDepartments(): void {
    this.departments.search({ status: 'ACTIVE', limit: 200 }).subscribe({
      next: (page) => this.departmentList.set(page.content),
      error: () => this.departmentList.set([]),
    });
  }

  departmentOptions(): SelectOption[] {
    return this.departmentList().map((department) => ({
      value: department.publicId,
      label: department.name,
    }));
  }

  levelFilterOptions(): SelectOption[] {
    return [
      'PRIMARY', 'SECONDARY', 'HIGHER_SECONDARY', 'DIPLOMA',
      'UNDERGRADUATE', 'POSTGRADUATE', 'DOCTORATE', 'CERTIFICATE',
    ].map((level) => ({
      value: level,
      label: this.translations.translate(`CI_PROGRAM_LEVEL_${level}`),
    }));
  }

  showingLabel(): string {
    const current = this.state();
    const shown = current.status === 'loaded' ? current.value.length : 0;
    const showing = this.translations.translate('CI_PROGRAMS_SHOWING');
    const of = this.translations.translate('CI_PROGRAMS_SHOWING_OF');
    return `${showing} ${shown} ${of} ${this.total()}`;
  }

  onSearch(term: string): void {
    this.search.set(term);
    this.load();
  }

  onDepartmentFilter(value: string): void {
    this.departmentFilter.set(value ?? '');
    this.load();
  }

  onLevelFilter(value: string): void {
    this.levelFilter.set(value ?? '');
    this.load();
  }

  clearFilters(): void {
    this.departmentFilter.set('');
    this.levelFilter.set('');
    this.load();
  }

  // ---- Writing ------------------------------------------------------------

  openCreate(): void {
    this.editingProgram.set(null);
    this.serverErrors.set({});
    this.formValid.set(false);
    this.editing.set(true);
  }

  openEdit(program: Program): void {
    this.editingProgram.set(program);
    this.serverErrors.set({});
    this.formValid.set(false);
    this.editing.set(true);
  }

  closeForm(): void {
    this.editing.set(false);
    this.editingProgram.set(null);
  }

  save(): void {
    const form = this.formComponent;
    if (!form || !this.formValid()) {
      return;
    }

    const request: ProgramRequest = form.toRequest();
    const existing = this.editingProgram();

    this.saving.set(true);
    this.serverErrors.set({});

    const call = existing
      ? this.programs.update(existing.publicId, request)
      : this.programs.create(request);

    call.subscribe({
      next: (program) => {
        this.saving.set(false);
        this.closeForm();
        this.toasts.success(
          `${program.name} ${this.translations.translate(existing ? 'CI_PROGRAMS_SAVED' : 'CI_PROGRAMS_CREATED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        /* The server's own words, against the field it named: a code another
           programme holds is something this form could not have known. */
        if (error instanceof ApiRequestError && error.hasFieldErrors) {
          this.serverErrors.set({ ...error.fields });
        }
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  retire(program: Program): void {
    this.saving.set(true);
    this.programs.retire(program.publicId).subscribe({
      next: () => {
        this.saving.set(false);
        this.retiring.set(null);
        this.toasts.success(
          `${program.name} ${this.translations.translate('CI_PROGRAMS_RETIRED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  // ---- The row menu -------------------------------------------------------

  rowMenuItems(): RowMenuItem[] {
    return [
      { key: 'edit', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
      { key: 'retire', label: this.translations.translate('CI_PROGRAMS_RETIRE'), icon: 'trash-bold', danger: true },
    ];
  }

  onRowAction(action: string, program: Program): void {
    if (action === 'edit') {
      this.openEdit(program);
    }
    if (action === 'retire') {
      this.retiring.set(program);
    }
  }

  // ---- Words --------------------------------------------------------------

  levelKeyFor(level: string): string {
    return `CI_PROGRAM_LEVEL_${level}`;
  }

  patternKeyFor(pattern: string): string {
    return `CI_PROGRAM_PATTERN_${pattern}`;
  }

  statusKeyFor(status: string): string {
    return `CI_PROGRAM_STATUS_${status}`;
  }

  toneFor(status: string): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'PHASING_OUT': return 'warning';
      default: return 'neutral';
    }
  }

  /** "4 years · 8 terms", which is how an institution describes a programme. */
  durationLabel(program: Program): string {
    if (program.durationYears === null) {
      return '—';
    }
    const years = `${program.durationYears} ${this.translations.translate('CI_PROGRAMS_YEARS')}`;
    if (program.termsPerYear === null) {
      return years;
    }
    const terms = Math.round(Number(program.durationYears) * program.termsPerYear);
    return `${years} · ${terms} ${this.translations.translate('CI_PROGRAMS_TERMS')}`;
  }
}
