import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { Course, CourseStatus } from '../../../core/models/campus.models';
import { DataTableComponent, TableColumn } from '../../../ui/data-table.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { CourseService } from '../../courses/course.service';

/** The courses one department owns. */
@Component({
  selector: 'cmp-department-courses-tab',
  standalone: true,
  imports: [DataTableComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-data-table
      [state]="state()"
      [columns]="columns"
      rowKey="publicId"
      [emptyTitle]="'CI_STATE_EMPTY_TITLE' | t"
      [emptyMessage]="'CI_DEPT_TAB_COURSES_EMPTY' | t"
      (retry)="load()"
    >
      <ng-template #cell let-course let-column="column">
        @switch (column.key) {
          @case ('title') {
            <div class="lines">
              <span class="line1">{{ course.title }}</span>
              <span class="line2">{{ course.code }}</span>
            </div>
          }
          @case ('hours') {
            {{ (course.theoryHours ?? 0) + ' + ' + (course.practicalHours ?? 0) }}
          }
          @case ('status') {
            <cmp-status-chip [label]="statusKeyFor(course.status) | t" [tone]="toneFor(course.status)" />
          }
          @default {
            {{ course[column.field] ?? '—' }}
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
export class DepartmentCoursesTab implements OnInit {

  @Input({ required: true }) departmentPublicId!: string;

  private readonly courses = inject(CourseService);

  readonly state = signal<AsyncState<Course[]>>({ status: 'idle' });

  readonly columns: TableColumn<Course>[] = [
    { header: 'CI_DEPT_TAB_COURSE_COL_TITLE',   key: 'title',   width: 'minmax(220px, 1.6fr)' },
    { header: 'CI_DEPT_TAB_COURSE_COL_TYPE',    key: 'type',    field: 'courseType', width: '150px' },
    { header: 'CI_DEPT_TAB_COURSE_COL_CREDITS', key: 'credits', field: 'credits', width: '110px', numeric: true },
    { header: 'CI_DEPT_TAB_COURSE_COL_HOURS',   key: 'hours',   width: '140px' },
    { header: 'CI_DEPARTMENTS_COL_STATUS',      key: 'status',  width: '130px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.courses.search({ departmentPublicId: this.departmentPublicId }).subscribe({
      next: (page) => this.state.set(loaded(page.content)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  statusKeyFor(status: CourseStatus): string {
    return `CI_COURSE_STATUS_${status}`;
  }

  toneFor(status: CourseStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'ARCHIVED': return 'neutral';
      default: return 'neutral';
    }
  }
}
