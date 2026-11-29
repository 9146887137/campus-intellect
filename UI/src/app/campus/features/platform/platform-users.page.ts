import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { DepartmentService } from '../departments/department.service';
import { CoreAdminService, CoreRole, CoreUser } from './core-admin.service';
import { RoleEdit, RoleEditorComponent } from './role-editor.component';

/**
 * Everyone who can sign in, and what each of them may do.
 *
 * <p>Read from campus-core, which is where a person exists once for the whole
 * platform. A teacher appointed in this institute and a student admitted to
 * it are the same kind of record here, differing only in the roles they hold -
 * which is why this screen lists roles beside names rather than keeping them
 * on a second page.
 *
 * <p>Roles are also granted, changed and revoked here, because a role is the
 * whole of what core calls a permission: there is no separate permission
 * table, and what a person sees in every application follows from the role,
 * the institute it is held at and its status. Separating "see who is here"
 * from "decide what they may do" would put the two halves of one job on two
 * screens.
 */
@Component({
  selector: 'cmp-platform-users-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, ConfirmDialogComponent, DataTableComponent, DatePipe,
    FilterPopoverComponent, IconComponent, ModalComponent, PageHeaderComponent,
    ReactiveFormsModule, RoleEditorComponent, SearchFieldComponent, SelectFieldComponent,
    StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_PEOPLE_TITLE' | t"
      [description]="'CI_PEOPLE_DESCRIPTION' | t"
    >
      <cmp-button variant="secondary" size="sm" (click)="load()">
        <cmp-icon name="refresh" [size]="15" />
        {{ 'CI_ACTION_REFRESH' | t }}
      </cmp-button>
    </cmp-page-header>

    <div class="tallies">
      @for (tally of tallies(); track tally.role) {
        <button
          type="button"
          class="tally"
          [class.on]="roleFilter() === tally.role"
          (click)="toggleRole(tally.role)"
        >
          <span class="n">{{ tally.count }}</span>
          <span class="l">{{ tally.label }}</span>
        </button>
      }
    </div>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="count">{{ countLabel() }}</span>
        <cmp-search-field [placeholder]="'CI_PEOPLE_SEARCH' | t" (search)="onSearch($event)" />
        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="roleFilter() !== '' || statusFilter() !== ''"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="people-role"
              [label]="'CI_PEOPLE_COL_ROLES' | t"
              [options]="roleOptions()"
              [formControl]="roleControl"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onRole($event)"
            />
            <cmp-select-field
              controlId="people-status"
              [label]="'CI_PEOPLE_COL_STATUS' | t"
              [options]="statusOptions()"
              [formControl]="statusControl"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onStatus($event)"
            />
          </cmp-filter-popover>
        </div>
      </div>

      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        rowClickable
        (rowActivate)="open($event)"
        [emptyTitle]="'CI_PEOPLE_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_PEOPLE_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-person let-column="column">
          @switch (column.key) {
            @case ('person') {
              <div class="identity">
                <span class="avatar" [attr.data-role]="leadRoleOf(person)">
                  {{ initialsOf(person) }}
                </span>
                <div class="lines">
                  <span class="line1">{{ person.fullName || nameOf(person) }}</span>
                  <span class="line2">
                    {{ person.contactDetails?.email || ('CI_PEOPLE_NO_EMAIL' | t) }}
                  </span>
                </div>
              </div>
            }
            @case ('roles') {
              @if (person.institutionRoles?.length) {
                <div class="roles">
                  @for (role of person.institutionRoles; track role.institutionRoleId) {
                    <span class="role" [attr.data-role]="role.role" [title]="whereOf(role)">
                      {{ role.role }}
                      @if (role.primaryRole) { <i class="dot"></i> }
                    </span>
                  }
                </div>
              } @else {
                <span class="muted">{{ 'CI_PEOPLE_NO_ROLE' | t }}</span>
              }
            }
            @case ('where') {
              <span class="where">{{ whereSummaryOf(person) }}</span>
            }
            @case ('signin') {
              <span class="signin" [class.off]="!person.keycloakId">
                <cmp-icon [name]="person.keycloakId ? 'sign-in-bold' : 'lock-bold'" [size]="14" />
                {{ (person.keycloakId ? 'CI_PEOPLE_HAS_SIGNIN' : 'CI_PEOPLE_NO_SIGNIN') | t }}
              </span>
            }
            @case ('status') {
              <cmp-status-chip [label]="person.status || '—'" [tone]="toneFor(person.status)" />
            }
            @default { {{ person[column.field] ?? '—' }} }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (viewing(); as person) {
      <cmp-modal
        size="lg"
        [title]="person.fullName || nameOf(person)"
        [subtitle]="person.contactDetails?.email || ('CI_PEOPLE_NO_EMAIL' | t)"
        [closeLabel]="'CI_ACTION_CLOSE' | t"
        (dismiss)="close()"
      >
        <div class="sheet">
          <section class="who">
            <span class="face" [attr.data-role]="leadRoleOf(person)">{{ initialsOf(person) }}</span>
            <cmp-status-chip [label]="person.status || '—'" [tone]="toneFor(person.status)" />

            <dl class="details">
              <dt>{{ 'CI_STUDENT_FORM_PHONE' | t }}</dt>
              <dd>{{ person.contactDetails?.mobileNumber || '—' }}</dd>
              <dt>{{ 'CI_APPLICATION_DOB' | t }}</dt>
              <dd>{{ person.dateOfBirth ? (person.dateOfBirth | date: 'mediumDate') : '—' }}</dd>
              <dt>{{ 'CI_PEOPLE_SIGNIN' | t }}</dt>
              <dd>{{ (person.keycloakId ? 'CI_PEOPLE_HAS_SIGNIN' : 'CI_PEOPLE_NO_SIGNIN') | t }}</dd>
              <dt>{{ 'CI_PEOPLE_COL_FROM' | t }}</dt>
              <dd>{{ person.sourceSystem || '—' }}</dd>
              <dt>{{ 'CI_PEOPLE_SINCE' | t }}</dt>
              <dd>{{ person.createdDate ? (person.createdDate | date: 'mediumDate') : '—' }}</dd>
            </dl>

            <p class="note">
              <cmp-icon name="info" [size]="14" />
              {{ 'CI_PEOPLE_HELD_IN_CORE' | t }}
            </p>
          </section>

          <section class="perms">
            <header>
              <div>
                <h4>{{ 'CI_ROLE_SECTION_TITLE' | t }}</h4>
                <p>{{ 'CI_ROLE_SECTION_HINT' | t }}</p>
              </div>
              <cmp-button variant="primary" size="sm" (click)="grant()">
                <cmp-icon name="plus" [size]="15" />
                {{ 'CI_ROLE_GRANT' | t }}
              </cmp-button>
            </header>

            @if (roles().length) {
              <ul class="role-list">
                @for (role of roles(); track role.institutionRoleId) {
                  <li>
                    <span class="badge" [attr.data-role]="role.role">
                      <cmp-icon [name]="iconFor(role.role)" [size]="16" />
                    </span>

                    <div class="what">
                      <b>
                        {{ role.role }}
                        @if (role.designation) { <em>· {{ role.designation }}</em> }
                        @if (role.primaryRole) {
                          <span class="primary-tag">{{ 'CI_ROLES_PRIMARY' | t }}</span>
                        }
                      </b>
                      <span>{{ whereOf(role) }}</span>
                      @if (role.roleCode || role.appointmentDate) {
                        <small>
                          @if (role.roleCode) { {{ role.roleCode }} }
                          @if (role.roleCode && role.appointmentDate) { · }
                          @if (role.appointmentDate) {
                            {{ 'CI_ROLES_COL_SINCE' | t }} {{ role.appointmentDate | date: 'mediumDate' }}
                          }
                        </small>
                      }
                    </div>

                    <cmp-status-chip
                      [label]="role.roleStatus || '—'"
                      [tone]="toneFor(role.roleStatus)"
                    />

                    <div class="acts">
                      <cmp-button
                        variant="ghost" size="sm" iconOnly
                        [ariaLabel]="'CI_ROLE_EDIT_TITLE' | t"
                        (click)="edit(role)"
                      >
                        <cmp-icon name="pencil-bold" [size]="15" />
                      </cmp-button>
                      <cmp-button
                        variant="ghost" size="sm" iconOnly
                        [ariaLabel]="'CI_ROLE_REVOKE' | t"
                        (click)="askRevoke(role)"
                      >
                        <cmp-icon name="trash-bold" [size]="15" />
                      </cmp-button>
                    </div>
                  </li>
                }
              </ul>
            } @else {
              <div class="none">
                <cmp-icon name="shield" [size]="22" />
                <b>{{ 'CI_ROLE_NONE_TITLE' | t }}</b>
                <p>{{ 'CI_ROLE_NONE_MESSAGE' | t }}</p>
              </div>
            }
          </section>
        </div>

        <div modalFooter class="footer">
          <cmp-button variant="secondary" (click)="close()">{{ 'CI_ACTION_CLOSE' | t }}</cmp-button>
        </div>
      </cmp-modal>
    }

    @if (editor(); as context) {
      <cmp-role-editor
        [person]="context.person"
        [role]="context.role"
        [instituteOptions]="instituteOptions()"
        [departmentOptions]="departmentOptions()"
        [busy]="saving()"
        [error]="editorError()"
        (saved)="persist($event)"
        (cancelled)="editor.set(null)"
      />
    }

    @if (revoking(); as role) {
      <cmp-confirm-dialog
        [message]="revokeMessage(role)"
        [detail]="'CI_ROLE_REVOKE_DETAIL' | t"
        [confirmLabel]="'CI_ROLE_REVOKE' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [busy]="saving()"
        tone="danger"
        (confirm)="revoke(role)"
        (cancel)="revoking.set(null)"
      />
    }
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s4); flex: 1; min-height: 0; }
    cmp-card { flex: 1; min-height: 0; }

    /* A tally strip rather than a second filter control: the counts are the
       answer to "who is here" on their own, and clicking one is faster than
       opening a popover to ask the same question. */
    .tallies { display: flex; flex-wrap: wrap; gap: var(--cmp-s3); }
    .tally {
      flex: 1 1 120px; min-width: 110px; text-align: left; cursor: pointer;
      display: flex; flex-direction: column; gap: 2px;
      padding: var(--cmp-s3); border-radius: var(--cmp-r-md);
      border: 1px solid var(--cmp-border-subtle); background: var(--cmp-surface);
      transition: border-color .15s, background .15s;
    }
    .tally:hover { border-color: var(--primaryColor300); background: var(--primaryColor50); }
    .tally.on { border-color: var(--primaryColor500); background: var(--primaryColor50); }
    .tally .n { font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .tally.on .n { color: var(--primaryColor700); }
    .tally .l { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4); border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .toolbar .count { font: var(--cmp-small); color: var(--cmp-text-secondary); white-space: nowrap; }
    .toolbar cmp-search-field { flex: 1; max-width: 340px; }
    .tools { margin-left: auto; }

    .identity { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .avatar, .face, .badge {
      display: grid; place-items: center; flex: none; border-radius: 50%;
      background: var(--primaryColor50); color: var(--primaryColor700);
      border: 1px solid var(--primaryColor100);
    }
    .avatar { width: 32px; height: 32px; font: var(--cmp-caption); font-weight: 600; }
    .avatar[data-role="STUDENT"], .face[data-role="STUDENT"], .badge[data-role="STUDENT"] {
      background: var(--accentColor50); color: var(--accentColor700);
      border-color: var(--accentColor100);
    }
    .avatar[data-role="PARENT"], .face[data-role="PARENT"], .badge[data-role="PARENT"] {
      background: var(--statusWarningBg); color: var(--statusWarning);
      border-color: var(--statusWarningBg);
    }

    .lines { display: flex; flex-direction: column; min-width: 0; }
    .line1 { font: var(--cmp-small); color: var(--cmp-text); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted);
      overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

    .roles { display: flex; flex-wrap: wrap; gap: 4px; }
    .role {
      display: inline-flex; align-items: center; gap: 5px;
      font: var(--cmp-caption); font-weight: 500; letter-spacing: .01em;
      padding: 2px var(--cmp-s2); border-radius: 999px;
      border: 1px solid var(--primaryColor200); color: var(--primaryColor700);
      background: var(--primaryColor50);
    }
    .role[data-role="STUDENT"] {
      border-color: var(--cmp-border-subtle); color: var(--cmp-text-secondary);
      background: var(--cmp-surface-sunken);
    }
    .role .dot {
      width: 5px; height: 5px; border-radius: 50%; background: currentColor; opacity: .75;
    }
    .where, .muted { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .signin {
      display: inline-flex; align-items: center; gap: 5px;
      font: var(--cmp-caption); color: var(--statusSuccess);
    }
    .signin.off { color: var(--cmp-text-muted); }

    /* --- the sheet ------------------------------------------------------ */
    .sheet { display: grid; grid-template-columns: 240px 1fr; gap: var(--cmp-s5); }
    @media (max-width: 780px) { .sheet { grid-template-columns: 1fr; } }

    .who { display: flex; flex-direction: column; align-items: flex-start; gap: var(--cmp-s3); }
    .face { width: 56px; height: 56px; font: var(--cmp-h3); font-weight: 600; }
    .details { display: grid; grid-template-columns: 1fr; gap: 0; margin: 0; width: 100%; }
    .details dt { font: var(--cmp-caption); color: var(--cmp-text-muted); margin-top: var(--cmp-s2); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .note {
      display: flex; gap: var(--cmp-s2); margin: var(--cmp-s2) 0 0;
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }

    .perms { min-width: 0; display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .perms header { display: flex; align-items: flex-start; gap: var(--cmp-s3); }
    .perms header div { margin-right: auto; }
    .perms h4 { margin: 0; font: var(--cmp-body-strong); }
    .perms header p { margin: 2px 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .role-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .role-list li {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .badge { width: 34px; height: 34px; }
    .what { min-width: 0; margin-right: auto; display: flex; flex-direction: column; gap: 1px; }
    .what b { font: var(--cmp-small); font-weight: 600; display: flex; align-items: center; gap: 6px; }
    .what em { font-style: normal; font-weight: 400; color: var(--cmp-text-secondary); }
    .what span { font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .what small { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .primary-tag {
      font: var(--cmp-caption); font-weight: 500; padding: 1px 6px; border-radius: 999px;
      background: var(--primaryColor50); color: var(--primaryColor700);
      border: 1px solid var(--primaryColor200);
    }
    .acts { display: flex; gap: 2px; flex: none; }

    .none {
      display: flex; flex-direction: column; align-items: center; gap: var(--cmp-s2);
      padding: var(--cmp-s6) var(--cmp-s4); text-align: center;
      border: 1px dashed var(--cmp-border); border-radius: var(--cmp-r-md);
      color: var(--cmp-text-muted);
    }
    .none b { font: var(--cmp-small); font-weight: 600; color: var(--cmp-text); }
    .none p { margin: 0; font: var(--cmp-caption); max-width: 36ch; }

    .footer { display: flex; justify-content: flex-end; }
  `],
})
export class PlatformUsersPage implements OnInit {

  readonly state = signal<AsyncState<CoreUser[]>>({ status: 'idle' });
  readonly total = signal(0);

  readonly viewing = signal<CoreUser | null>(null);
  readonly roles = signal<CoreRole[]>([]);

  readonly editor = signal<{ person: CoreUser; role: CoreRole | null } | null>(null);
  readonly editorError = signal('');
  readonly revoking = signal<CoreRole | null>(null);
  readonly saving = signal(false);

  readonly instituteOptions = signal<SelectOption[]>([]);
  readonly departmentOptions = signal<SelectOption[]>([]);

  readonly search = signal('');
  readonly roleFilter = signal('');
  readonly statusFilter = signal('');

  readonly roleControl = new FormControl('');
  readonly statusControl = new FormControl('');

  readonly columns: TableColumn<CoreUser>[] = [
    { header: 'CI_PEOPLE_COL_PERSON', key: 'person', width: 'minmax(0, 1.6fr)' },
    { header: 'CI_PEOPLE_COL_ROLES', key: 'roles', width: 'minmax(0, 1fr)' },
    { header: 'CI_PEOPLE_COL_WHERE', key: 'where', width: 'minmax(0, 1.1fr)' },
    { header: 'CI_PEOPLE_COL_SIGNIN', key: 'signin', width: '130px' },
    { header: 'CI_PEOPLE_COL_STATUS', key: 'status', width: '110px' },
  ];

  private readonly core = inject(CoreAdminService);
  private readonly departments = inject(DepartmentService);
  private readonly toasts = inject(ToastService);
  private readonly translations = inject(TranslationService);

  ngOnInit(): void {
    this.load();
    this.loadInstitutes();
    this.loadDepartments();
  }

  load(): void {
    this.state.set(loading());
    this.core.users({
      name: this.search() || undefined,
      role: this.roleFilter() || undefined,
      status: this.statusFilter() || undefined,
      size: 100,
    }).subscribe({
      next: (page) => {
        this.state.set(loaded(page.content));
        this.total.set(page.totalElements);
        if (this.instituteOptions().length === 0) {
          this.instituteOptionsFromPeople();
        }
        // The open sheet is a copy of a row, so a reload has to refresh it or
        // it would keep showing roles that have just been changed.
        const open = this.viewing();
        if (open) {
          const again = page.content.find((person) => person.userId === open.userId);
          if (again) {
            this.viewing.set(again);
            this.roles.set(again.institutionRoles ?? []);
          }
        }
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  private loadInstitutes(): void {
    this.core.myInstitutes().subscribe({
      next: (me) => {
        // One entry per institute, not per role: a person who is both a
        // teacher and a parent at one college holds two memberships there.
        const seen = new Map<string, string>();
        for (const membership of me.institutes ?? []) {
          const code = membership.instituteCode;
          if (code && !seen.has(code)) {
            seen.set(code, membership.instituteName || code);
          }
        }
        this.instituteOptions.set(
          [...seen].map(([value, label]) => ({ value, label })));

        if (seen.size === 0) {
          this.instituteOptionsFromPeople();
        }
      },
      error: () => this.instituteOptionsFromPeople(),
    });
  }

  /**
   * The institutes the people on screen hold roles at.
   *
   * <p>A fallback for when core cannot say where the signed-in person
   * belongs - a platform administrator who holds no role of their own, most
   * often. Without it the grant form would open with an empty institute list
   * and no way to save, which reads as a broken screen rather than as a
   * missing role on the administrator's own record.
   */
  private instituteOptionsFromPeople(): void {
    const state = this.state();
    const people = state.status === 'loaded' ? state.value : [];
    const seen = new Map<string, string>();

    for (const person of people) {
      for (const role of person.institutionRoles ?? []) {
        const code = role.institutionCode;
        if (code && !seen.has(code)) {
          seen.set(code, role.institutionName || code);
        }
      }
    }
    this.instituteOptions.set([...seen].map(([value, label]) => ({ value, label })));
  }

  private loadDepartments(): void {
    this.departments.search({ limit: 200, orderBy: 'name', orderDirection: 'ASC' }).subscribe({
      next: (page) => this.departmentOptions.set(
        page.content.map((department) => ({
          value: department.name,
          label: department.name,
        }))),
      error: () => this.departmentOptions.set([]),
    });
  }

  // -- the sheet ---------------------------------------------------------

  open(person: CoreUser): void {
    this.viewing.set(person);
    this.roles.set(person.institutionRoles ?? []);

    // The list endpoint carries the roles a person holds, but only the live
    // ones at the institutes the search touched. Re-reading gives the sheet
    // the whole picture before anybody edits it.
    this.core.rolesFor(person.userId).subscribe({
      next: (roles) => this.roles.set(roles),
      error: () => { /* the roles from the row stay on screen */ },
    });
  }

  close(): void {
    this.viewing.set(null);
    this.roles.set([]);
  }

  // -- granting and changing --------------------------------------------

  grant(): void {
    const person = this.viewing();
    if (person) {
      this.editorError.set('');
      this.editor.set({ person, role: null });
    }
  }

  edit(role: CoreRole): void {
    const person = this.viewing();
    if (person) {
      this.editorError.set('');
      this.editor.set({ person, role });
    }
  }

  persist(edit: RoleEdit): void {
    this.saving.set(true);
    this.editorError.set('');

    const call = edit.institutionRoleId === null
      ? this.core.grantRole(edit.request)
      : this.core.updateRole(edit.institutionRoleId, edit.request);

    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.editor.set(null);
        this.toasts.success(this.translations.translate(
          edit.institutionRoleId === null ? 'CI_ROLE_GRANTED' : 'CI_ROLE_SAVED'));
        this.refreshOpenPerson();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.editorError.set(error.message);
      },
    });
  }

  askRevoke(role: CoreRole): void {
    this.revoking.set(role);
  }

  revoke(role: CoreRole): void {
    this.saving.set(true);
    this.core.revokeRole(role.institutionRoleId).subscribe({
      next: () => {
        this.saving.set(false);
        this.revoking.set(null);
        this.toasts.success(this.translations.translate('CI_ROLE_REVOKED'));
        this.refreshOpenPerson();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.revoking.set(null);
        this.toasts.failure(error.message);
      },
    });
  }

  private refreshOpenPerson(): void {
    const person = this.viewing();
    if (person) {
      this.core.rolesFor(person.userId).subscribe({
        next: (roles) => this.roles.set(roles),
        error: () => { /* the list reload below still corrects the row */ },
      });
    }
    this.load();
  }

  revokeMessage(role: CoreRole): string {
    const person = this.viewing();
    const name = person ? (person.fullName || this.nameOf(person)) : '';
    return this.translations.translate('CI_ROLE_REVOKE_MESSAGE')
      .replace('{role}', String(role.role ?? ''))
      .replace('{name}', name);
  }

  // -- searching and filtering ------------------------------------------

  onSearch(text: string): void { this.search.set(text); this.load(); }
  onRole(role: string): void { this.roleFilter.set(role); this.load(); }
  onStatus(status: string): void { this.statusFilter.set(status); this.load(); }

  toggleRole(role: string): void {
    const next = this.roleFilter() === role ? '' : role;
    this.roleFilter.set(next);
    this.roleControl.setValue(next);
    this.load();
  }

  clearFilters(): void {
    this.roleFilter.set('');
    this.statusFilter.set('');
    this.roleControl.setValue('');
    this.statusControl.setValue('');
    this.load();
  }

  roleOptions(): SelectOption[] {
    return ROLES.map((role) => ({ value: role, label: titleCase(role) }));
  }

  statusOptions(): SelectOption[] {
    return ['ACTIVE', 'INACTIVE', 'SUSPENDED']
      .map((status) => ({ value: status, label: titleCase(status) }));
  }

  /**
   * How many people hold each role, over the page on screen.
   *
   * <p>Counted here rather than asked of core, because core counts roles and
   * this counts people: one person holding two teaching roles is one teacher.
   */
  tallies(): { role: string; label: string; count: number }[] {
    const state = this.state();
    const people = state.status === 'loaded' ? state.value : [];
    return ROLES.map((role) => ({
      role,
      label: this.translations.translate(`CI_ROLE_PLURAL_${role}`),
      count: people.filter((person) =>
        (person.institutionRoles ?? []).some((held) => held.role === role)).length,
    })).filter((tally) => tally.count > 0 || this.roleFilter() === tally.role);
  }

  countLabel(): string {
    if (this.state().status !== 'loaded') {
      return '';
    }
    return this.total() === 1
      ? this.translations.translate('CI_PEOPLE_COUNT_ONE')
      : `${this.total()} ${this.translations.translate('CI_PEOPLE_COUNT_MANY')}`;
  }

  // -- display -----------------------------------------------------------

  nameOf(person: CoreUser): string {
    return [person.firstName, person.lastName].filter((part) => !!part).join(' ')
      || `#${person.userId}`;
  }

  initialsOf(person: CoreUser): string {
    const name = (person.fullName ?? this.nameOf(person)).trim();
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  /** The role that decides how a person is drawn: their primary, else the first. */
  leadRoleOf(person: CoreUser): string {
    const held = person.institutionRoles ?? [];
    return (held.find((role) => role.primaryRole) ?? held[0])?.role ?? '';
  }

  whereOf(role: CoreRole): string {
    const institute = role.institutionName || role.institutionCode || '';
    const department = role.departmentName
      && role.departmentName.toUpperCase() !== 'UNASSIGNED'
      ? role.departmentName
      : this.translations.translate('CI_ROLES_WHOLE_INSTITUTION');
    return institute ? `${department} · ${institute}` : department;
  }

  /** The departments a person's roles sit in, said once each. */
  whereSummaryOf(person: CoreUser): string {
    const departments = [...new Set((person.institutionRoles ?? [])
      .map((role) => role.departmentName)
      .filter((name): name is string => !!name && name.toUpperCase() !== 'UNASSIGNED'))];

    if (departments.length === 0) {
      return this.translations.translate('CI_ROLES_WHOLE_INSTITUTION');
    }
    return departments.join(', ');
  }

  iconFor(role: string | null): string {
    switch (role) {
      case 'STUDENT': return 'student-bold';
      case 'TEACHER': return 'chalkboard-teacher-bold';
      case 'PRINCIPAL': return 'certificate-bold';
      case 'ADMIN': return 'gear-bold';
      case 'PARENT': return 'users-bold';
      default: return 'user-bold';
    }
  }

  toneFor(status: string | null): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'SUSPENDED': case 'DROPPED_OUT': return 'danger';
      case 'GRADUATED': return 'info';
      case 'RETIRED': case 'RESIGNED': case 'TRANSFERRED': return 'warning';
      default: return 'neutral';
    }
  }
}

const ROLES = ['PRINCIPAL', 'ADMIN', 'TEACHER', 'STAFF', 'STUDENT', 'PARENT'];

function titleCase(value: string): string {
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ');
}
