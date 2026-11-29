import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { Staff, StaffStatus } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { StaffService } from '../../faculty/staff.service';

/**
 * The people of one department.
 *
 * A tab of its own, loading when it is first opened rather than with the page:
 * somebody who came to read the figures should not wait for four lists they
 * may never look at.
 *
 * No names - campus-management holds the employment, and campus-core holds the
 * person. The employee code is what identifies someone here until the two are
 * joined.
 */
@Component({
  selector: 'cmp-department-staff-tab',
  standalone: true,
  imports: [DataTableComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      rowKey="publicId"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_DEPT_TAB_STAFF_EMPTY' | t"
      (retry)="load()"
    >
      <ng-template #cell let-member let-column="column">
        @switch (column.key) {
          @case ('code') {
            <div class="lines">
              <span class="line1">{{ member.fullName || member.employeeCode }}</span>
              <span class="line2">{{ member.designation || member.employeeCode }}</span>
            </div>
          }
          @case ('contact') {
            {{ member.officialEmail || member.officialPhone || '—' }}
          }
          @case ('status') {
            <cmp-status-chip [label]="statusKeyFor(member.status) | t" [tone]="toneFor(member.status)" />
          }
          @default {
            {{ member[column.field] ?? '—' }}
          }
        }
      </ng-template>
    </cmp-data-table>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; flex: 1; min-height: 0; }
    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }
  `],
})
export class DepartmentStaffTab implements OnInit {

  /** The department whose people to show. */
  @Input({ required: true }) departmentPublicId!: string;

  private readonly staff = inject(StaffService);

  readonly state = signal<AsyncState<Staff[]>>({ status: 'idle' });

  readonly columns: TableColumn<Staff>[] = [
    { header: 'CI_DEPT_TAB_STAFF_COL_CODE',     key: 'code',     width: 'minmax(160px, 1.2fr)' },
    { header: 'CI_DEPT_TAB_STAFF_COL_CATEGORY', key: 'category', field: 'staffCategory', width: '150px' },
    { header: 'CI_DEPT_TAB_STAFF_COL_TYPE',     key: 'type',     field: 'employmentType', width: '140px' },
    { header: 'CI_DEPT_TAB_STAFF_COL_CONTACT',  key: 'contact',  width: 'minmax(180px, 1.3fr)' },
    { header: 'CI_DEPT_TAB_STAFF_COL_JOINED',   key: 'joined',   field: 'joiningDate', width: '130px' },
    { header: 'CI_DEPARTMENTS_COL_STATUS',      key: 'status',   width: '120px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.search({ departmentPublicId: this.departmentPublicId }).subscribe({
      next: (page) => this.state.set(loaded(page.content)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  statusKeyFor(status: StaffStatus): string {
    return `CI_STAFF_STATUS_${status}`;
  }

  toneFor(status: StaffStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'ON_LEAVE': return 'warning';
      case 'SUSPENDED': return 'danger';
      default: return 'neutral';
    }
  }
}
