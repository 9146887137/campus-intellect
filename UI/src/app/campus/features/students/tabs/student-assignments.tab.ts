import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StudentAssignmentRow, StudentRecord } from '../../../core/models/campus.models';
import { IconComponent } from '../../../ui/icon.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';

/**
 * The work set on this student's courses, and what they did with it.
 *
 * <p>Every assignment published on a course they are registered on, whether or
 * not they handed it in - a list of their submissions would hide exactly the
 * row a tutor is looking for, which is the one with nothing against it.
 */
@Component({
  selector: 'cmp-student-assignments-tab',
  standalone: true,
  imports: [DatePipe, IconComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header>
        <div>
          <h3>{{ 'CI_STUDENT_WORK_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_WORK_NOTE' | t }}</span>
        </div>
        @if (record.assignments.length > 0) {
          <span class="pending">
            <strong>{{ record.summary.assignmentsPending }}</strong>
            {{ 'CI_STUDENT_WORK_PENDING' | t }}
          </span>
        }
      </header>

      @if (record.assignments.length === 0) {
        <p class="empty">
          <cmp-icon name="inbox-empty" [size]="18" />
          {{ 'CI_STUDENT_WORK_EMPTY' | t }}
        </p>
      } @else {
        <div class="scroll">
          <table>
            <thead>
              <tr>
                <th scope="col">{{ 'CI_STUDENT_WORK_TITLE' | t }}</th>
                <th scope="col">{{ 'CI_STUDENT_COL_COURSE' | t }}</th>
                <th scope="col">{{ 'CI_STUDENT_COL_DUE' | t }}</th>
                <th scope="col">{{ 'CI_STUDENT_COL_SUBMITTED' | t }}</th>
                <th scope="col" class="num">{{ 'CI_STUDENT_COL_MARKS' | t }}</th>
                <th scope="col">{{ 'CI_STUDENTS_COL_STATUS' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @for (work of record.assignments; track $index) {
                <tr>
                  <td class="stack">
                    <strong>{{ work.title || '—' }}</strong>
                    @if (work.assignmentType) {
                      <span>{{ ('CI_WORK_TYPE_' + work.assignmentType) | t }}</span>
                    }
                  </td>
                  <td class="stack">
                    <strong>{{ work.courseCode || '—' }}</strong>
                    <span>{{ work.courseTitle || '' }}</span>
                  </td>
                  <td>{{ work.dueAt ? (work.dueAt | date: 'medium') : '—' }}</td>
                  <td>
                    @if (work.submittedAt) {
                      {{ work.submittedAt | date: 'medium' }}
                      @if (work.late) {
                        <span class="late">{{ 'CI_STUDENT_WORK_LATE' | t }}</span>
                      }
                    } @else {
                      <span class="muted">{{ 'CI_STUDENT_WORK_NOT_SUBMITTED' | t }}</span>
                    }
                  </td>
                  <td class="num">
                    {{ work.marksObtained ?? '—' }}
                    @if (work.maxMarks !== null) {
                      <span class="muted">/ {{ work.maxMarks }}</span>
                    }
                  </td>
                  <td>
                    <cmp-status-chip [label]="statusLabel(work) | t" [tone]="statusTone(work)" />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    .panel {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      padding: var(--cmp-s4);
    }
    .panel header {
      display: flex; align-items: flex-start; justify-content: space-between;
      gap: var(--cmp-s3); margin-bottom: var(--cmp-s3);
    }
    h3 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .note { display: block; margin-top: 2px; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .pending { font: var(--cmp-small); color: var(--cmp-text-secondary); white-space: nowrap; }
    .pending strong { color: var(--cmp-text); }

    .empty {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary);
    }
    .empty cmp-icon { color: var(--cmp-text-muted); }

    .scroll { overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; }
    th, td {
      text-align: left; padding: var(--cmp-s2) var(--cmp-s3);
      font: var(--cmp-small); color: var(--cmp-text);
      border-bottom: 1px solid var(--cmp-border-subtle);
      white-space: nowrap;
    }
    th {
      font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-muted); text-transform: uppercase; letter-spacing: 0.04em;
    }
    tbody tr:last-child td { border-bottom: 0; }
    .num { text-align: right; font-variant-numeric: tabular-nums; }
    .muted { color: var(--cmp-text-muted); }
    .stack { display: flex; flex-direction: column; }
    .stack span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .late {
      margin-left: var(--cmp-s2);
      font: var(--cmp-caption); color: var(--cmp-text-secondary);
    }
  `],
})
export class StudentAssignmentsTab {

  /** The record, already read by the page. */
  @Input({ required: true }) record!: StudentRecord;

  /**
   * What the row's chip says.
   *
   * <p>Their own submission where there is one, because that is what the
   * student is asked about; the assignment's own state where there is not.
   */
  statusLabel(work: StudentAssignmentRow): string {
    return work.submissionStatus
      ? `CI_WORK_STATUS_${work.submissionStatus}`
      : 'CI_STUDENT_WORK_NOT_SUBMITTED';
  }

  statusTone(work: StudentAssignmentRow): ChipTone {
    switch (work.submissionStatus) {
      case 'GRADED': return 'success';
      case 'EXEMPTED': return 'success';
      case 'SUBMITTED': return 'info';
      case 'RESUBMIT': return 'warning';
      case 'MISSED': return 'danger';
      case 'PENDING': return 'warning';
      default: return this.overdue(work) ? 'danger' : 'neutral';
    }
  }

  /** Nothing handed in and the day has passed. */
  private overdue(work: StudentAssignmentRow): boolean {
    return work.dueAt !== null && new Date(work.dueAt).getTime() < Date.now();
  }
}
