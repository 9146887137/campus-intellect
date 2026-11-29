import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StaffQualification } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { StaffService } from '../staff.service';

/**
 * The degrees and certifications one member of staff holds.
 *
 * Whether the institution has seen the certificate is shown as plainly as the
 * qualification itself: an unverified claim and a verified one are different
 * things, and a profile that hides the difference is misleading in exactly
 * the cases where it matters.
 */
@Component({
  selector: 'cmp-staff-qualifications-tab',
  standalone: true,
  imports: [DataTableComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_STAFF_QUALIFICATIONS_EMPTY' | t"
      (retry)="load()"
    >
      <ng-template #cell let-qualification let-column="column">
        @switch (column.key) {
          @case ('degree') {
            <div class="lines">
              <span class="line1">{{ qualification.degree || (levelKeyFor(qualification.level) | t) }}</span>
              <span class="line2">{{ qualification.discipline || '' }}</span>
            </div>
          }
          @case ('level') {
            {{ levelKeyFor(qualification.level) | t }}
          }
          @case ('university') {
            <div class="lines">
              <span class="line1">{{ qualification.universityName || '—' }}</span>
              @if (qualification.institutionName) {
                <span class="line2">{{ qualification.institutionName }}</span>
              }
            </div>
          }
          @case ('year') {
            {{ qualification.completionYear ?? '—' }}
          }
          @case ('result') {
            {{ qualification.percentage !== null ? qualification.percentage + '%' : '—' }}
          }
          @case ('verified') {
            <cmp-status-chip
              [label]="(qualification.verified ? 'CI_STAFF_VERIFIED' : 'CI_STAFF_UNVERIFIED') | t"
              [tone]="qualification.verified ? 'success' : 'warning'"
            />
          }
          @default {
            {{ qualification[column.field] ?? '—' }}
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
export class StaffQualificationsTab implements OnInit {

  /** The person whose qualifications to show. */
  @Input({ required: true }) staffPublicId!: string;

  private readonly staff = inject(StaffService);

  readonly state = signal<AsyncState<StaffQualification[]>>({ status: 'idle' });

  readonly columns: TableColumn<StaffQualification>[] = [
    { header: 'CI_STAFF_COL_DEGREE',     key: 'degree',     width: 'minmax(180px, 1.5fr)' },
    { header: 'CI_STAFF_COL_LEVEL',      key: 'level',      width: '140px' },
    { header: 'CI_STAFF_COL_UNIVERSITY', key: 'university', width: 'minmax(180px, 1.4fr)' },
    { header: 'CI_STAFF_COL_YEAR',       key: 'year',       width: '100px', numeric: true },
    { header: 'CI_STAFF_COL_RESULT',     key: 'result',     width: '100px', numeric: true },
    { header: 'CI_STAFF_COL_VERIFIED',   key: 'verified',   width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.qualifications(this.staffPublicId).subscribe({
      next: (qualifications) => this.state.set(loaded(qualifications)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  levelKeyFor(level: string): string {
    return `CI_QUALIFICATION_${level}`;
  }

  /** Declared so the template's tone input stays typed. */
  toneFor(verified: boolean): ChipTone {
    return verified ? 'success' : 'warning';
  }
}
