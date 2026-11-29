import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  Department,
  LeavingStatus,
  Staff,
  StaffQualification,
  StaffRequest,
  StaffStatus,
} from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { DateFieldComponent } from '../../ui/date-field.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { PersonStatusChange, PersonStatusDialogComponent } from '../../ui/person-status-dialog.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { DepartmentService } from '../departments/department.service';
import { StaffFormComponent } from './staff-form.component';
import { StaffService } from './staff.service';

/**
 * The people this institute employs, with the whole life cycle on one screen:
 * list, search, filter, appoint, edit, relieve.
 *
 * Built to the same shape as the departments screen - that is the reference
 * every list in this product follows, and a person moving between the two
 * should not have to learn a second set of habits.
 *
 * Appointing somebody writes an employment here and a person in campus-core.
 * Where core could not be reached the row still appears, marked as having no
 * account, and the row menu offers to finish the link. Nothing is hidden: a
 * half-finished appointment is shown as one.
 */
@Component({
  selector: 'cmp-faculty-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, DataTableComponent, DateFieldComponent, FilterPopoverComponent,
    FormDialogComponent, IconComponent, ModalComponent, PageHeaderComponent,
    PersonStatusDialogComponent, ReactiveFormsModule, RowMenuComponent, SearchFieldComponent,
    SelectFieldComponent, StaffFormComponent, StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_FACULTY_TITLE' | t"
      [description]="'CI_FACULTY_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" [busy]="opening()" (click)="openCreate()">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_FACULTY_ADD' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="showing">{{ showingLabel }}</span>
        <cmp-search-field [placeholder]="'CI_FACULTY_SEARCH' | t" (search)="onSearch($event)" />

        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="!!statusFilter || !!categoryFilter"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="staff-status-filter"
              [label]="'CI_STAFF_FILTER_STATUS' | t"
              [options]="statusFilterOptions()"
              [placeholder]="'CI_FILTERS_ALL' | t"
              (selectionChange)="onStatusFilter($event)"
            />
            <cmp-select-field
              controlId="staff-category-filter"
              [label]="'CI_STAFF_FILTER_CATEGORY' | t"
              [options]="categoryFilterOptions()"
              [placeholder]="'CI_FILTERS_ALL' | t"
              (selectionChange)="onCategoryFilter($event)"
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
        [emptyTitle]="'CI_FACULTY_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_FACULTY_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-member let-column="column">
          @switch (column.key) {
            @case ('person') {
              <div class="lines">
                <span class="line1">{{ member.fullName || ('CI_STAFF_NO_NAME' | t) }}</span>
                <span class="line2">{{ member.employeeCode }}</span>
              </div>
            }
            @case ('post') {
              <div class="lines">
                <span class="line1">{{ member.designation || '—' }}</span>
                <span class="line2">{{ categoryKeyFor(member.staffCategory) | t }}</span>
              </div>
            }
            @case ('department') {
              {{ member.departmentName || ('CI_STAFF_NO_DEPARTMENT' | t) }}
            }
            @case ('contact') {
              @if (member.officialEmail || member.officialPhone) {
                <div class="lines">
                  <span class="line1">{{ member.officialEmail || '—' }}</span>
                  <span class="line2">{{ member.officialPhone || '' }}</span>
                </div>
              } @else {
                {{ 'CI_DEPARTMENTS_NO_CONTACT' | t }}
              }
            }
            @case ('status') {
              <div class="chips">
                <cmp-status-chip [label]="statusKeyFor(member.status) | t" [tone]="toneFor(member.status)" />
                @if (!member.identityLinked) {
                  <cmp-status-chip [label]="'CI_STAFF_NO_ACCOUNT' | t" tone="warning" />
                }
              </div>
            }
            @case ('actions') {
              <div class="row-actions">
                <cmp-row-menu
                  [items]="rowMenuItems(member)"
                  [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                  (select)="onRowAction($event, member)"
                />
              </div>
            }
            @default {
              {{ member[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (formOpen()) {
      <cmp-form-dialog
        [title]="(editing() ? 'CI_STAFF_FORM_EDIT_TITLE' : 'CI_STAFF_FORM_CREATE_TITLE') | t"
        icon="chalkboard-teacher-bold"
        [chips]="formChips()"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editing() ? 'CI_ACTION_SAVE' : 'CI_ACTION_CREATE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CLOSE' | t"
        (submit)="onSubmit()"
        (cancel)="closeForm()"
      >
        <cmp-staff-form
          #staffForm
          [member]="editing()"
          [qualifications]="editingQualifications()"
          [departments]="departments()"
          [serverErrors]="fieldErrors()"
          [generalError]="formError()"
          [generatingCode]="generatingCode()"
          (generateCode)="onGenerateCode()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }

    @if (relieving(); as member) {
      <cmp-person-status-dialog
        destructive
        askForDate
        [title]="'CI_STAFF_RELIEVE_TITLE' | t"
        [subject]="member.fullName || member.employeeCode"
        [explain]="'CI_STAFF_RELIEVE_EXPLAIN' | t"
        [statusOptions]="leavingOptions()"
        [statusLabel]="'CI_STAFF_RELIEVE_STATUS' | t"
        [dateLabel]="'CI_STAFF_RELIEVE_DATE' | t"
        [dateNote]="'CI_STAFF_RELIEVE_DATE_NOTE' | t"
        [confirmLabel]="'CI_STAFF_RELIEVE_CONFIRM' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [busy]="saving()"
        (confirm)="confirmRelieve(member, $event)"
        (cancel)="cancelRelieve()"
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
    .showing { font: var(--cmp-body); color: var(--cmp-text-secondary); white-space: nowrap; }
    .tools { display: flex; align-items: center; gap: var(--cmp-s2); margin-left: auto; }

    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }
    .chips { display: flex; align-items: center; gap: var(--cmp-s1); flex-wrap: wrap; }
    .row-actions { display: flex; justify-content: flex-end; }

    .relieve { display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .explain { margin: 0 0 var(--cmp-s2); font: var(--cmp-small); color: var(--cmp-text-secondary); }
  `],
})
export class FacultyPage implements OnInit {

  private readonly staff = inject(StaffService);
  private readonly departmentService = inject(DepartmentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);
  private readonly builder = inject(FormBuilder);

  readonly state = signal<AsyncState<Staff[]>>({ status: 'idle' });

  /** The departments somebody can be appointed to, for the form's dropdown. */
  readonly departments = signal<readonly Department[]>([]);

  /** Open with somebody to edit them, open with null to appoint somebody. */
  readonly formOpen = signal(false);
  readonly editing = signal<Staff | null>(null);

  /** The person whose employment is being ended. */
  readonly relieving = signal<Staff | null>(null);

  readonly saving = signal(false);

  /** Whether a record is being read before its form opens. */
  readonly opening = signal(false);

  /** The education history of the person being edited, for the form to fill in. */
  readonly editingQualifications = signal<readonly StaffQualification[]>([]);

  readonly generatingCode = signal(false);
  readonly formValid = signal(false);
  readonly fieldErrors = signal<Readonly<Record<string, string>>>({});
  readonly formError = signal('');

  /** The open form, so the page can read its value and reveal its errors. */
  @ViewChild('staffForm') private staffForm?: StaffFormComponent;

  /** How somebody left, and when. Small enough to live on the page. */

  private searchTerm = '';
  private total = 0;

  /** Not private: the template reads these to decide whether to offer Clear. */
  statusFilter = '';
  categoryFilter = '';

  readonly columns: TableColumn<Staff>[] = [
    { header: 'CI_FACULTY_COL_PERSON',     key: 'person',     width: 'minmax(200px, 1.5fr)' },
    { header: 'CI_FACULTY_COL_POST',       key: 'post',       width: 'minmax(170px, 1.2fr)' },
    { header: 'CI_FACULTY_COL_DEPARTMENT', key: 'department', width: 'minmax(150px, 1.1fr)' },
    { header: 'CI_FACULTY_COL_CONTACT',    key: 'contact',    width: 'minmax(180px, 1.3fr)' },
    { header: 'CI_FACULTY_COL_STATUS',     key: 'status',     width: '160px' },
    { header: 'CI_FACULTY_COL_ACTIONS',    key: 'actions',    width: '96px' },
  ];

  ngOnInit(): void {
    this.load();
    this.loadDepartments();
  }

  load(): void {
    this.state.set(loading());
    this.staff.search({
      search: this.searchTerm,
      status: this.statusFilter || undefined,
      staffCategory: this.categoryFilter || undefined,
    }).subscribe({
      next: (page) => {
        this.total = page.totalElements;
        this.state.set(loaded(page.content));
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  /**
   * The departments, for the form's dropdown.
   *
   * Read once when the screen opens rather than each time the form is
   * opened: the list changes rarely, and a dropdown that waits for a request
   * before it can be used is a dropdown people click twice.
   */
  private loadDepartments(): void {
    this.departmentService.search({ status: 'ACTIVE', limit: 200 }).subscribe({
      next: (page) => this.departments.set(page.content),
      error: () => this.departments.set([]),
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

  onCategoryFilter(category: string): void {
    this.categoryFilter = category;
    this.load();
  }

  clearFilters(): void {
    this.statusFilter = '';
    this.categoryFilter = '';
    this.load();
  }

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
   * Built per row: an appointment with no campus-core account behind it gets
   * an extra entry to finish the link, and one that already has an account
   * should not be offered it.
   */
  rowMenuItems(member: Staff): RowMenuItem[] {
    const items: RowMenuItem[] = [
      { key: 'view', label: this.translations.translate('CI_ACTION_VIEW'), icon: 'eye-bold' },
      { key: 'edit', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
    ];

    if (!member.identityLinked) {
      items.push({
        key: 'link',
        label: this.translations.translate('CI_STAFF_LINK_ACCOUNT'),
        icon: 'user-bold',
      });
    }

    if (member.identityLinked) {
      items.push({
        key: 'invite',
        label: this.translations.translate('CI_STAFF_INVITE'),
        icon: 'envelope',
      });
    }

    items.push({
      key: 'relieve',
      label: this.translations.translate('CI_STAFF_RELIEVE'),
      icon: 'logout',
    });
    return items;
  }

  onRowAction(key: string, member: Staff): void {
    switch (key) {
      case 'view': this.openDetail(member); break;
      case 'edit': this.openEdit(member); break;
      case 'link': this.linkIdentity(member); break;
      case 'invite': this.invite(member); break;
      case 'relieve': this.askToRelieve(member); break;
      default: break;
    }
  }

  /** Opens the person's own page, which a dialog could not hold or be linked to. */
  openDetail(member: Staff): void {
    this.router.navigate(['/faculty/directory', member.publicId]);
  }

  // ---- The form -----------------------------------------------------------

  openCreate(): void {
    this.clearFormErrors();
    this.editing.set(null);
    this.editingQualifications.set([]);
    this.formOpen.set(true);
  }

  /**
   * Opens the form on somebody, after reading their record in full.
   *
   * A list row carries the person's name but not their date of birth,
   * gender or private contact details: those come from campus-core and are
   * read per record, not per page. Opening the form on the row would show
   * those fields empty, which reads as "not recorded" when it means "not
   * fetched" - so the full record is read first and the form opens on that.
   */
  openEdit(member: Staff): void {
    this.clearFormErrors();
    this.opening.set(true);

    this.staff.findById(member.publicId).subscribe({
      next: (full) => {
        this.editing.set(full);
        // The education history lives on its own endpoint, and the form fills
        // its rows from it, so both are in hand before the dialog opens.
        this.staff.qualifications(member.publicId).subscribe({
          next: (rows) => this.openFormWith(rows),
          error: () => this.openFormWith([]),
        });
      },
      error: (error: unknown) => {
        this.opening.set(false);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  /** Opens the dialog once the record and its education history are both read. */
  private openFormWith(qualifications: readonly StaffQualification[]): void {
    this.opening.set(false);
    this.editingQualifications.set(qualifications);
    this.formOpen.set(true);
  }

  closeForm(): void {
    this.formOpen.set(false);
    this.editing.set(null);
    this.editingQualifications.set([]);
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
    const form = this.staffForm;
    if (!form) {
      return;
    }
    if (!this.formValid()) {
      form.revealErrors();
      return;
    }
    this.onSave(form.toRequest());
  }

  onSave(request: StaffRequest): void {
    const member = this.editing();
    this.saving.set(true);
    this.clearFormErrors();

    const call = member
      ? this.staff.update(member.publicId, request)
      : this.staff.create(request);

    call.subscribe({
      next: (saved) => this.afterSave(saved, member !== null),
      error: (error: unknown) => this.onSaveFailed(error),
    });
  }

  /**
   * Asks the server for an employee code this institute does not use.
   *
   * The code depends on the kind of post, so the category the form currently
   * shows is what is asked about - changing it and generating again gives a
   * code that matches.
   */
  onGenerateCode(): void {
    const form = this.staffForm;
    if (!form) {
      return;
    }

    this.generatingCode.set(true);
    this.staff.suggestCode(form.chosenCategory()).subscribe({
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

  /** The words under the dialog's title, saying who is being appointed or changed. */
  formChips(): string[] {
    const member = this.editing();
    return member
      ? [member.employeeCode, this.translations.translate(this.statusKeyFor(member.status))]
      : [this.translations.translate('CI_FACULTY_TITLE')];
  }

  // ---- Linking an account -------------------------------------------------

  /**
   * Finishes an appointment whose person never reached campus-core.
   *
   * Safe to press twice: the server upserts on this appointment's own id, so
   * a second attempt resolves the same person rather than making another.
   */
  linkIdentity(member: Staff): void {
    this.saving.set(true);
    this.staff.linkIdentity(member.publicId).subscribe({
      next: () => {
        this.saving.set(false);
        this.toasts.success(this.translations.translate('CI_STAFF_LINKED'));
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  /**
   * Asks campus-core to give somebody an account and email them a set-password link.
   *
   * <p>Both outcomes are said out loud. Where the platform has no email server
   * the account still exists and the invitation did not go - telling somebody
   * their colleague has been emailed when they have not is worse than saying
   * nothing.
   */
  invite(member: Staff): void {
    this.saving.set(true);
    this.staff.invite(member.publicId).subscribe({
      next: (invitation) => {
        this.saving.set(false);
        if (invitation.invitationSent) {
          this.toasts.success(this.translations.translate('CI_STAFF_INVITED'));
        } else {
          this.toasts.show(invitation.message || this.translations.translate('CI_STAFF_NOT_INVITED'), 'info');
        }
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.toasts.failure(this.messageOf(error));
      },
    });
  }

  // ---- Relieving ----------------------------------------------------------

  askToRelieve(member: Staff): void {
    /* The dialog holds its own fields now, and opens on the commonest
       answer. What comes back is what the service is sent. */
    this.relieving.set(member);
  }

  cancelRelieve(): void {
    this.relieving.set(null);
  }

  confirmRelieve(member: Staff, change: PersonStatusChange): void {
    this.saving.set(true);

    this.staff.relieve(member.publicId, {
      status: change.status as LeavingStatus,
      relievingDate: change.effectiveDate ?? new Date().toISOString().slice(0, 10),
    }).subscribe({
      next: (relieved) => {
        this.saving.set(false);
        this.relieving.set(null);
        this.toasts.success(`${relieved.fullName || relieved.employeeCode} ${this.translations
          .translate('CI_STAFF_RELIEVED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }
  // ---- Labels -------------------------------------------------------------

  /** "Showing 7 of 41", as core labels its grids. */
  get showingLabel(): string {
    const current = this.state();
    const shown = current.status === 'loaded' ? current.value.length : 0;
    const showing = this.translations.translate('CI_DEPARTMENTS_SHOWING');
    const of = this.translations.translate('CI_DEPARTMENTS_SHOWING_OF');
    return `${showing} ${shown} ${of} ${this.total}`;
  }

  statusFilterOptions(): SelectOption[] {
    return [
      { value: 'ACTIVE', label: this.translations.translate('CI_STAFF_STATUS_ACTIVE') },
      { value: 'ON_LEAVE', label: this.translations.translate('CI_STAFF_STATUS_ON_LEAVE') },
      { value: 'SUSPENDED', label: this.translations.translate('CI_STAFF_STATUS_SUSPENDED') },
      { value: 'RESIGNED', label: this.translations.translate('CI_STAFF_STATUS_RESIGNED') },
      { value: 'RETIRED', label: this.translations.translate('CI_STAFF_STATUS_RETIRED') },
      { value: 'TERMINATED', label: this.translations.translate('CI_STAFF_STATUS_TERMINATED') },
    ];
  }

  categoryFilterOptions(): SelectOption[] {
    return [
      { value: 'TEACHING', label: this.translations.translate('CI_STAFF_CATEGORY_TEACHING') },
      { value: 'NON_TEACHING', label: this.translations.translate('CI_STAFF_CATEGORY_NON_TEACHING') },
      { value: 'ADMINISTRATIVE', label: this.translations.translate('CI_STAFF_CATEGORY_ADMINISTRATIVE') },
      { value: 'SUPPORT', label: this.translations.translate('CI_STAFF_CATEGORY_SUPPORT') },
    ];
  }

  /** The three statuses the relieve dialog offers. */
  leavingOptions(): SelectOption[] {
    return [
      { value: 'RESIGNED', label: this.translations.translate('CI_STAFF_STATUS_RESIGNED') },
      { value: 'RETIRED', label: this.translations.translate('CI_STAFF_STATUS_RETIRED') },
      { value: 'TERMINATED', label: this.translations.translate('CI_STAFF_STATUS_TERMINATED') },
    ];
  }

  statusKeyFor(status: StaffStatus): string {
    switch (status) {
      case 'ACTIVE': return 'CI_STAFF_STATUS_ACTIVE';
      case 'ON_LEAVE': return 'CI_STAFF_STATUS_ON_LEAVE';
      case 'SUSPENDED': return 'CI_STAFF_STATUS_SUSPENDED';
      case 'RESIGNED': return 'CI_STAFF_STATUS_RESIGNED';
      case 'RETIRED': return 'CI_STAFF_STATUS_RETIRED';
      case 'TERMINATED': return 'CI_STAFF_STATUS_TERMINATED';
      default: return status;
    }
  }

  categoryKeyFor(category: string): string {
    switch (category) {
      case 'TEACHING': return 'CI_STAFF_CATEGORY_TEACHING';
      case 'NON_TEACHING': return 'CI_STAFF_CATEGORY_NON_TEACHING';
      case 'ADMINISTRATIVE': return 'CI_STAFF_CATEGORY_ADMINISTRATIVE';
      case 'SUPPORT': return 'CI_STAFF_CATEGORY_SUPPORT';
      default: return category;
    }
  }

  toneFor(status: StaffStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'ON_LEAVE': return 'info';
      case 'SUSPENDED': return 'warning';
      case 'TERMINATED': return 'danger';
      default: return 'neutral';
    }
  }

  // ---- Internals ----------------------------------------------------------

  /**
   * Closes the form and says what happened.
   *
   * An appointment whose person never reached campus-core is reported as
   * such rather than as a plain success: the row exists, the account does
   * not, and the person who just filled the form is the one who should know.
   */
  private afterSave(saved: Staff, wasEdit: boolean): void {
    this.saving.set(false);
    this.formOpen.set(false);
    this.editing.set(null);

    if (!saved.identityLinked) {
      this.toasts.show(this.translations.translate('CI_STAFF_SAVED_UNLINKED'), 'info');
    } else {
      this.toasts.success(this.translations.translate(wasEdit ? 'CI_STAFF_SAVED' : 'CI_STAFF_CREATED'));
    }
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
