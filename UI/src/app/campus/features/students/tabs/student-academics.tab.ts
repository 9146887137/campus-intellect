import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StudentCourseRow, StudentRecord, StudentTerm } from '../../../core/models/campus.models';
import { IconComponent } from '../../../ui/icon.component';
import { StatusChipComponent, ChipTone } from '../../../ui/status-chip.component';

/**
 * What this student has studied, term by term and course by course.
 *
 * <p>Two tables rather than one: a term is the unit a promotion is decided on
 * and a course is the unit a mark belongs to, and a reader asking "can they go
 * up a year?" is not asking the same question as "how did they do in physics?".
 *
 * <p>A figure nobody has recorded is a dash. It is not a nought, because a
 * course that has not been examined yet and a course failed outright are not
 * the same thing, and the page is read by people who act on the difference.
 */
@Component({
  selector: 'cmp-student-academics-tab',
  standalone: true,
  imports: [IconComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="board">
      <section class="panel">
        <header>
          <h3>{{ 'CI_STUDENT_ACAD_TERMS_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_ACAD_TERMS_NOTE' | t }}</span>
        </header>

        @if (record.terms.length === 0) {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_ACAD_TERMS_EMPTY' | t }}
          </p>
        } @else {
          <div class="scroll">
            <table>
              <thead>
                <tr>
                  <th scope="col">{{ 'CI_STUDENT_COL_TERM' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENTS_COL_YEAR' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENTS_COL_ROLL' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_CREDITS_EARNED' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_SGPA' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_CGPA' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_ATTENDANCE' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_BACKLOGS' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENTS_COL_STATUS' | t }}</th>
                </tr>
              </thead>
              <tbody>
                @for (term of record.terms; track $index) {
                  <tr>
                    <td class="strong">{{ term.termName || term.termCode || '—' }}</td>
                    <td>{{ term.yearOfStudy ?? '—' }}</td>
                    <td>{{ term.rollNumber || '—' }}</td>
                    <td class="num">{{ creditsOf(term) }}</td>
                    <td class="num">{{ term.sgpa ?? '—' }}</td>
                    <td class="num">{{ term.cgpa ?? '—' }}</td>
                    <td class="num">{{ term.attendancePercentage === null ? '—' : term.attendancePercentage + '%' }}</td>
                    <td class="num">{{ term.backlogCount ?? '—' }}</td>
                    <td>
                      @if (term.status) {
                        <cmp-status-chip
                          [label]="('CI_TERM_STATUS_' + term.status) | t"
                          [tone]="termTone(term.status)"
                        />
                      } @else {
                        <span>—</span>
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>

      <section class="panel">
        <header>
          <h3>{{ 'CI_STUDENT_ACAD_COURSES_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_ACAD_COURSES_NOTE' | t }}</span>
        </header>

        @if (record.courses.length === 0) {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_ACAD_COURSES_EMPTY' | t }}
          </p>
        } @else {
          <div class="scroll">
            <table>
              <thead>
                <tr>
                  <th scope="col">{{ 'CI_STUDENT_COL_COURSE' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_TERM' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_CREDITS' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_ATTENDANCE' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_MARKS' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_GRADE' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_RESULT' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENTS_COL_STATUS' | t }}</th>
                </tr>
              </thead>
              <tbody>
                @for (course of record.courses; track $index) {
                  <tr>
                    <td class="course">
                      <strong>{{ course.courseCode || '—' }}</strong>
                      <span>{{ course.courseTitle || '' }}</span>
                    </td>
                    <td>{{ course.termName || '—' }}</td>
                    <td class="num">{{ course.credits ?? '—' }}</td>
                    <td>
                      @if (course.attendancePercentage === null) {
                        <span>—</span>
                      } @else {
                        <span class="bar" [attr.title]="attendanceNote(course)">
                          <span class="fill" [style.width.%]="course.attendancePercentage"></span>
                        </span>
                        <span class="pct">{{ course.attendancePercentage }}%</span>
                      }
                    </td>
                    <td class="num">{{ marksOf(course) }}</td>
                    <td>{{ course.gradeCode || '—' }}</td>
                    <td>
                      @if (course.resultStatus) {
                        <cmp-status-chip
                          [label]="('CI_RESULT_STATUS_' + course.resultStatus) | t"
                          [tone]="resultTone(course.resultStatus)"
                        />
                      } @else {
                        <span class="muted">{{ 'CI_STUDENT_PERF_NOT_MARKED' | t }}</span>
                      }
                    </td>
                    <td>{{ course.registrationStatus ? (('CI_REG_STATUS_' + course.registrationStatus) | t) : '—' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }
    .board { display: flex; flex-direction: column; gap: var(--cmp-s4); }

    .panel {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      padding: var(--cmp-s4);
    }
    .panel header { margin-bottom: var(--cmp-s3); }
    h3 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .note { display: block; margin-top: 2px; font: var(--cmp-caption); color: var(--cmp-text-muted); }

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
    .strong { font-weight: 600; }
    .muted { color: var(--cmp-text-muted); }

    .course { display: flex; flex-direction: column; }
    .course span { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    /* The share, as a share: a reader comparing eight courses reads the
       lengths long before they read eight numbers. */
    .bar {
      display: inline-block; vertical-align: middle;
      width: 64px; height: 6px; margin-right: var(--cmp-s2);
      border-radius: 3px; background: var(--cmp-surface-sunken);
      overflow: hidden;
    }
    .fill { display: block; height: 100%; background: var(--cmp-series-1); }
    .pct { font-variant-numeric: tabular-nums; }
  `],
})
export class StudentAcademicsTab {

  /** The record, already read by the page. */
  @Input({ required: true }) record!: StudentRecord;

  /** Credits as "earned of registered", which is how a term is read. */
  creditsOf(term: StudentTerm): string {
    const earned = term.creditsEarned;
    const registered = term.creditsRegistered;
    if (earned === null && registered === null) {
      return '—';
    }
    return `${earned ?? 0} / ${registered ?? 0}`;
  }

  /** The mark out of its own total, because two courses are marked differently. */
  marksOf(course: StudentCourseRow): string {
    if (course.totalMarks === null || course.totalMax === null) {
      return course.percentage === null ? '—' : `${course.percentage}%`;
    }
    return `${course.totalMarks} / ${course.totalMax}`;
  }

  attendanceNote(course: StudentCourseRow): string {
    return `${course.classesAttended} / ${course.classesHeld}`;
  }

  termTone(status: string): ChipTone {
    switch (status) {
      case 'ENROLLED': return 'info';
      case 'COMPLETED': return 'success';
      case 'PROMOTED': return 'success';
      case 'GRADUATED': return 'success';
      case 'DETAINED': return 'danger';
      case 'FAILED': return 'danger';
      default: return 'neutral';
    }
  }

  resultTone(status: string): ChipTone {
    switch (status) {
      case 'PASS': return 'success';
      case 'EXEMPTED': return 'success';
      case 'FAIL': return 'danger';
      case 'MALPRACTICE': return 'danger';
      case 'ABSENT': return 'warning';
      case 'WITHHELD': return 'warning';
      case 'INCOMPLETE': return 'warning';
      default: return 'neutral';
    }
  }
}
