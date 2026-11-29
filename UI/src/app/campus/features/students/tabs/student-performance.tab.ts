import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, OnChanges, inject } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import { StudentCourseRow, StudentRecord } from '../../../core/models/campus.models';
import { ChartComponent } from '../../../ui/chart.component';
import { CampusChart, Point, barChart, doughnutChart, lineChart, token } from '../../../ui/chart-theme';
import { IconComponent } from '../../../ui/icon.component';
import { StatusChipComponent } from '../../../ui/status-chip.component';

/**
 * How this student is doing, in three charts and one list.
 *
 * <p>The three charts answer the three questions a tutor asks in order: are
 * they turning up, which subjects are carrying them and which are not, and how
 * much of the course they have actually cleared. The list underneath is the
 * marks themselves, so any of the three can be followed back to its rows.
 *
 * <p>Where there is nothing recorded the panel says so in words rather than
 * drawing an empty chart. A student nobody has examined is not a student who
 * scored nothing, and a chart cannot say the difference.
 *
 * <p>The configurations are built once, when the record arrives, and held in
 * fields; building them in the template would hand the canvas a new object on
 * every change-detection pass and animate all three from scratch whenever
 * anything on the page moved.
 */
@Component({
  selector: 'cmp-student-performance-tab',
  standalone: true,
  imports: [ChartComponent, DatePipe, IconComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="board">
      <section class="panel wide">
        <header>
          <h3>{{ 'CI_STUDENT_PERF_TREND_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_PERF_TREND_NOTE' | t }}</span>
        </header>

        @if (trendConfig; as config) {
          <cmp-chart
            [config]="config"
            [height]="208"
            [ariaLabel]="'CI_STUDENT_PERF_TREND_TITLE' | t"
            [summary]="trendSummary()"
          />
        } @else {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_PERF_TREND_EMPTY' | t }}
          </p>
        }
      </section>

      <section class="panel">
        <header>
          <h3>{{ 'CI_STUDENT_PERF_OUTCOME_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_PERF_OUTCOME_NOTE' | t }}</span>
        </header>

        @if (outcomeConfig; as config) {
          <cmp-chart
            [config]="config"
            [height]="208"
            [ariaLabel]="'CI_STUDENT_PERF_OUTCOME_TITLE' | t"
            [summary]="outcomeSummary()"
          />
        } @else {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_PERF_COURSE_EMPTY' | t }}
          </p>
        }
      </section>

      <section class="panel wide">
        <header>
          <h3>{{ 'CI_STUDENT_PERF_COURSE_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_PERF_COURSE_NOTE' | t }}</span>
        </header>

        @if (courseConfig; as config) {
          <cmp-chart
            [config]="config"
            [height]="courseHeight()"
            [ariaLabel]="'CI_STUDENT_PERF_COURSE_TITLE' | t"
            [summary]="courseSummary()"
          />
        } @else {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_PERF_COURSE_EMPTY' | t }}
          </p>
        }
      </section>

      <section class="panel full">
        <header>
          <h3>{{ 'CI_STUDENT_PERF_EXAMS_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_PERF_EXAMS_NOTE' | t }}</span>
        </header>

        @if (record.exams.length === 0) {
          <p class="empty">
            <cmp-icon name="inbox-empty" [size]="18" />
            {{ 'CI_STUDENT_PERF_EXAMS_EMPTY' | t }}
          </p>
        } @else {
          <div class="scroll">
            <table>
              <thead>
                <tr>
                  <th scope="col">{{ 'CI_STUDENT_COL_EXAM' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_COURSE' | t }}</th>
                  <th scope="col" class="num">{{ 'CI_STUDENT_COL_MARKS' | t }}</th>
                  <th scope="col" class="num">%</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_GRADE' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_RESULT' | t }}</th>
                  <th scope="col">{{ 'CI_STUDENT_COL_MARKED_ON' | t }}</th>
                </tr>
              </thead>
              <tbody>
                @for (exam of record.exams; track $index) {
                  <tr>
                    <td class="stack">
                      <strong>{{ exam.examName || '—' }}</strong>
                      @if (exam.examCategory) {
                        <span>{{ ('CI_EXAM_CATEGORY_' + exam.examCategory) | t }}</span>
                      }
                    </td>
                    <td class="stack">
                      <strong>{{ exam.courseCode || '—' }}</strong>
                      <span>{{ exam.courseTitle || '' }}</span>
                    </td>
                    <td class="num">
                      {{ exam.marksObtained ?? '—' }}
                      @if (exam.maxMarks !== null) {
                        <span class="muted">/ {{ exam.maxMarks }}</span>
                      }
                    </td>
                    <td class="num">{{ exam.percentage === null ? '—' : exam.percentage }}</td>
                    <td>{{ exam.gradeCode || '—' }}</td>
                    <td>
                      @if (exam.passed === null) {
                        <span class="muted">{{ 'CI_STUDENT_PERF_NOT_MARKED' | t }}</span>
                      } @else {
                        <cmp-status-chip
                          [label]="(exam.passed ? 'CI_STUDENT_PERF_PASS' : 'CI_STUDENT_PERF_FAIL') | t"
                          [tone]="exam.passed ? 'success' : 'danger'"
                        />
                      }
                    </td>
                    <td>{{ exam.evaluatedAt ? (exam.evaluatedAt | date: 'mediumDate') : '—' }}</td>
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

    .board {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      gap: var(--cmp-s4);
      align-items: start;
    }
    .panel.wide { grid-column: span 8; }
    .panel { grid-column: span 4; }
    .panel.full { grid-column: 1 / -1; }
    @media (max-width: 1000px) {
      .panel, .panel.wide { grid-column: 1 / -1; }
    }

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
    .muted { color: var(--cmp-text-muted); }
    .stack { display: flex; flex-direction: column; }
    .stack span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
  `],
})
export class StudentPerformanceTab implements OnChanges {

  /** The record, already read by the page. */
  @Input({ required: true }) record!: StudentRecord;

  private readonly translations = inject(TranslationService);

  /** Attendance month by month, where the register holds any month at all. */
  trendConfig: CampusChart | null = null;

  /** The marks, by course, where any have been published. */
  courseConfig: CampusChart | null = null;

  /** Passed against failed, with the count in the hole. */
  outcomeConfig: CampusChart | null = null;

  /**
   * Builds the three charts when the record arrives, and not again.
   *
   * <p>Chart.js is handed a configuration object; a fresh one on every
   * change-detection pass would restart all three animations whenever
   * anything on the page moved.
   */
  ngOnChanges(): void {
    this.trendConfig = this.buildTrend();
    this.courseConfig = this.buildByCourse();
    this.outcomeConfig = this.buildOutcome();
  }

  private buildTrend(): CampusChart | null {
    const months = this.record.attendanceByMonth.filter((month) => month.percentage !== null);
    if (months.length === 0) {
      return null;
    }

    const points: Point[] = months.map((month) => ({
      label: this.monthLabel(month.month),
      value: month.percentage as number,
      note: `${month.attended} / ${month.held} \u00b7 ${month.percentage}%`,
    }));
    /* Against 100, not against their own best month: a rate read on its own
       scale makes 60% look like a full column. */
    return lineChart(points, { max: 100, suffix: '%' });
  }

  private buildByCourse(): CampusChart | null {
    const scored = this.scoredCourses();
    if (scored.length === 0) {
      return null;
    }

    const points: Point[] = scored.map((course) => ({
      label: course.courseCode ?? '\u2014',
      value: course.percentage as number,
      note: `${course.courseTitle ?? ''} \u00b7 ${course.percentage}%`,
    }));
    /* Across rather than up: a course code is a word, and eight of them on an
       upright axis is eight rotated labels. */
    return barChart(points, { horizontal: true, max: 100, suffix: '%' });
  }

  private buildOutcome(): CampusChart | null {
    const summary = this.record.summary;
    const decided = summary.coursesPassed + summary.coursesFailed;
    if (decided === 0) {
      return null;
    }

    const points: Point[] = [
      {
        label: this.translations.translate('CI_STUDENT_PERF_PASSED'),
        value: summary.coursesPassed,
      },
      {
        label: this.translations.translate('CI_STUDENT_PERF_FAILED'),
        value: summary.coursesFailed,
      },
    ];
    /* A pass and a failure are a state, not two categories, so they take the
       green and the red the rest of the product uses for that. */
    return doughnutChart(points, {
      figure: `${decided}`,
      caption: this.translations.translate('CI_STUDENT_PERF_OUTCOME_CENTRE'),
    }, { colours: [token('--cmp-series-3'), token('--cmp-series-8')] });
  }

  /** Tall enough for its bars, because a horizontal chart grows downward. */
  courseHeight(): number {
    return Math.max(160, Math.min(420, 56 + this.scoredCourses().length * 34));
  }

  trendSummary(): string[] {
    return this.record.attendanceByMonth
      .filter((month) => month.percentage !== null)
      .map((month) => `${this.monthLabel(month.month)}: ${month.attended} / ${month.held}`);
  }

  courseSummary(): string[] {
    return this.scoredCourses().map((course) => `${course.courseCode}: ${course.percentage}%`);
  }

  outcomeSummary(): string[] {
    const summary = this.record.summary;
    return [
      `${this.translations.translate('CI_STUDENT_PERF_PASSED')}: ${summary.coursesPassed}`,
      `${this.translations.translate('CI_STUDENT_PERF_FAILED')}: ${summary.coursesFailed}`,
    ];
  }

  private scoredCourses(): StudentCourseRow[] {
    return this.record.courses.filter((course) => course.percentage !== null);
  }

  /**
   * `2026-03` as a month a reader recognises.
   *
   * <p>Built from the parts rather than parsed as a date, because
   * `new Date('2026-03')` is read as UTC midnight and shows as February in
   * any timezone west of Greenwich.
   */
  private monthLabel(month: string): string {
    const parts = month.split('-');
    if (parts.length !== 2) {
      return month;
    }
    const date = new Date(Number(parts[0]), Number(parts[1]) - 1, 1);
    return date.toLocaleDateString(undefined, { month: 'short', year: '2-digit' });
  }
}
