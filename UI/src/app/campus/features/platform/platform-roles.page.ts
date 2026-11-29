import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { CardComponent } from '../../ui/card.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { CoreAdminService, CoreRole } from './core-admin.service';

/**
 * Who holds what, where.
 *
 * <p>A role is the join between a person and an institution: the same person
 * can be a teacher at one and a parent at another, and each of those is a row
 * here. Listing them on their own, rather than only under a person, is what
 * lets somebody answer "who are the principals?" without opening twenty
 * profiles.
 *
 * <p>Counted by kind at the top, because the first question an administrator
 * asks of this screen is how many of each there are, and the second is which
 * of them have lapsed.
 */
@Component({
  selector: 'cmp-platform-roles-page',
  standalone: true,
  imports: [
    CardComponent, DataTableComponent, DatePipe, FilterPopoverComponent, IconComponent,
    PageHeaderComponent, ReactiveFormsModule, SelectFieldComponent, StatusChipComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_ROLES_TITLE' | t"
      [description]="'CI_ROLES_DESCRIPTION' | t"
    />

    <!-- How many of each kind, from the rows themselves rather than a stored
         total, and clickable: the count is also the filter. -->
    <cmp-card>
      <ol class="tally">
        @for (kind of tally(); track kind.role) {
          <li [class.on]="roleFilter() === kind.role" [class.empty]="kind.count === 0">
            <button type="button" (click)="toggleRole(kind.role)">
              <span class="count">{{ kind.count }}</span>
              <span class="label">{{ kind.label }}</span>
            </button>
          </li>
        }
      </ol>
    </cmp-card>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="count">{{ countLabel() }}</span>
        <div class="tools">
          <cmp-filter-popover
            [triggerLabel]="'CI_ACTION_FILTER' | t"
            [clearLabel]="'CI_FILTERS_CLEAR' | t"
            [active]="roleFilter() !== '' || statusFilter() !== ''"
            (clear)="clearFilters()"
          >
            <cmp-select-field
              controlId="roles-kind"
              [label]="'CI_ROLES_COL_ROLE' | t"
              [options]="roleOptions()"
              [formControl]="roleControl"
              [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
              (selectionChange)="onRole($event)"
            />
            <cmp-select-field
              controlId="roles-status"
              [label]="'CI_ROLES_COL_STATUS' | t"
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
        [emptyTitle]="'CI_ROLES_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_ROLES_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-role let-column="column">
          @switch (column.key) {
            @case ('role') {
              <div class="lines">
                <span class="line1">
                  {{ inWords(role.role) }}
                  @if (role.primaryRole) {
                    <span class="primary">{{ 'CI_ROLES_PRIMARY' | t }}</span>
                  }
                </span>
                <span class="line2">{{ role.designation || role.roleCode || '—' }}</span>
              </div>
            }
            @case ('where') {
              <div class="lines">
                <span class="line1">{{ role.institutionName || role.institutionCode || '—' }}</span>
                <span class="line2">{{ role.departmentName || ('CI_ROLES_WHOLE_INSTITUTION' | t) }}</span>
              </div>
            }
            @case ('person') {
              <span class="mono">#{{ role.baseUserId ?? '—' }}</span>
            }
            @case ('since') {
              {{ role.appointmentDate ? (role.appointmentDate | date: 'mediumDate') : '—' }}
            }
            @case ('status') {
              <cmp-status-chip [label]="inWords(role.roleStatus)" [tone]="toneFor(role.roleStatus)" />
            }
            @default { {{ role[column.field] ?? '—' }} }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    <p class="note">
      <cmp-icon name="info" [size]="14" />
      {{ 'CI_ROLES_READ_ONLY' | t }}
    </p>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s4); flex: 1; min-height: 0; }
    cmp-card:nth-of-type(2) { flex: 1; min-height: 0; }

    .tally { list-style: none; margin: 0; padding: 0; display: flex; flex-wrap: wrap; gap: var(--cmp-s2); }
    .tally li { flex: 1 1 110px; }
    .tally button {
      width: 100%; display: flex; flex-direction: column; gap: 2px; cursor: pointer;
      padding: var(--cmp-s2) var(--cmp-s3); text-align: left;
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
      transition: border-color var(--cmp-fast) var(--cmp-ease), background var(--cmp-fast) var(--cmp-ease);
    }
    .tally button:hover { border-color: var(--primaryColor300); background: var(--primaryColor50); }
    .tally li.on button { border-color: var(--primaryColor500); background: var(--primaryColor50); }
    .tally .count {
      font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); font-variant-numeric: tabular-nums;
    }
    .tally .label { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .tally li.empty .count { color: var(--cmp-text-muted); font-weight: 500; }

    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4); border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .toolbar .count { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .tools { margin-left: auto; }

    .lines { display: flex; flex-direction: column; min-width: 0; }
    .line1 { font: var(--cmp-small); color: var(--cmp-text); display: flex; align-items: center; gap: var(--cmp-s2); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .primary {
      font: var(--cmp-caption); padding: 1px var(--cmp-s2); border-radius: var(--cmp-r-full);
      background: var(--primaryColor50); color: var(--primaryColor600);
    }
    .mono { font-family: var(--cmp-font-mono, monospace); font-size: 0.82rem; color: var(--cmp-text-secondary); }

    .note {
      display: flex; align-items: center; gap: var(--cmp-s2); margin: 0;
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
  `],
})
export class PlatformRolesPage implements OnInit {

  readonly state = signal<AsyncState<CoreRole[]>>({ status: 'idle' });
  readonly total = signal(0);

  readonly roleFilter = signal('');
  readonly statusFilter = signal('');
  readonly roleControl = new FormControl('');
  readonly statusControl = new FormControl('');

  /** Counted from everything on record, so the tally does not move with the filter. */
  private readonly everything = signal<CoreRole[]>([]);

  readonly columns: TableColumn<CoreRole>[] = [
    { header: 'CI_ROLES_COL_ROLE', key: 'role', width: 'minmax(0, 1.2fr)' },
    { header: 'CI_ROLES_COL_WHERE', key: 'where', width: 'minmax(0, 1.4fr)' },
    { header: 'CI_ROLES_COL_PERSON', key: 'person', width: '120px' },
    { header: 'CI_ROLES_COL_SINCE', key: 'since', width: '150px' },
    { header: 'CI_ROLES_COL_STATUS', key: 'status', width: '130px' },
  ];

  private static readonly KINDS = ['PRINCIPAL', 'TEACHER', 'STUDENT', 'STAFF', 'PARENT', 'ADMIN'];

  private readonly core = inject(CoreAdminService);
  private readonly translations = inject(TranslationService);

  ngOnInit(): void {
    this.loadTally();
    this.load();
  }

  /** Every role once, for the counts across the top. */
  private loadTally(): void {
    this.core.roles({ size: 200 }).subscribe({
      next: (page) => this.everything.set(page.content),
      error: () => this.everything.set([]),
    });
  }

  load(): void {
    this.state.set(loading());
    this.core.roles({
      role: this.roleFilter() || undefined,
      roleStatus: this.statusFilter() || undefined,
      size: 200,
    }).subscribe({
      next: (page) => {
        this.state.set(loaded(page.content));
        this.total.set(page.totalElements);
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  tally(): { role: string; label: string; count: number }[] {
    const held = this.everything();
    return PlatformRolesPage.KINDS.map((role) => ({
      role,
      label: this.inWords(role),
      count: held.filter((row) => row.role === role).length,
    }));
  }

  /** Clicking the kind already chosen clears it, which is what a toggle is. */
  toggleRole(role: string): void {
    const next = this.roleFilter() === role ? '' : role;
    this.roleFilter.set(next);
    this.roleControl.setValue(next);
    this.load();
  }

  onRole(role: string): void { this.roleFilter.set(role); this.load(); }
  onStatus(status: string): void { this.statusFilter.set(status); this.load(); }

  clearFilters(): void {
    this.roleFilter.set('');
    this.statusFilter.set('');
    this.roleControl.setValue('');
    this.statusControl.setValue('');
    this.load();
  }

  roleOptions(): SelectOption[] {
    return PlatformRolesPage.KINDS.map((role) => ({ value: role, label: this.inWords(role) }));
  }

  statusOptions(): SelectOption[] {
    return ['ACTIVE', 'INACTIVE', 'SUSPENDED']
      .map((status) => ({ value: status, label: this.inWords(status) }));
  }

  countLabel(): string {
    if (this.state().status !== 'loaded') {
      return '';
    }
    return this.total() === 1
      ? this.translations.translate('CI_ROLES_COUNT_ONE')
      : `${this.total()} ${this.translations.translate('CI_ROLES_COUNT_MANY')}`;
  }

  /** {@code HEAD_OF_DEPARTMENT} as "Head of department". */
  inWords(value: string | null): string {
    if (!value) {
      return '—';
    }
    const words = value.replace(/_/g, ' ').toLowerCase();
    return words.charAt(0).toUpperCase() + words.slice(1);
  }

  toneFor(status: string | null): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'SUSPENDED': return 'danger';
      case 'INACTIVE': return 'neutral';
      default: return 'neutral';
    }
  }
}
