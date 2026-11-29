import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StaffResponsibility } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { StaffService } from '../staff.service';

/**
 * The posts this person holds in departments, beyond belonging to one.
 *
 * Dated rows rather than a single current post, so the tab answers both
 * "what do they hold now" and "what did they hold" - which is the question
 * asked when somebody looks back at who signed something.
 */
@Component({
  selector: 'cmp-staff-responsibilities-tab',
  standalone: true,
  imports: [DataTableComponent, DatePipe, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_STAFF_RESPONSIBILITIES_EMPTY' | t"
      (retry)="load()"
    >
      <ng-template #cell let-post let-column="column">
        @switch (column.key) {
          @case ('role') {
            <div class="lines">
              <span class="line1">{{ roleKeyFor(post.roleInDepartment) | t }}</span>
              <span class="line2">{{ post.departmentName }}</span>
            </div>
          }
          @case ('from') {
            {{ post.validFrom ? (post.validFrom | date: 'mediumDate') : '—' }}
          }
          @case ('until') {
            {{ post.validTill ? (post.validTill | date: 'mediumDate') : ('CI_STAFF_POST_CURRENT' | t) }}
          }
          @case ('state') {
            <cmp-status-chip
              [label]="(post.validTill ? 'CI_STAFF_POST_PAST' : 'CI_STAFF_POST_HELD') | t"
              [tone]="post.validTill ? 'neutral' : 'success'"
            />
          }
          @default {
            {{ post[column.field] ?? '—' }}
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
export class StaffResponsibilitiesTab implements OnInit {

  /** The person whose posts to show. */
  @Input({ required: true }) staffPublicId!: string;

  private readonly staff = inject(StaffService);

  readonly state = signal<AsyncState<StaffResponsibility[]>>({ status: 'idle' });

  readonly columns: TableColumn<StaffResponsibility>[] = [
    { header: 'CI_STAFF_COL_POST',  key: 'role',  width: 'minmax(220px, 1.8fr)' },
    { header: 'CI_STAFF_COL_FROM',  key: 'from',  width: '150px' },
    { header: 'CI_STAFF_COL_UNTIL', key: 'until', width: '150px' },
    { header: 'CI_STAFF_COL_STATE', key: 'state', width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.responsibilities(this.staffPublicId).subscribe({
      next: (posts) => this.state.set(loaded(posts)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  roleKeyFor(role: string): string {
    return `CI_DEPT_ROLE_${role}`;
  }

  /** Declared so the template's tone input stays typed. */
  toneFor(current: boolean): ChipTone {
    return current ? 'success' : 'neutral';
  }
}
