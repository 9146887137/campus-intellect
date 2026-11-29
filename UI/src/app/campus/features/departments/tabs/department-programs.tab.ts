import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { Program, ProgramStatus } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { ProgramService } from '../../programs/program.service';

/** The programmes one department runs. */
@Component({
  selector: 'cmp-department-programs-tab',
  standalone: true,
  imports: [DataTableComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      rowKey="publicId"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_DEPT_TAB_PROGRAMMES_EMPTY' | t"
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
          @case ('duration') {
            {{ program.durationYears ? (program.durationYears + ' ' + ('CI_DEPT_TAB_YEARS' | t)) : '—' }}
          }
          @case ('status') {
            <cmp-status-chip [label]="statusKeyFor(program.status) | t" [tone]="toneFor(program.status)" />
          }
          @default {
            {{ program[column.field] ?? '—' }}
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
export class DepartmentProgramsTab implements OnInit {

  @Input({ required: true }) departmentPublicId!: string;

  private readonly programs = inject(ProgramService);

  readonly state = signal<AsyncState<Program[]>>({ status: 'idle' });

  readonly columns: TableColumn<Program>[] = [
    { header: 'CI_DEPT_TAB_PROG_COL_NAME',     key: 'name',     width: 'minmax(220px, 1.6fr)' },
    { header: 'CI_DEPT_TAB_PROG_COL_LEVEL',    key: 'level',    field: 'level', width: '170px' },
    { header: 'CI_DEPT_TAB_PROG_COL_PATTERN',  key: 'pattern',  field: 'academicPattern', width: '130px' },
    { header: 'CI_DEPT_TAB_PROG_COL_DURATION', key: 'duration', width: '120px' },
    { header: 'CI_DEPT_TAB_PROG_COL_INTAKE',   key: 'intake',   field: 'intakeCapacity', width: '110px', numeric: true },
    { header: 'CI_DEPARTMENTS_COL_STATUS',     key: 'status',   width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.programs.search({ departmentPublicId: this.departmentPublicId }).subscribe({
      next: (page) => this.state.set(loaded(page.content)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  statusKeyFor(status: ProgramStatus): string {
    return `CI_PROGRAM_STATUS_${status}`;
  }

  toneFor(status: ProgramStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'PHASING_OUT': return 'warning';
      default: return 'neutral';
    }
  }
}
