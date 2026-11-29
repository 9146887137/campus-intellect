import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { Student, StudentStatus } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { StudentService } from '../../students/student.service';

/**
 * The students on one department's programmes.
 *
 * Reached through the programmes, which is what the server does too: a student
 * belongs to a programme, and a programme to a department.
 */
@Component({
  selector: 'cmp-department-students-tab',
  standalone: true,
  imports: [DataTableComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      rowKey="publicId"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_DEPT_TAB_STUDENTS_EMPTY' | t"
      (retry)="load()"
    >
      <ng-template #cell let-student let-column="column">
        @switch (column.key) {
          @case ('number') {
            <div class="lines">
              <span class="line1">{{ student.studentCode }}</span>
              <span class="line2">{{ student.rollNumber || student.registrationNumber || '—' }}</span>
            </div>
          }
          @case ('year') {
            {{ student.currentYearOfStudy ? (('CI_STUDENTS_YEAR_PREFIX' | t) + ' ' + student.currentYearOfStudy) : '—' }}
          }
          @case ('status') {
            <cmp-status-chip [label]="statusKeyFor(student.status) | t" [tone]="toneFor(student.status)" />
          }
          @default {
            {{ student[column.field] ?? '—' }}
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
export class DepartmentStudentsTab implements OnInit {

  @Input({ required: true }) departmentPublicId!: string;

  private readonly students = inject(StudentService);

  readonly state = signal<AsyncState<Student[]>>({ status: 'idle' });

  readonly columns: TableColumn<Student>[] = [
    { header: 'CI_DEPT_TAB_STUDENT_COL_NUMBER',    key: 'number',  width: 'minmax(180px, 1.3fr)' },
    { header: 'CI_DEPT_TAB_STUDENT_COL_PROGRAMME', key: 'prog',    field: 'programName', width: 'minmax(200px, 1.5fr)' },
    { header: 'CI_DEPT_TAB_STUDENT_COL_YEAR',      key: 'year',    width: '120px' },
    { header: 'CI_DEPT_TAB_STUDENT_COL_ADMITTED',  key: 'admitted', field: 'admissionDate', width: '140px' },
    { header: 'CI_DEPARTMENTS_COL_STATUS',         key: 'status',  width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.students.search({ departmentPublicId: this.departmentPublicId }).subscribe({
      next: (page) => this.state.set(loaded(page.content)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  statusKeyFor(status: StudentStatus): string {
    return `CI_STUDENT_STATUS_${status}`;
  }

  toneFor(status: StudentStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'PROVISIONAL': return 'warning';
      case 'ON_HOLD': return 'warning';
      case 'DETAINED': return 'danger';
      case 'SUSPENDED': return 'danger';
      case 'GRADUATED': return 'info';
      default: return 'neutral';
    }
  }
}
