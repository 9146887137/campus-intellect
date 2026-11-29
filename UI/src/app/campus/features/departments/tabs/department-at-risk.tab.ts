import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { AtRiskStudents, RiskBand } from '../../../core/models/campus.models';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';
import { DepartmentAnalyticsService } from '../department-analytics.service';

/**
 * The students of this department who need someone to look at them.
 *
 * A list of people, not a figure. Whoever opens this has to ring somebody
 * afterwards, so every row carries the student's number, their programme, and
 * the reasons in words - "flagged" on its own is not something you can act on.
 *
 * Nothing here is predicted. A student is listed because of something already
 * recorded: attendance under the line, failures outstanding, fees past due.
 */
@Component({
  selector: 'cmp-department-at-risk-tab',
  standalone: true,
  imports: [StatePanelComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <div class="summary">
          <div class="figure">
            <span class="value">{{ risk().studentsAtRisk }}</span>
            <span class="label">
              {{ 'CI_RISK_OF' | t }} {{ risk().studentsConsidered }} {{ 'CI_RISK_CONSIDERED' | t }}
            </span>
          </div>
          <ul class="reasons">
            <li>
              <span class="count">{{ risk().flaggedForAttendance }}</span>
              {{ 'CI_RISK_BY_ATTENDANCE' | t }}
            </li>
            <li>
              <span class="count">{{ risk().flaggedForBacklogs }}</span>
              {{ 'CI_RISK_BY_BACKLOGS' | t }}
            </li>
            <li>
              <span class="count">{{ risk().flaggedForFees }}</span>
              {{ 'CI_RISK_BY_FEES' | t }}
            </li>
          </ul>
        </div>

        @if (risk().students.length === 0) {
          <p class="clear">
            {{ risk().studentsConsidered === 0 ? ('CI_RISK_NO_STUDENTS' | t) : ('CI_RISK_NONE' | t) }}
          </p>
        } @else {
          <ul class="students">
            @for (student of risk().students; track student.studentPublicId) {
              <li>
                <div class="who">
                  <span class="number">{{ student.admissionNumber }}</span>
                  <span class="programme">
                    {{ student.programName || '—' }}
                    @if (student.currentYearOfStudy) {
                      · {{ 'CI_STUDENTS_YEAR_PREFIX' | t }} {{ student.currentYearOfStudy }}
                    }
                  </span>
                </div>

                <ul class="why">
                  @for (reason of student.reasons; track reason) {
                    <li>{{ reason }}</li>
                  }
                </ul>

                <cmp-status-chip [label]="bandKeyFor(student.riskBand) | t" [tone]="bandToneFor(student.riskBand)" />
              </li>
            }
          </ul>
        }
      }
      @case ('failed') {
        <cmp-state-panel mode="failed" [message]="failureMessage()" (retry)="load()" />
      }
      @default { <cmp-state-panel mode="loading" /> }
    }
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    .summary {
      display: flex; align-items: center; gap: var(--cmp-s8);
      padding: var(--cmp-s4);
      margin-bottom: var(--cmp-s4);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
    }
    .figure { display: flex; flex-direction: column; }
    .figure .value { font: var(--cmp-display); color: var(--cmp-text); }
    .figure .label { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .reasons { list-style: none; margin: 0; padding: 0; display: flex; gap: var(--cmp-s6); flex-wrap: wrap; }
    .reasons li { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .reasons .count { font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); margin-right: var(--cmp-s1); }

    .students { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .students > li {
      display: grid;
      grid-template-columns: minmax(200px, 1fr) minmax(260px, 2fr) auto;
      align-items: start;
      gap: var(--cmp-s4);
      padding: var(--cmp-s3) var(--cmp-s4);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .who { display: flex; flex-direction: column; min-width: 0; }
    .number { font: var(--cmp-body-strong); color: var(--cmp-text); }
    .programme { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    /* The reasons are the point of the row, so they read as sentences rather
       than as a badge the reader has to decode. */
    .why { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 2px; }
    .why li { font: var(--cmp-small); color: var(--cmp-text-secondary); }

    .clear { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }
  `],
})
export class DepartmentAtRiskTab implements OnInit {

  /** The department whose students to examine. */
  @Input({ required: true }) departmentPublicId!: string;

  /** How many students to list. The totals still count them all. */
  @Input() limit = 20;

  private readonly analytics = inject(DepartmentAnalyticsService);

  readonly state = signal<AsyncState<AtRiskStudents>>({ status: 'idle' });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.analytics.atRiskStudents(this.departmentPublicId, this.limit).subscribe({
      next: (students) => this.state.set(loaded(students)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  risk(): AtRiskStudents {
    const current = this.state();
    return current.status === 'loaded'
      ? current.value
      : { students: [], studentsConsidered: 0, studentsAtRisk: 0,
          flaggedForAttendance: 0, flaggedForBacklogs: 0, flaggedForFees: 0 };
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  bandKeyFor(band: RiskBand): string {
    return `CI_RISK_BAND_${band}`;
  }

  bandToneFor(band: RiskBand): ChipTone {
    switch (band) {
      case 'HIGH': return 'danger';
      case 'MEDIUM': return 'warning';
      default: return 'neutral';
    }
  }
}
