import { ChangeDetectionStrategy, Component, Input, OnInit, computed, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import {
  StaffExpertise, StaffPerformance, StaffPerformanceSummary,
} from '../../../core/models/campus.models';
import { ButtonComponent } from '../../../ui/button.component';
import { ChartComponent } from '../../../ui/chart.component';
import {
  CampusChart, Point, barChart, doughnutChart, radarChart, seriesColour,
} from '../../../ui/chart-theme';
import { IconComponent } from '../../../ui/icon.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { ToastService } from '../../../ui/toast.service';
import { StaffService } from '../staff.service';

/**
 * How this person's teaching is going, in five charts and one reading.
 *
 * <p>Every figure is derived from the records on the same screen's other tabs
 * - the timetable, the offerings, the marks, the feedback - so a reader can
 * follow any of them back to the rows behind it. Nothing here is a stored
 * total, and nothing is a sample.
 *
 * <p>Where there is no data the panel says so in its own words rather than
 * drawing an empty chart: a teacher with no feedback is not a teacher rated
 * zero, and a chart cannot say the difference.
 *
 * <p>The chart configurations are computed from the loaded figures and cached
 * by the signal graph, so a redraw happens when the figures change and at no
 * other time. Building them in the template would hand the canvas a new
 * object on every change-detection pass, and the charts would animate from
 * scratch whenever anything on the page moved.
 */
@Component({
  selector: 'cmp-staff-performance-tab',
  standalone: true,
  imports: [
    ButtonComponent, ChartComponent, IconComponent, StatePanelComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <div class="board">

          <!-- What students said. The headline figure first, then how the
               answers were spread, because an average of 4 means something
               different when everybody said 4 than when half said 5 and half
               said 3. -->
          <section class="panel rating">
            <header>
              <h3>{{ 'CI_PERF_RATING_TITLE' | t }}</h3>
              <span class="note">{{ 'CI_PERF_RATING_NOTE' | t }}</span>
            </header>

            @if (figures().rating.responses === 0) {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_PERF_RATING_EMPTY' | t }}
              </p>
            } @else {
              <div class="score">
                <div class="big">
                  <span class="value">{{ figures().rating.overall }}</span>
                  <span class="outof">/ 5</span>
                </div>
                <div class="stars" [attr.aria-label]="starsLabel()">
                  @for (star of stars(); track $index) {
                    <cmp-icon [name]="star ? 'check-circle-bold' : 'info'" [size]="15"
                              [class]="star ? 'on' : 'off'" />
                  }
                  <span class="responses">{{ responsesLabel() }}</span>
                </div>
              </div>

              @if (distributionChart(); as config) {
                <cmp-chart
                  [config]="config"
                  [height]="146"
                  [ariaLabel]="'CI_PERF_RATING_SPREAD' | t"
                  [summary]="distributionSummary()"
                />
              }
            }
          </section>

          <!-- The five things students were actually asked. A shape rather
               than five bars: what a reader wants to know is whether somebody
               is even across them, and an uneven pentagon says that at a
               glance where five numbers do not. -->
          <section class="panel">
            <header>
              <h3>{{ 'CI_PERF_CRITERIA_TITLE' | t }}</h3>
              <span class="note">{{ 'CI_PERF_CRITERIA_NOTE' | t }}</span>
            </header>

            @if (criteriaChart(); as config) {
              <cmp-chart
                [config]="config"
                [height]="208"
                [ariaLabel]="'CI_PERF_CRITERIA_TITLE' | t"
                [summary]="criteriaSummary()"
              />
            } @else {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_PERF_RATING_EMPTY' | t }}
              </p>
            }
          </section>

          <!-- The week as the published timetable has it. -->
          <section class="panel">
            <header>
              <h3>{{ 'CI_PERF_WEEK_TITLE' | t }}</h3>
              <span class="note">{{ weekNote() }}</span>
            </header>

            @if (weekChart(); as config) {
              <cmp-chart
                [config]="config"
                [height]="186"
                [ariaLabel]="'CI_PERF_WEEK_TITLE' | t"
                [summary]="weekSummary()"
              />
            } @else {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_PERF_WEEK_EMPTY' | t }}
              </p>
            }

            <!-- What the register says actually happened, beside what the
                 timetable planned. -->
            @if (figures().sessions.sessionsTaken > 0) {
              <p class="footnote">
                <strong>{{ figures().sessions.sessionsTaken }}</strong> {{ 'CI_PERF_SESSIONS_TAKEN' | t }}
                @if (figures().sessions.attendancePercentage !== null) {
                  · <strong>{{ figures().sessions.attendancePercentage }}%</strong>
                  {{ 'CI_PERF_SESSIONS_ATTENDANCE' | t }}
                }
              </p>
            }
          </section>

          <!-- What they teach, by share of the week. -->
          <section class="panel wide">
            <header>
              <h3>{{ 'CI_PERF_SUBJECTS_TITLE' | t }}</h3>
              <span class="note">{{ 'CI_PERF_SUBJECTS_NOTE' | t }}</span>
            </header>

            @if (subjectChart(); as config) {
              <div class="split">
                <cmp-chart
                  class="ring"
                  [config]="config"
                  [height]="168"
                  [ariaLabel]="'CI_PERF_SUBJECTS_TITLE' | t"
                />
                <!-- The legend, and the table view the palette's contrast
                     warning calls for: every slice named, with its figure. -->
                <ul class="subjects">
                  @for (subject of figures().subjects; track subject.courseCode) {
                    <li>
                      <span class="dot" [style.background]="colourFor($index)"></span>
                      <span class="name">
                        <strong>{{ subject.courseTitle }}</strong>
                        <small>{{ subject.courseCode }} · {{ studentsLabel(subject.students) }}</small>
                      </span>
                      <span class="figure">{{ subject.hoursPerWeek }}h</span>
                    </li>
                  }
                </ul>
              </div>
            } @else {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_PERF_SUBJECTS_EMPTY' | t }}
              </p>
            }
          </section>

          <!-- How those courses did. Pass rate against 100, so a good course
               and a bad one are read on the same scale. -->
          <section class="panel wide">
            <header>
              <h3>{{ 'CI_PERF_OUTCOMES_TITLE' | t }}</h3>
              <span class="note">{{ 'CI_PERF_OUTCOMES_NOTE' | t }}</span>
            </header>

            @if (outcomeChart(); as config) {
              <cmp-chart
                [config]="config"
                [height]="outcomeHeight()"
                [ariaLabel]="'CI_PERF_OUTCOMES_TITLE' | t"
                [summary]="outcomeSummary()"
              />
              <ul class="outcomes">
                @for (outcome of figures().outcomes; track outcome.courseCode) {
                  <li>
                    <span class="name">
                      <strong>{{ outcome.courseCode }}</strong>
                      <small>{{ outcome.courseTitle }}</small>
                    </span>
                    <span class="figure">{{ averageLabel(outcome.averagePercentage) }}</span>
                    <span class="count">{{ resultsLabel(outcome.results) }}</span>
                  </li>
                }
              </ul>
            } @else {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_PERF_OUTCOMES_EMPTY' | t }}
              </p>
            }
          </section>

          <!--
            The write-up a report opens with. Five sentences the assistant
            wrote from the figures above, in the parts a report template
            places separately. Asked for, never automatic.
          -->
          <section class="panel ai">
            <header>
              <h3>
                <cmp-icon name="file-text-bold" [size]="16" />
                {{ 'CI_PERF_SUMMARY_TITLE' | t }}
              </h3>
              <span class="note">{{ 'CI_PERF_SUMMARY_NOTE' | t }}</span>
            </header>

            @if (summary(); as written) {
              <div class="reading">
                <p class="headline">{{ written.summary }}</p>

                <dl class="parts">
                  @if (written.teaching) {
                    <dt>{{ 'CI_PERF_SUMMARY_TEACHING' | t }}</dt>
                    <dd>{{ written.teaching }}</dd>
                  }
                  @if (written.students) {
                    <dt>{{ 'CI_PERF_SUMMARY_STUDENTS' | t }}</dt>
                    <dd>{{ written.students }}</dd>
                  }
                  @if (written.results) {
                    <dt>{{ 'CI_PERF_SUMMARY_RESULTS' | t }}</dt>
                    <dd>{{ written.results }}</dd>
                  }
                  @if (written.recommendation) {
                    <dt>{{ 'CI_PERF_SUMMARY_NEXT' | t }}</dt>
                    <dd>{{ written.recommendation }}</dd>
                  }
                </dl>

                @if (written.evidence.length > 0) {
                  <p class="evidence">
                    {{ 'CI_PERF_EVIDENCE' | t }} {{ written.evidence.join(' \u00b7 ') }}
                  </p>
                }
              </div>
            } @else {
              <p class="prompt">{{ 'CI_PERF_SUMMARY_PROMPT' | t }}</p>
            }

            <div class="actions">
              <cmp-button variant="secondary" size="sm" [busy]="summarising()" (click)="summarise()">
                <cmp-icon name="sparkle" [size]="14" />
                {{ (summary() ? 'CI_PERF_SUMMARY_AGAIN' : 'CI_PERF_SUMMARY_RUN') | t }}
              </cmp-button>
            </div>
          </section>

          <!-- The assistant's reading. Asked for, never automatic, and
               labelled as generated beside the evidence it rests on. -->
          <section class="panel ai">
            <header>
              <h3>
                <cmp-icon name="robot-bold" [size]="16" />
                {{ 'CI_PERF_EXPERTISE_TITLE' | t }}
              </h3>
              <span class="note">{{ 'CI_PERF_EXPERTISE_NOTE' | t }}</span>
            </header>

            @if (expertise(); as reading) {
              <div class="reading">
                <div class="level">
                  <span class="chip">{{ levelKeyFor(reading.level) | t }}</span>
                  <p class="headline">{{ reading.headline }}</p>
                </div>

                @if (reading.strengths.length > 0) {
                  <div class="list">
                    <h4>{{ 'CI_PERF_STRENGTHS' | t }}</h4>
                    <ul>
                      @for (item of reading.strengths; track item) {
                        <li><cmp-icon name="check-circle-bold" [size]="14" /> {{ item }}</li>
                      }
                    </ul>
                  </div>
                }

                @if (reading.development.length > 0) {
                  <div class="list">
                    <h4>{{ 'CI_PERF_DEVELOPMENT' | t }}</h4>
                    <ul>
                      @for (item of reading.development; track item) {
                        <li><cmp-icon name="chevron-right" [size]="14" /> {{ item }}</li>
                      }
                    </ul>
                  </div>
                }

                @if (reading.evidence.length > 0) {
                  <p class="evidence">
                    {{ 'CI_PERF_EVIDENCE' | t }} {{ reading.evidence.join(' · ') }}
                  </p>
                }
              </div>
            } @else {
              <p class="prompt">{{ 'CI_PERF_EXPERTISE_PROMPT' | t }}</p>
            }

            <div class="actions">
              <cmp-button variant="secondary" size="sm" [busy]="assessing()" (click)="assess()">
                <cmp-icon name="sparkle" [size]="14" />
                {{ (expertise() ? 'CI_PERF_EXPERTISE_AGAIN' : 'CI_PERF_EXPERTISE_RUN') | t }}
              </cmp-button>
            </div>
          </section>
        </div>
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
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    /* Twelve columns with explicit spans rather than auto-fit: auto-fit packs
       panels by whatever happens to fit, which is what left a chart alone on
       a row with a hole beside it. The rating leads because it answers the
       question people open this tab for. */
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
      /* Panels sharing a row end level with each other, whatever is in them. */
      height: 100%;
      min-width: 0;
    }
    .panel.wide { grid-column: span 6; }
    .panel.ai { grid-column: span 12; }

    /* Below the breakpoint the panels halve, then stack: three chart columns
       in a 900px pane is what squeezed them. */
    @media (max-width: 1240px) {
      .panel { grid-column: span 6; }
    }
    @media (max-width: 860px) {
      .panel, .panel.wide { grid-column: span 12; }
    }

    /* The chart takes the room the header and the figures do not, so two
       panels side by side have their baselines in the same place. Inside a
       split the chart shares a row with a legend instead, and pushing it
       down would open a hand's width of nothing under the heading. */
    .panel > cmp-chart { margin-top: auto; }
    .split cmp-chart { margin-top: 0; }

    header {
      display: flex; align-items: baseline; justify-content: space-between; gap: var(--cmp-s3);
      min-height: 24px;
    }
    h3 {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text);
    }
    .note { font: var(--cmp-caption); color: var(--cmp-text-muted); text-align: right; }

    /* Centred in whatever room the panel has, so an empty panel beside a full
       one reads as deliberate rather than as a chart that failed to draw. */
    .empty {
      flex: 1;
      display: flex; align-items: center; justify-content: center; gap: var(--cmp-s2);
      margin: 0; padding: var(--cmp-s4) 0;
      text-align: center;
      font: var(--cmp-small); color: var(--cmp-text-muted);
    }

    .score { display: flex; align-items: baseline; gap: var(--cmp-s4); flex-wrap: wrap; }
    .big { display: flex; align-items: baseline; gap: var(--cmp-s1); }
    .big .value { font-size: 38px; font-weight: 600; line-height: 1; color: var(--cmp-text); }
    .big .outof { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .stars { display: flex; align-items: center; gap: 2px; }
    .stars cmp-icon.on { color: var(--statusWarning); }
    .stars cmp-icon.off { color: var(--cmp-border); }
    .stars .responses { margin-left: var(--cmp-s2); font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .footnote { margin: 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .footnote strong { color: var(--cmp-text); }

    /* The ring and its legend share the row and both shrink; the ring keeps
       a floor so it never collapses to a line. */
    .split { display: flex; align-items: flex-start; gap: var(--cmp-s4); flex-wrap: wrap; }
    .split .ring { flex: 1 1 180px; min-width: 160px; }

    .subjects, .outcomes { list-style: none; margin: 0; padding: 0;
      display: flex; flex-direction: column; gap: var(--cmp-s2); }
    /* Only the list beside the ring takes a share of the row. The same
       basis on a list stacked under a chart would be read as a height, and
       a one-line list would reserve 220px of nothing. */
    .split .subjects { flex: 1 1 220px; min-width: 200px; }
    .outcomes { flex: none; }
    .subjects li { display: flex; align-items: center; gap: var(--cmp-s2); }
    .dot { width: 9px; height: 9px; border-radius: 50%; flex: none; }
    .subjects .name, .outcomes .name { flex: 1; min-width: 0; display: flex; flex-direction: column; line-height: 1.2; }
    .subjects strong, .outcomes strong { font: var(--cmp-body-strong); }
    .subjects small, .outcomes small { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .subjects .figure, .outcomes .figure { font: var(--cmp-small); color: var(--cmp-text); font-variant-numeric: tabular-nums; }
    .outcomes { margin-top: var(--cmp-s2); }
    .outcomes li { display: grid; grid-template-columns: minmax(0, 1fr) 64px 84px; align-items: center; gap: var(--cmp-s2); }
    .outcomes .count { font: var(--cmp-caption); color: var(--cmp-text-muted); text-align: right; }

    .reading { display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .level { display: flex; align-items: baseline; gap: var(--cmp-s3); flex-wrap: wrap; }
    .chip {
      padding: 2px var(--cmp-s2);
      border-radius: 999px;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-caption); font-weight: 600; letter-spacing: .02em;
    }
    .headline { margin: 0; font: var(--cmp-body); color: var(--cmp-text); }
    .list h4 { margin: 0 0 var(--cmp-s1); font: var(--cmp-caption); color: var(--cmp-text-muted); font-weight: 600; }
    .list ul { list-style: none; margin: 0; padding: 0; display: flex; flex-wrap: wrap; gap: var(--cmp-s2) var(--cmp-s4); }
    .list li { display: flex; align-items: center; gap: var(--cmp-s1); font: var(--cmp-small); color: var(--cmp-text); }
    .evidence { margin: 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }

    /* The report's paragraphs, each under the heading a template would give
       it, so what the screen shows and what a document would hold line up. */
    .parts { display: grid; grid-template-columns: 120px minmax(0, 1fr); gap: var(--cmp-s2) var(--cmp-s4); margin: 0; }
    .parts dt { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .parts dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    @media (max-width: 760px) {
      .parts { grid-template-columns: 1fr; gap: 2px; }
      .parts dd { margin-bottom: var(--cmp-s2); }
    }
    .prompt { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .actions { display: flex; justify-content: flex-start; margin-top: var(--cmp-s1); }
  `],
})
export class StaffPerformanceTab implements OnInit {

  /** The person whose figures to show. */
  @Input({ required: true }) staffPublicId!: string;

  private readonly staff = inject(StaffService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  readonly state = signal<AsyncState<StaffPerformance>>({ status: 'idle' });

  /** The assistant's reading, once somebody has asked for one. */
  readonly expertise = signal<StaffExpertise | null>(null);
  readonly assessing = signal(false);

  /** The written summary, once somebody has asked for one. */
  readonly summary = signal<StaffPerformanceSummary | null>(null);
  readonly summarising = signal(false);

  /** The figures, or null while they are on their way. */
  private readonly performance = computed<StaffPerformance | null>(() => {
    const current = this.state();
    return current.status === 'loaded' ? current.value : null;
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.performance(this.staffPublicId).subscribe({
      next: (performance) => this.state.set(loaded(performance)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  figures(): StaffPerformance {
    const current = this.performance();
    if (current === null) {
      throw new Error('The figures are read only once they have loaded.');
    }
    return current;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  // ---- The rating ---------------------------------------------------------

  /** Five booleans, one per star, rounded to the nearest whole one. */
  stars(): boolean[] {
    const overall = this.figures().rating.overall ?? 0;
    return [1, 2, 3, 4, 5].map((star) => star <= Math.round(overall));
  }

  starsLabel(): string {
    return `${this.figures().rating.overall} / 5`;
  }

  responsesLabel(): string {
    const responses = this.figures().rating.responses;
    return `${responses} ${this.translations.translate('CI_PERF_RESPONSES')}`;
  }

  /**
   * How many students gave each whole-star score.
   *
   * <p>Drawn across and best-first: five short rows read top to bottom like
   * the list they are, and the eye lands on five stars rather than on one.
   */
  readonly distributionChart = computed<CampusChart | null>(() => {
    const rating = this.performance()?.rating;
    if (!rating || rating.responses === 0) {
      return null;
    }

    const points: Point[] = [...rating.distribution]
      .sort((left, right) => right.stars - left.stars)
      .map((entry) => ({
        label: `${entry.stars}★`,
        value: entry.responses,
        note: `${entry.responses} ${this.translations.translate('CI_PERF_RESPONSES')}`,
      }));

    return barChart(points, { horizontal: true });
  });

  distributionSummary(): string[] {
    const rating = this.performance()?.rating;
    if (!rating) {
      return [];
    }
    return rating.distribution.map(
      (entry) => `${entry.stars}★: ${entry.responses} ${this.translations.translate('CI_PERF_RESPONSES')}`,
    );
  }

  /** The five things students were asked, each out of five. */
  private criteria(): { key: string; value: number }[] {
    const rating = this.performance()?.rating;
    if (!rating || rating.responses === 0) {
      return [];
    }

    const parts: [string, number | null][] = [
      ['CI_PERF_CRITERION_TEACHING', rating.teaching],
      ['CI_PERF_CRITERION_CLARITY', rating.clarity],
      ['CI_PERF_CRITERION_ENGAGEMENT', rating.engagement],
      ['CI_PERF_CRITERION_FAIRNESS', rating.fairness],
      ['CI_PERF_CRITERION_AVAILABILITY', rating.availability],
    ];

    return parts
      .filter((part): part is [string, number] => part[1] !== null)
      .map(([key, value]) => ({ key, value }));
  }

  /**
   * The five criteria as a shape.
   *
   * <p>Three or fewer axes is a triangle, which says nothing a bar chart does
   * not say better, so below that the panel falls back to bars.
   */
  readonly criteriaChart = computed<CampusChart | null>(() => {
    const criteria = this.criteria();
    if (criteria.length === 0) {
      return null;
    }

    const points: Point[] = criteria.map((criterion) => ({
      label: this.translations.translate(criterion.key),
      value: criterion.value,
    }));

    return criteria.length >= 4 ? radarChart(points, 5) : barChart(points, { max: 5 });
  });

  criteriaSummary(): string[] {
    return this.criteria().map(
      (criterion) => `${this.translations.translate(criterion.key)}: ${criterion.value} / 5`,
    );
  }

  // ---- The week -----------------------------------------------------------

  readonly weekChart = computed<CampusChart | null>(() => {
    const week = this.performance()?.weeklyLoad ?? [];
    if (week.length === 0 || week.every((day) => day.hours === 0)) {
      return null;
    }

    const points: Point[] = week.map((day) => ({
      label: this.translations.translate(`CI_DAY_${day.day}`).slice(0, 3),
      value: day.hours,
      note: `${day.hours}h · ${day.periods} ${this.translations.translate('CI_PERF_PERIODS')}`,
    }));

    return barChart(points, { suffix: 'h' });
  });

  weekSummary(): string[] {
    return (this.performance()?.weeklyLoad ?? []).map(
      (day) => `${this.translations.translate(`CI_DAY_${day.day}`)}: ${day.hours}h`,
    );
  }

  /** The week's total, so the chart has a figure beside it. */
  weekNote(): string {
    const hours = this.figures().weeklyLoad.reduce((total, day) => total + day.hours, 0);
    const rounded = Math.round(hours * 10) / 10;
    return `${rounded}h ${this.translations.translate('CI_PERF_WEEK_TOTAL')}`;
  }

  // ---- The subjects -------------------------------------------------------

  readonly subjectChart = computed<CampusChart | null>(() => {
    const subjects = this.performance()?.subjects ?? [];
    if (subjects.length === 0) {
      return null;
    }

    const points: Point[] = subjects.map((subject) => ({
      label: subject.courseCode,
      value: subject.hoursPerWeek,
      note: `${subject.courseTitle} · ${subject.hoursPerWeek}h`,
    }));

    const hours = subjects.reduce((total, subject) => total + subject.hoursPerWeek, 0);

    /* Hours in the middle, not the number of courses: the ring is drawn in
       hours, and a different unit in its centre reads as a contradiction. */
    return doughnutChart(points, {
      figure: `${Math.round(hours * 10) / 10}h`,
      caption: this.translations.translate('CI_PERF_WEEK_TOTAL'),
    }, { suffix: 'h' });
  });

  colourFor(index: number): string {
    return seriesColour(index);
  }

  studentsLabel(students: number): string {
    return `${students} ${this.translations.translate('CI_PERF_STUDENTS')}`;
  }

  // ---- The outcomes -------------------------------------------------------

  /** Pass rate per course, read against 100 rather than against the best course. */
  readonly outcomeChart = computed<CampusChart | null>(() => {
    const outcomes = (this.performance()?.outcomes ?? [])
      .filter((outcome) => outcome.passPercentage !== null);

    if (outcomes.length === 0) {
      return null;
    }

    const points: Point[] = outcomes.map((outcome) => ({
      label: outcome.courseCode,
      value: outcome.passPercentage ?? 0,
      note: `${outcome.courseTitle} · ${outcome.results} ${this.translations.translate('CI_PERF_MARKS')}`,
    }));

    return barChart(points, { horizontal: true, max: 100, suffix: '%' });
  });

  /** Tall enough for its own rows and no taller: a bar is 18px and a gap 14. */
  outcomeHeight(): number {
    const rows = (this.performance()?.outcomes ?? [])
      .filter((outcome) => outcome.passPercentage !== null).length;
    return Math.max(96, rows * 34 + 28);
  }

  outcomeSummary(): string[] {
    return (this.performance()?.outcomes ?? []).map(
      (outcome) => `${outcome.courseCode}: ${outcome.passPercentage ?? 0}%`,
    );
  }

  averageLabel(average: number | null): string {
    return average === null ? '—' : `${average}%`;
  }

  resultsLabel(results: number): string {
    return `${results} ${this.translations.translate('CI_PERF_MARKS')}`;
  }

  // ---- The assistant ------------------------------------------------------

  /**
   * Asks the assistant to read the figures above.
   *
   * <p>Never automatic. A reading of a colleague is written only because
   * somebody asked for it, and the result says plainly that it was generated.
   */
  assess(): void {
    this.assessing.set(true);
    this.staff.expertise(this.staffPublicId).subscribe({
      next: (reading) => {
        this.assessing.set(false);
        this.expertise.set(reading);
      },
      error: (error: Error) => {
        this.assessing.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  levelKeyFor(level: string): string {
    return `CI_EXPERTISE_${level}`;
  }

  /**
   * Asks the assistant to write the term up.
   *
   * <p>Never automatic, and never stored. The figures underneath it change
   * every week, and a summary kept on the record would go on describing a
   * term that has moved on.
   */
  summarise(): void {
    this.summarising.set(true);
    this.staff.performanceSummary(this.staffPublicId).subscribe({
      next: (written) => {
        this.summarising.set(false);
        this.summary.set(written);
      },
      error: (error: Error) => {
        this.summarising.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }
}
