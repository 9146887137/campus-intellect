import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { ApiRequestError } from '../../core/api/api-request.error';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Department, DepartmentRequest, DepartmentStatus } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { IconComponent } from '../../ui/icon.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { ModalComponent } from '../../ui/modal.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { DepartmentAiService } from './department-ai.service';
import { DepartmentFormComponent } from './department-form.component';
import { DepartmentService } from './department.service';

/**
 * The departments this institute is organised into, with the whole life cycle
 * on one screen: list, search, filter, add, edit and retire.
 *
 * The page holds the state and the service calls; the table, the form and the
 * dialog are told what to show. That is what keeps this file about what
 * happens rather than about how it looks.
 *
 * Nothing is invented. Every row, and the parent name on it, comes from
 * campus-management; when the list is empty the page says so rather than
 * showing sample departments.
 */
@Component({
  selector: 'cmp-departments-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, ConfirmDialogComponent, DataTableComponent,
    DepartmentFormComponent, FilterPopoverComponent, FormDialogComponent, IconComponent, ModalComponent,
    PageHeaderComponent, RowMenuComponent, SearchFieldComponent, SelectFieldComponent,
    StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_DEPARTMENTS_TITLE' | t"
      [description]="'CI_DEPARTMENTS_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" (click)="openCreate()">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_DEPARTMENTS_ADD' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="showing">{{ showingLabel }}</span>
        <cmp-search-field [placeholder]="'CI_DEPARTMENTS_SEARCH' | t" (search)="onSearch($event)" />

        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="!!statusFilter"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="dept-status-filter"
              [label]="'CI_DEPARTMENTS_FILTER_STATUS' | t"
              [options]="statusFilterOptions()"
              [placeholder]="'CI_DEPARTMENTS_FILTER_ALL' | t"
              (selectionChange)="onStatusFilter($event)"
            />
          </cmp-filter-popover>
          <cmp-row-menu
            [items]="gridMenuItems()"
            [triggerLabel]="'CI_ACTION_GRID_MENU' | t"
            (select)="onGridAction($event)"
          />
        </div>
      </div>

      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        rowKey="publicId"
        [emptyTitle]="'CI_DEPARTMENTS_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_DEPARTMENTS_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-department let-column="column">
          @switch (column.key) {
            @case ('name') {
              <div class="lines">
                <span class="line1">{{ department.name }}</span>
                <span class="line2">{{ department.code }}</span>
              </div>
            }
            @case ('parent') {
              {{ department.parentDepartmentName || ('CI_DEPARTMENTS_NO_PARENT' | t) }}
            }
            @case ('contact') {
              @if (department.email || department.phone) {
                <div class="lines">
                  <span class="line1">{{ department.email || '—' }}</span>
                  <span class="line2">{{ department.phone || '' }}</span>
                </div>
              } @else {
                {{ 'CI_DEPARTMENTS_NO_CONTACT' | t }}
              }
            }
            @case ('status') {
              <cmp-status-chip [label]="statusKeyFor(department.status) | t" [tone]="toneFor(department.status)" />
            }
            @case ('actions') {
              <div class="row-actions">
                <cmp-row-menu
                  [items]="rowMenuItems()"
                  [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                  (select)="onRowAction($event, department)"
                />
              </div>
            }
            @default {
              {{ department[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (formOpen()) {
      <cmp-form-dialog
        [title]="(editing() ? 'CI_DEPT_FORM_EDIT_TITLE' : 'CI_DEPT_FORM_CREATE_TITLE') | t"
        icon="buildings-bold"
        [chips]="formChips()"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editing() ? 'CI_ACTION_SAVE' : 'CI_ACTION_CREATE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CLOSE' | t"
        (submit)="onSubmit()"
        (cancel)="closeForm()"
      >
        <cmp-department-form
          #departmentForm
          [department]="editing()"
          [candidateParents]="candidateParents()"
          [serverErrors]="fieldErrors()"
          [generalError]="formError()"
          [suggesting]="suggesting()"
          [generatingCode]="generatingCode()"
          (generateCode)="onGenerateCode()"
          (suggest)="onSuggestDescription()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }

    @if (viewing(); as department) {
      <cmp-modal
        [title]="department.name"
        [subtitle]="department.code"
        [closeLabel]="'CI_ACTION_CLOSE' | t"
        (dismiss)="closeView()"
      >
        <dl class="details">
          <dt>{{ 'CI_DEPT_FORM_PARENT' | t }}</dt>
          <dd>{{ department.parentDepartmentName || ('CI_DEPARTMENTS_NO_PARENT' | t) }}</dd>

          <dt>{{ 'CI_DEPT_FORM_STATUS' | t }}</dt>
          <dd><cmp-status-chip [label]="statusKeyFor(department.status) | t" [tone]="toneFor(department.status)" /></dd>

          <dt>{{ 'CI_DEPT_FORM_EMAIL' | t }}</dt>
          <dd>{{ department.email || '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_PHONE' | t }}</dt>
          <dd>{{ department.phone || '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_YEAR' | t }}</dt>
          <dd>{{ department.establishedYear ?? '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_DESCRIPTION' | t }}</dt>
          <dd>{{ department.description || '—' }}</dd>
        </dl>

        <div modalFooter>
          <cmp-button variant="secondary" (click)="closeView()">{{ 'CI_ACTION_CLOSE' | t }}</cmp-button>
          <cmp-button variant="primary" (click)="editFromView(department)">{{ 'CI_ACTION_EDIT' | t }}</cmp-button>
        </div>
      </cmp-modal>
    }

    @if (retiring(); as department) {
      <cmp-confirm-dialog
        [message]="'CI_DEPT_DELETE_TITLE' | t"
        [detail]="retireDetail(department)"
        [confirmLabel]="'CI_DEPT_DELETE_CONFIRM' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [busy]="saving()"
        (confirm)="confirmRetire(department)"
        (cancel)="cancelRetire()"
      />
    }
  `,
  styles: [`
    /* The page is a column: header at the top, grid taking everything left
       down to the bottom of the window, as core's own lists do. */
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
      padding: var(--cmp-s4) var(--cmp-s5);
    }
    /* The count sits first, as it does on core's own grids: it answers "how
       much am I looking at" before the eye reaches the rows. */
    .showing { font: var(--cmp-body); color: var(--cmp-text-secondary); white-space: nowrap; }
    .tools { display: flex; align-items: center; gap: var(--cmp-s2); margin-left: auto; }

    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }
    .row-actions { display: flex; justify-content: flex-end; }
    /* Label and value in two columns, so the eye travels down one edge. */
    .details {
      display: grid;
      grid-template-columns: 120px 1fr;
      gap: var(--cmp-s2) var(--cmp-s4);
      margin: 0;
      align-items: baseline;
    }
    .details dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }

  `],
})
export class DepartmentsPage implements OnInit {

  private readonly departments = inject(DepartmentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);
  private readonly assistant = inject(DepartmentAiService);

  readonly state = signal<AsyncState<Department[]>>({ status: 'idle' });

  /** Open with a department to edit it, open with null to create one. */
  readonly formOpen = signal(false);
  readonly editing = signal<Department | null>(null);

  /** The department being looked at, read-only. */
  readonly viewing = signal<Department | null>(null);

  /** The department awaiting confirmation of its retirement. */
  readonly retiring = signal<Department | null>(null);

  readonly saving = signal(false);

  /** Whether a suggestion is on its way from the assistant. */
  readonly suggesting = signal(false);

  /** Whether a code is being generated. */
  readonly generatingCode = signal(false);

  /** Whether the form can be saved. */
  readonly formValid = signal(false);

  /** The open form, so the page can read its value and reveal its errors. */
  @ViewChild('departmentForm') private departmentForm?: DepartmentFormComponent;

  /** Whether the filter row under the toolbar is showing. */
  readonly filtersOpen = signal(false);
  readonly fieldErrors = signal<Readonly<Record<string, string>>>({});
  readonly formError = signal('');

  private searchTerm = '';

  /**
   * The status being filtered on, or empty for all.
   *
   * Not private: the template reads it to decide whether to offer Clear, and
   * a second signal mirroring it would be one more thing to keep in step.
   */
  statusFilter = '';
  private total = 0;

  readonly columns: TableColumn<Department>[] = [
    { header: 'CI_DEPARTMENTS_COL_DEPARTMENT',  key: 'name',    width: 'minmax(200px, 1.5fr)' },
    { header: 'CI_DEPARTMENTS_COL_PARENT',      key: 'parent',  width: 'minmax(160px, 1.2fr)' },
    { header: 'CI_DEPARTMENTS_COL_CONTACT',     key: 'contact', width: 'minmax(180px, 1.3fr)' },
    { header: 'CI_DEPARTMENTS_COL_ESTABLISHED', key: 'year',    field: 'establishedYear', width: '120px', numeric: true },
    { header: 'CI_DEPARTMENTS_COL_STATUS',      key: 'status',  width: '120px' },
    { header: 'CI_DEPARTMENTS_COL_ACTIONS',     key: 'actions', width: '96px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.departments.search({ search: this.searchTerm, status: this.statusFilter || undefined }).subscribe({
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

  onStatusFilter(status: string): void {
    this.statusFilter = status;
    this.load();
  }

  clearFilters(): void {
    this.statusFilter = '';
    this.load();
  }

  /** What the grid's own menu offers, as against a single row's. */
  gridMenuItems(): RowMenuItem[] {
    return [
      { key: 'refresh', label: this.translations.translate('CI_ACTION_REFRESH'), icon: 'refresh' },
    ];
  }

  onGridAction(key: string): void {
    if (key === 'refresh') {
      this.load();
    }
  }

  // ---- The row menu -------------------------------------------------------

  /**
   * What the three dots offer.
   *
   * Built per render rather than held as a field, because the labels come
   * from campus-core and are not in hand when the page is constructed.
   */
  rowMenuItems(): RowMenuItem[] {
    return [
      { key: 'view', label: this.translations.translate('CI_ACTION_VIEW'), icon: 'eye-bold' },
      { key: 'edit', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
      { key: 'retire', label: this.translations.translate('CI_ACTION_DELETE'), icon: 'trash-bold' },
    ];
  }

  onRowAction(key: string, department: Department): void {
    switch (key) {
      case 'view': this.openDetail(department); break;
      case 'edit': this.openEdit(department); break;
      case 'retire': this.askToRetire(department); break;
      default: break;
    }
  }

  /**
   * Opens the department's own page.
   *
   * A page rather than the panel this used to open: a department has staff,
   * programmes, courses, students and figures behind it, and none of that fits
   * in a dialog - nor can a dialog be linked to.
   */
  openDetail(department: Department): void {
    this.router.navigate(['/institution/departments', department.publicId]);
  }

  closeView(): void {
    this.viewing.set(null);
  }

  /** Straight from looking at a department to changing it, without going back. */
  editFromView(department: Department): void {
    this.viewing.set(null);
    this.openEdit(department);
  }

  // ---- The form -----------------------------------------------------------

  openCreate(): void {
    this.clearFormErrors();
    this.editing.set(null);
    this.formOpen.set(true);
  }

  openEdit(department: Department): void {
    this.clearFormErrors();
    this.editing.set(department);
    this.formOpen.set(true);
  }

  closeForm(): void {
    this.formOpen.set(false);
    this.editing.set(null);
    this.clearFormErrors();
  }

  /**
   * Saves what the form holds.
   *
   * The buttons are the dialog's, not the form's, so the page asks the form
   * for its value when the save is pressed. A form that is not valid is not
   * sent; its errors are revealed instead, which is what the person needs.
   */
  onSubmit(): void {
    const form = this.departmentForm;
    if (!form) {
      return;
    }
    if (!this.formValid()) {
      form.revealErrors();
      return;
    }
    this.onSave(form.toRequest());
  }

  /**
   * Asks the assistant for a description and drops it into the form.
   *
   * What is sent is what the form currently holds, not what was saved - so
   * this works while a department is being created, and describes the name
   * somebody has just typed rather than the one they are replacing.
   *
   * A failure is said out loud and nothing else happens: the suggestion is an
   * extra, the form is untouched, and the department saves the same way
   * without it.
   */
  onSuggestDescription(): void {
    const form = this.departmentForm;
    if (!form || !form.canSuggest()) {
      return;
    }

    this.suggesting.set(true);
    this.assistant.describe(form.toDraft()).subscribe({
      next: (suggestion) => {
        this.suggesting.set(false);
        form.applySuggestion(suggestion.suggestion);
        this.toasts.success(this.translations.translate('CI_AI_SUGGESTED'));
      },
      error: (error: unknown) => {
        this.suggesting.set(false);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  /**
   * Asks the server for a code this institute does not use, and fills it in.
   *
   * The server builds it from the institution and the name and checks it is
   * free; the form only has to show it. Nothing is reserved, so a code that
   * was taken in the meantime is caught by the duplicate check on save.
   */
  onGenerateCode(): void {
    const form = this.departmentForm;
    if (!form || !form.canSuggest()) {
      return;
    }

    this.generatingCode.set(true);
    this.departments.suggestCode(String(form.toDraft().name)).subscribe({
      next: (suggestion) => {
        this.generatingCode.set(false);
        form.applyCode(suggestion.code);
      },
      error: (error: unknown) => {
        this.generatingCode.set(false);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  /** The words under the dialog's title, saying what is being made. */
  formChips(): string[] {
    const department = this.editing();
    return department
      ? [department.code, this.translations.translate(this.statusKeyFor(department.status))]
      : [this.translations.translate('CI_DEPARTMENTS_TITLE')];
  }

  onSave(request: DepartmentRequest): void {
    const department = this.editing();
    this.saving.set(true);
    this.clearFormErrors();

    const call = department
      ? this.departments.update(department.publicId, request)
      : this.departments.create(request);

    call.subscribe({
      next: () => this.afterSave(department !== null),
      error: (error: unknown) => this.onSaveFailed(error),
    });
  }

  /** Departments that could be the parent of the one being edited. */
  candidateParents(): readonly Department[] {
    const current = this.state();
    if (current.status !== 'loaded') {
      return [];
    }
    const self = this.editing();
    // A department cannot be its own parent, so it is left out of the list
    // rather than offered and then refused by the server.
    return self ? current.value.filter((row) => row.publicId !== self.publicId) : current.value;
  }

  // ---- Retiring -----------------------------------------------------------

  askToRetire(department: Department): void {
    this.retiring.set(department);
  }

  cancelRetire(): void {
    this.retiring.set(null);
  }

  confirmRetire(department: Department): void {
    this.saving.set(true);
    this.departments.deleteById(department.publicId).subscribe({
      next: () => {
        this.saving.set(false);
        this.retiring.set(null);
        this.toasts.success(this.translations.translate('CI_DEPT_RETIRED'));
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.retiring.set(null);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  /** The consequence, with the department named so nobody retires the wrong one. */
  retireDetail(department: Department): string {
    return `${department.name}. ${this.translations.translate('CI_DEPT_DELETE_DETAIL')}`;
  }

  // ---- Labels -------------------------------------------------------------

  /**
   * "Showing 7 of 41", as core labels its grids.
   *
   * Two numbers rather than one: the first is what is on the screen, the
   * second is what the filters matched, and a list that shows a page of a
   * larger set should say so.
   */
  get showingLabel(): string {
    const current = this.state();
    const shown = current.status === 'loaded' ? current.value.length : 0;
    const showing = this.translations.translate('CI_DEPARTMENTS_SHOWING');
    const of = this.translations.translate('CI_DEPARTMENTS_SHOWING_OF');
    return `${showing} ${shown} ${of} ${this.total}`;
  }

  statusFilterOptions(): SelectOption[] {
    return [
      { value: 'ACTIVE', label: this.translations.translate('CI_STATUS_ACTIVE') },
      { value: 'INACTIVE', label: this.translations.translate('CI_STATUS_INACTIVE') },
      { value: 'MERGED', label: this.translations.translate('CI_STATUS_MERGED') },
    ];
  }

  /** The label key for a status. */
  statusKeyFor(status: DepartmentStatus): string {
    switch (status) {
      case 'ACTIVE': return 'CI_STATUS_ACTIVE';
      case 'INACTIVE': return 'CI_STATUS_INACTIVE';
      case 'MERGED': return 'CI_STATUS_MERGED';
      default: return status;
    }
  }

  toneFor(status: DepartmentStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'MERGED': return 'info';
      case 'INACTIVE': return 'neutral';
      default: return 'neutral';
    }
  }

  // ---- Internals ----------------------------------------------------------

  private afterSave(wasEdit: boolean): void {
    this.saving.set(false);
    this.formOpen.set(false);
    this.editing.set(null);
    this.toasts.success(this.translations.translate(wasEdit ? 'CI_DEPT_SAVED' : 'CI_DEPT_CREATED'));
    this.load();
  }

  /**
   * Shows a rejected save where it belongs.
   *
   * Field-level messages go on the fields; anything else goes above the
   * buttons. The dialog stays open either way - closing it would throw away
   * what the person typed.
   */
  private onSaveFailed(error: unknown): void {
    this.saving.set(false);

    if (error instanceof ApiRequestError && error.hasFieldErrors) {
      this.fieldErrors.set(error.fields);
      this.formError.set('');
      return;
    }
    this.formError.set(this.messageOf(error));
  }

  private clearFormErrors(): void {
    this.fieldErrors.set({});
    this.formError.set('');
  }

  private messageOf(error: unknown): string {
    return error instanceof Error && error.message
      ? error.message
      : this.translations.translate('CI_STATE_FAILED');
  }
}
