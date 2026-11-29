import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StaffTeaching } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { StaffAssignment } from '../../../core/models/campus.models';
import { StaffService } from '../staff.service';

/**
 * What one member of staff is teaching, and how that compares with their
 * contract.
 *
 * The meter comes first because it is the question anybody opening this tab
 * is asking; the offerings below it are the evidence, so the figure can be
 * checked rather than taken on trust.
 *
 * Both are derived from the offerings this person is attached to. Nothing
 * here is a stored total, so it cannot drift from what the timetable says.
 */
@Component({
  selector: 'cmp-staff-teaching-tab',
  standalone: true,
  imports: [DataTableComponent, StatePanelComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <div class="load">
          <div class="figures">
            <div class="figure">
              <span class="value">{{ teaching().assignedHoursPerWeek }}</span>
              <span class="label">{{ 'CI_STAFF_HOURS_ASSIGNED' | t }}</span>
            </div>
            <div class="figure">
              <span class="value">{{ teaching().contractedHoursPerWeek ?? '—' }}</span>
              <span class="label">{{ 'CI_STAFF_HOURS_CONTRACTED' | t }}</span>
            </div>
            <div class="figure">
              <span class="value">{{ utilisationLabel() }}</span>
              <span class="label">{{ 'CI_STAFF_UTILISATION' | t }}</span>
            </div>
            <cmp-status-chip [label]="bandKeyFor(teaching().band) | t" [tone]="bandTone()" />
          </div>

          @if (teaching().utilisationPercentage !== null) {
            <div class="meter" role="img" [attr.aria-label]="utilisationLabel()">
              <span class="fill" [class]="'fill ' + bandTone()" [style.width.%]="meterWidth()"></span>
            </div>
          }
        </div>

        <cmp-data-table
          [state]="assignmentsState()"
          [columns]="columns"
          rowKey="offeringPublicId"
          [emptyTitle]="'CI_STAFF_TEACHING_EMPTY_TITLE' | t"
          [emptyMessage]="'CI_STAFF_TEACHING_EMPTY' | t"
          (retry)="load()"
        >
          <ng-template #cell let-assignment let-column="column">
            @switch (column.key) {
              @case ('course') {
                <div class="lines">
                  <span class="line1">{{ assignment.courseTitle }}</span>
                  <span class="line2">{{ assignment.courseCode }}</span>
                </div>
              }
              @case ('when') {
                <div class="lines">
                  <span class="line1">{{ assignment.termName || '—' }}</span>
                  <span class="line2">{{ assignment.sectionName || '' }}</span>
                </div>
              }
              @case ('role') {
                {{ roleKeyFor(assignment.teachingRole) | t }}
              }
              @case ('hours') {
                {{ assignment.weeklyHours ?? '—' }}
              }
              @case ('status') {
                <cmp-status-chip
                  [label]="offeringKeyFor(assignment.offeringStatus) | t"
                  [tone]="offeringTone(assignment.offeringStatus)"
                />
              }
              @default {
                {{ assignment[column.field] ?? '—' }}
              }
            }
          </ng-template>
        </cmp-data-table>
      }
      @case ('failed') {
        <cmp-state-panel mode="failed" [message]="failureMessage()" (retry)="load()" />
      }
      @default {
        <cmp-state-panel mode="loading" />
      }
    }
  `,
  styles: [`
    :host { display: flex; flex-direction: column; flex: 1; min-height: 0; }

    .load {
      display: flex; flex-direction: column; gap: var(--cmp-s3);
      padding: var(--cmp-s4) var(--cmp-s5);
      border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .figures { display: flex; align-items: center; gap: var(--cmp-s6); flex-wrap: wrap; }
    .figure { display: flex; flex-direction: column; }
    .value { font: var(--cmp-h2); font-weight: 600; color: var(--cmp-text); line-height: 1.1; }
    .label { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    /* One bar rather than a chart: there is a single number to show, and a
       chart of one number is decoration. */
    .meter {
      height: 8px; border-radius: 999px;
      background: var(--cmp-surface-sunken);
      overflow: hidden;
    }
    .fill { display: block; height: 100%; border-radius: 999px; background: var(--statusInfo); }
    .fill.success { background: var(--statusSuccess); }
    .fill.warning { background: var(--statusWarning); }
    .fill.danger { background: var(--statusDanger); }

    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }
  `],
})
export class StaffTeachingTab implements OnInit {

  /** The person whose teaching to show. */
  @Input({ required: true }) staffPublicId!: string;

  private readonly staff = inject(StaffService);

  readonly state = signal<AsyncState<StaffTeaching>>({ status: 'idle' });

  readonly columns: TableColumn<StaffAssignment>[] = [
    { header: 'CI_STAFF_COL_COURSE', key: 'course', width: 'minmax(200px, 1.6fr)' },
    { header: 'CI_STAFF_COL_WHEN',   key: 'when',   width: 'minmax(140px, 1fr)' },
    { header: 'CI_STAFF_COL_ROLE',   key: 'role',   width: '150px' },
    { header: 'CI_STAFF_COL_HOURS',  key: 'hours',  width: '110px', numeric: true },
    { header: 'CI_STAFF_COL_OFFERING_STATUS', key: 'status', width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.teaching(this.staffPublicId).subscribe({
      next: (teaching) => this.state.set(loaded(teaching)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  teaching(): StaffTeaching {
    const current = this.state();
    if (current.status !== 'loaded') {
      throw new Error('The teaching load is read only once it has loaded.');
    }
    return current.value;
  }

  /** The offerings as the table's own state, so it draws its own empty panel. */
  assignmentsState(): AsyncState<StaffAssignment[]> {
    const current = this.state();
    switch (current.status) {
      case 'loaded': return loaded(current.value.assignments);
      case 'failed': return failed(current.message);
      default: return loading();
    }
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  utilisationLabel(): string {
    const utilisation = this.teaching().utilisationPercentage;
    return utilisation === null ? '—' : `${utilisation}%`;
  }

  /** The bar is capped at full width: past a hundred per cent the band says the rest. */
  meterWidth(): number {
    const utilisation = this.teaching().utilisationPercentage ?? 0;
    return Math.min(100, Math.max(0, utilisation));
  }

  bandKeyFor(band: string): string {
    return `CI_WORKLOAD_${band}`;
  }

  bandTone(): ChipTone {
    switch (this.teaching().band) {
      case 'OVERLOADED': return 'danger';
      case 'BALANCED': return 'success';
      case 'LIGHT': return 'warning';
      default: return 'neutral';
    }
  }

  roleKeyFor(role: string): string {
    return `CI_TEACHING_ROLE_${role}`;
  }

  offeringKeyFor(status: string): string {
    return `CI_OFFERING_${status}`;
  }

  offeringTone(status: string): ChipTone {
    switch (status) {
      case 'RUNNING': return 'success';
      case 'PLANNED': return 'info';
      case 'CANCELLED': return 'danger';
      default: return 'neutral';
    }
  }
}
