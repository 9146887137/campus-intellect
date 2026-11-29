import { ChangeDetectionStrategy, Component, Input, OnInit, computed, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import {
  AttendancePerformance,
  ExamPerformance,
  TeacherWorkload,
  TeachingWorkload,
} from '../../../core/models/campus.models';
import { CampusChart, Point, barChart, doughnutChart, lineChart, token } from '../../../ui/chart-theme';
import { ChartComponent } from '../../../ui/chart.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { DepartmentAnalyticsService } from '../department-analytics.service';

/**
 * How the department is doing: results, attendance over time, grades and what
 * its teachers are carrying.
 *
 * <p>Three calls, not one, because the three answer different questions and a
 * screen should be able to show any of them when another fails. They are
 * fetched together here only because this tab shows all three.
 *
 * <p>Every figure is counted from the department's own records. A department
 * with nothing recorded yet shows that plainly rather than an empty chart
 * dressed up as a result.
 *
 * <p>The charts are built by the shared chart theme, which is also what the
 * staff dashboard draws with: a bar means the same thing, and is the same
 * colour, wherever this product shows one.
 */
@Component({
  selector: 'cmp-department-performance-tab',
  standalone: true,
  imports: [ChartComponent, StatePanelComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="board">

      <!-- Results. The ring says how the published marks split; the figure in
           it is the rate those two numbers come to. -->
      <section class="panel">
        <header>
          <div>
            <h3>{{ 'CI_PERF_EXAM_TITLE' | t }}</h3>
            <p>{{ 'CI_PERF_EXAM_SUBTITLE' | t }}</p>
          </div>
        </header>

        @switch (exam().status) {
          @case ('loaded') {
            @if (resultChart(); as config) {
              <cmp-chart
                [config]="config"
                [height]="188"
                [ariaLabel]="'CI_PERF_EXAM_TITLE' | t"
                [summary]="resultSummary()"
              />
              <ul class="legend">
                <li>
                  <span class="dot pass"></span>
                  {{ 'CI_PERF_PASSED' | t }}
                  <strong>{{ results().passed }}</strong>
                </li>
                <li>
                  <span class="dot fail"></span>
                  {{ 'CI_PERF_FAILED' | t }}
                  <strong>{{ results().failed }}</strong>
                </li>
              </ul>
              @if (results().averagePercentage !== null) {
                <p class="note">
                  {{ 'CI_PERF_AVERAGE' | t }} <strong>{{ results().averagePercentage }}%</strong>
                </p>
              }
            } @else {
              <p class="note">{{ 'CI_PERF_EXAM_EMPTY' | t }}</p>
            }
          }
          @case ('failed') {
            <cmp-state-panel mode="failed" [message]="examFailure()" (retry)="loadExam()" />
          }
          @default { <cmp-state-panel mode="loading" /> }
        }
      </section>

      <!-- Attendance month by month. A line, because the question is which
           way it is going, and a row of bars answers that badly. -->
      <section class="panel wide">
        <header>
          <div>
            <h3>{{ 'CI_PERF_ATTENDANCE_TITLE' | t }}</h3>
            <p>{{ 'CI_PERF_ATTENDANCE_SUBTITLE' | t }}</p>
          </div>
          @if (attendance().status === 'loaded' && marks().overallRate !== null) {
            <span class="headline">{{ marks().overallRate }}%</span>
          }
        </header>

        @switch (attendance().status) {
          @case ('loaded') {
            @if (attendanceChart(); as config) {
              <cmp-chart
                [config]="config"
                [height]="208"
                [ariaLabel]="'CI_PERF_ATTENDANCE_TITLE' | t"
                [summary]="attendanceSummary()"
              />
              @if (marks().studentsTracked > 0) {
                <p class="note">
                  <strong>{{ marks().studentsBelowThreshold }}</strong>
                  {{ 'CI_PERF_BELOW_THRESHOLD' | t }} {{ marks().studentsTracked }}
                </p>
              }
            } @else {
              <p class="note">{{ 'CI_PERF_ATTENDANCE_EMPTY' | t }}</p>
            }
          }
          @case ('failed') {
            <cmp-state-panel mode="failed" [message]="attendanceFailure()" (retry)="loadAttendance()" />
          }
          @default { <cmp-state-panel mode="loading" /> }
        }
      </section>

      <!-- The grade spread. Where the marks actually landed, which a pass
           rate on its own cannot say. -->
      @if (gradeChart(); as config) {
        <section class="panel half">
          <header>
            <div>
              <h3>{{ 'CI_PERF_GRADES_TITLE' | t }}</h3>
              <p>{{ 'CI_PERF_GRADES_SUBTITLE' | t }}</p>
            </div>
          </header>

          <cmp-chart
            [config]="config"
            [height]="200"
            [ariaLabel]="'CI_PERF_GRADES_TITLE' | t"
            [summary]="gradeSummary()"
          />
        </section>
      }

      <!-- What each course did. Across, because course codes are words and a
           word under a vertical bar is a word on its side. -->
      <section class="panel half">
        <header>
          <div>
            <h3>{{ 'CI_PERF_COURSES_TITLE' | t }}</h3>
            <p>{{ 'CI_PERF_COURSES_SUBTITLE' | t }}</p>
          </div>
        </header>

        @if (exam().status === 'loaded') {
          @if (courseChart(); as config) {
            <cmp-chart
              [config]="config"
              [height]="courseHeight()"
              [ariaLabel]="'CI_PERF_COURSES_TITLE' | t"
              [summary]="courseSummary()"
            />
            <ul class="courses">
              @for (course of results().courses; track course.courseCode) {
                <li>
                  <div class="who">
                    <span class="title">{{ course.courseTitle }}</span>
                    <span class="code">{{ course.courseCode }}</span>
                  </div>
                  <span class="rate">{{ course.passed }} / {{ course.results }}</span>
                </li>
              }
            </ul>
          } @else {
            <p class="note">{{ 'CI_PERF_COURSES_EMPTY' | t }}</p>
          }
        }
      </section>

      <!-- Who is carrying what. The bars are the hours; the chips say which
           band those hours fall in, so the colour is never the only thing
           saying somebody is overloaded. -->
      <section class="panel full">
        <header>
          <div>
            <h3>{{ 'CI_PERF_WORKLOAD_TITLE' | t }}</h3>
            <p>{{ 'CI_PERF_WORKLOAD_SUBTITLE' | t }}</p>
          </div>
          @if (workload().status === 'loaded' && load().averageUtilisation !== null) {
            <span class="headline">{{ load().averageUtilisation }}%</span>
          }
        </header>

        @switch (workload().status) {
          @case ('loaded') {
            @if (workloadChart(); as config) {
              <div class="split">
                <cmp-chart
                  class="bars"
                  [config]="config"
                  [height]="workloadHeight()"
                  [ariaLabel]="'CI_PERF_WORKLOAD_TITLE' | t"
                  [summary]="workloadSummary()"
                />
                <ul class="bands">
                  @for (teacher of load().teachers; track teacher.staffPublicId) {
                    <li>
                      <div class="who">
                        <span class="title">{{ teacher.employeeCode }}</span>
                        <span class="code">{{ teacher.designation || ('CI_PERF_NO_DESIGNATION' | t) }}</span>
                      </div>
                      <span class="rate">{{ hoursTitle(teacher) }}</span>
                      <cmp-status-chip [label]="bandKeyFor(teacher.band) | t" [tone]="bandToneFor(teacher.band)" />
                    </li>
                  }
                </ul>
              </div>
              <p class="note">
                {{ load().overloadedCount }} {{ 'CI_PERF_WORKLOAD_OVER' | t }} ·
                {{ load().underloadedCount }} {{ 'CI_PERF_WORKLOAD_LIGHT' | t }} ·
                {{ load().unassignedCount }} {{ 'CI_PERF_WORKLOAD_UNASSIGNED' | t }}
              </p>
            } @else {
              <p class="note">{{ 'CI_PERF_WORKLOAD_EMPTY' | t }}</p>
            }
          }
          @case ('failed') {
            <cmp-state-panel mode="failed" [message]="workloadFailure()" (retry)="loadWorkload()" />
          }
          @default { <cmp-state-panel mode="loading" /> }
        }
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    /* Twelve columns with stated spans. Auto-fit packs panels by whatever
       happens to fit, which leaves a chart alone on a row with a hole beside
       it as soon as the pane is a size nobody tested. */
    .board {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      gap: var(--cmp-s4);
      align-items: stretch;
    }
    .panel {
      grid-column: span 4;
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
      display: flex; flex-direction: column; gap: var(--cmp-s3);
      height: 100%; min-width: 0;
    }
    .panel.wide { grid-column: span 8; }
    .panel.half { grid-column: span 6; }
    .panel.full { grid-column: span 12; }

    @media (max-width: 1240px) {
      .panel, .panel.wide, .panel.half { grid-column: span 12; }
    }

    header { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--cmp-s4); }
    h3 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    header p { margin: 2px 0 0; font: var(--cmp-caption); font-weight: 400; color: var(--cmp-text-muted); }
    .headline { font: var(--cmp-display); color: var(--cmp-text); font-variant-numeric: tabular-nums; }
    .note { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }

    /* The chart sits at the bottom of the panel, so panels sharing a row put
       their charts on the same line whatever their headers say. */
    .panel cmp-chart { margin-top: auto; }

    .legend { list-style: none; margin: 0; padding: 0; display: flex; justify-content: center; gap: var(--cmp-s4); }
    .legend li { display: flex; align-items: center; gap: var(--cmp-s1); font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .legend strong { color: var(--cmp-text); font-variant-numeric: tabular-nums; }
    .dot { width: 9px; height: 9px; border-radius: 50%; }
    .dot.pass { background: var(--statusSuccess); }
    .dot.fail { background: var(--statusDanger); }

    .split { display: flex; gap: var(--cmp-s5); align-items: flex-start; flex-wrap: wrap; }
    .split .bars { flex: 1 1 320px; min-width: 260px; margin-top: 0; }
    .bands { flex: 1 1 320px; min-width: 260px; }

    .courses, .bands { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .courses li, .bands li { display: grid; grid-template-columns: minmax(0, 1fr) auto auto; align-items: center; gap: var(--cmp-s3); }
    .who { display: flex; flex-direction: column; min-width: 0; }
    .title { font: var(--cmp-body-strong); color: var(--cmp-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .code { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .rate { text-align: right; font: var(--cmp-small); color: var(--cmp-text); font-variant-numeric: tabular-nums; }
  `],
})
export class DepartmentPerformanceTab implements OnInit {

  /** The department being shown. */
  @Input({ required: true }) departmentPublicId!: string;

  /** How many months of attendance to chart. */
  @Input() months = 6;

  private readonly analytics = inject(DepartmentAnalyticsService);
  private readonly translations = inject(TranslationService);

  readonly exam = signal<AsyncState<ExamPerformance>>({ status: 'idle' });
  readonly attendance = signal<AsyncState<AttendancePerformance>>({ status: 'idle' });
  readonly workload = signal<AsyncState<TeachingWorkload>>({ status: 'idle' });

  ngOnInit(): void {
    this.loadExam();
    this.loadAttendance();
    this.loadWorkload();
  }

  loadExam(): void {
    this.exam.set(loading());
    this.analytics.examPerformance(this.departmentPublicId).subscribe({
      next: (performance) => this.exam.set(loaded(performance)),
      error: (error: Error) => this.exam.set(failed(error.message)),
    });
  }

  loadAttendance(): void {
    this.attendance.set(loading());
    this.analytics.attendancePerformance(this.departmentPublicId, this.months).subscribe({
      next: (performance) => this.attendance.set(loaded(performance)),
      error: (error: Error) => this.attendance.set(failed(error.message)),
    });
  }

  loadWorkload(): void {
    this.workload.set(loading());
    this.analytics.workload(this.departmentPublicId).subscribe({
      next: (load) => this.workload.set(loaded(load)),
      error: (error: Error) => this.workload.set(failed(error.message)),
    });
  }

  // ---- What loaded --------------------------------------------------------

  load(): TeachingWorkload {
    const current = this.workload();
    return current.status === 'loaded'
      ? current.value
      : { teachers: [], teacherCount: 0, assignedHoursTotal: 0, averageUtilisation: null,
          overloadedCount: 0, underloadedCount: 0, unassignedCount: 0 };
  }

  results(): ExamPerformance {
    const current = this.exam();
    return current.status === 'loaded'
      ? current.value
      : { resultsPublished: 0, passed: 0, failed: 0, passRate: null, averagePercentage: null, grades: [], courses: [] };
  }

  marks(): AttendancePerformance {
    const current = this.attendance();
    return current.status === 'loaded'
      ? current.value
      : { months: [], overallRate: null, studentsBelowThreshold: 0, studentsTracked: 0 };
  }

  examFailure(): string {
    const current = this.exam();
    return current.status === 'failed' ? current.message : '';
  }

  attendanceFailure(): string {
    const current = this.attendance();
    return current.status === 'failed' ? current.message : '';
  }

  workloadFailure(): string {
    const current = this.workload();
    return current.status === 'failed' ? current.message : '';
  }

  // ---- Results ------------------------------------------------------------

  /**
   * Passed and failed as a ring, with the rate in the middle.
   *
   * <p>Undecided results are left out, as the rate leaves them out: a mark
   * still being processed is not a failure.
   *
   * <p>Painted in the status colours rather than the series hues - a pass and
   * a failure are a state, and this product has one pair of colours for that.
   * The legend under the ring names both, so the colour is never the only
   * thing saying which is which.
   */
  readonly resultChart = computed<CampusChart | null>(() => {
    const current = this.exam();
    if (current.status !== 'loaded') {
      return null;
    }

    const results = current.value;
    if (results.passed + results.failed === 0) {
      return null;
    }

    const points: Point[] = [
      { label: this.translations.translate('CI_PERF_PASSED'), value: results.passed },
      { label: this.translations.translate('CI_PERF_FAILED'), value: results.failed },
    ];

    return doughnutChart(points, {
      figure: results.passRate === null ? '—' : `${results.passRate}%`,
      caption: this.translations.translate('CI_PERF_PASS_RATE'),
    }, {
      colours: [token('--statusSuccess'), token('--statusDanger')],
    });
  });

  resultSummary(): string[] {
    const results = this.results();
    return [
      `${this.translations.translate('CI_PERF_PASSED')}: ${results.passed}`,
      `${this.translations.translate('CI_PERF_FAILED')}: ${results.failed}`,
    ];
  }

  // ---- Attendance ---------------------------------------------------------

  readonly attendanceChart = computed<CampusChart | null>(() => {
    const current = this.attendance();
    if (current.status !== 'loaded' || current.value.months.length === 0) {
      return null;
    }

    const points: Point[] = current.value.months.map((month) => ({
      label: this.monthLabel(month.month),
      value: month.rate ?? 0,
      note: `${month.rate ?? 0}% · ${month.present} / ${month.marks}`,
    }));

    return lineChart(points, { max: 100, suffix: '%' });
  });

  attendanceSummary(): string[] {
    return this.marks().months.map(
      (month) => `${this.monthLabel(month.month)}: ${month.rate ?? 0}%`,
    );
  }

  // ---- Grades -------------------------------------------------------------

  /**
   * Where the marks landed.
   *
   * <p>Left in the order the server sends them, which is the grade order the
   * institution defined. Sorting by count would put a B beside an F.
   */
  readonly gradeChart = computed<CampusChart | null>(() => {
    const current = this.exam();
    if (current.status !== 'loaded' || current.value.grades.length === 0) {
      return null;
    }

    const points: Point[] = current.value.grades.map((grade) => ({
      label: grade.gradeCode,
      value: grade.count,
      note: `${grade.count} ${this.translations.translate('CI_PERF_RESULTS')}`,
    }));

    return barChart(points);
  });

  gradeSummary(): string[] {
    return this.results().grades.map((grade) => `${grade.gradeCode}: ${grade.count}`);
  }

  // ---- Courses ------------------------------------------------------------

  readonly courseChart = computed<CampusChart | null>(() => {
    const current = this.exam();
    if (current.status !== 'loaded' || current.value.courses.length === 0) {
      return null;
    }

    const points: Point[] = current.value.courses.map((course) => ({
      label: course.courseCode,
      value: course.passRate ?? 0,
      note: `${course.courseTitle} · ${course.passed} / ${course.results}`,
    }));

    return barChart(points, { horizontal: true, max: 100, suffix: '%' });
  });

  /** Tall enough for its own rows and no taller. */
  courseHeight(): number {
    return Math.max(96, this.results().courses.length * 34 + 28);
  }

  courseSummary(): string[] {
    return this.results().courses.map(
      (course) => `${course.courseCode}: ${course.passRate ?? 0}%`,
    );
  }

  // ---- Workload -----------------------------------------------------------

  /**
   * The hours each teacher is carrying, in the band's colour.
   *
   * <p>Hours rather than utilisation, so a teacher with no contracted load is
   * on the chart like everybody else. What their hours mean is the band, and
   * the band is written beside them as a chip.
   */
  readonly workloadChart = computed<CampusChart | null>(() => {
    const current = this.workload();
    if (current.status !== 'loaded' || current.value.teachers.length === 0) {
      return null;
    }

    const teachers = current.value.teachers;
    const points: Point[] = teachers.map((teacher) => ({
      label: teacher.employeeCode,
      value: teacher.assignedHoursPerWeek,
      note: `${this.hoursTitle(teacher)} · ${this.translations.translate(this.bandKeyFor(teacher.band))}`,
    }));

    return barChart(points, {
      horizontal: true,
      suffix: 'h',
      colours: teachers.map((teacher) => this.bandColour(teacher)),
    });
  });

  workloadHeight(): number {
    return Math.max(96, this.load().teachers.length * 32 + 28);
  }

  workloadSummary(): string[] {
    return this.load().teachers.map(
      (teacher) => `${teacher.employeeCode}: ${teacher.assignedHoursPerWeek}h`,
    );
  }

  /** The hours behind the bar, for a reader who wants the figures. */
  hoursTitle(teacher: TeacherWorkload): string {
    const contracted = teacher.contractedHoursPerWeek;
    return contracted === null
      ? `${teacher.assignedHoursPerWeek}h`
      : `${teacher.assignedHoursPerWeek} / ${contracted}h`;
  }

  private bandColour(teacher: TeacherWorkload): string {
    if (teacher.band === 'OVERLOADED') {
      return token('--statusDanger');
    }
    if (teacher.band === 'LIGHT' || teacher.band === 'UNASSIGNED') {
      return token('--statusWarning');
    }
    return token('--statusSuccess');
  }

  bandKeyFor(band: string): string {
    return `CI_PERF_BAND_${band}`;
  }

  bandToneFor(band: string): ChipTone {
    switch (band) {
      case 'OVERLOADED': return 'danger';
      case 'BALANCED': return 'success';
      case 'LIGHT': return 'warning';
      case 'UNASSIGNED': return 'info';
      default: return 'neutral';
    }
  }

  /**
   * "2026-03" as "Mar".
   *
   * <p>Built from the string rather than a Date, because the server sends a
   * month and parsing it as a date would move it across a timezone boundary.
   */
  private monthLabel(month: string): string {
    const index = Number(month.slice(5, 7)) - 1;
    const names = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return names[index] ?? month;
  }
}
