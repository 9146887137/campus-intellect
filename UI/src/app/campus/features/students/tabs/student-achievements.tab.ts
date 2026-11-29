import { ChangeDetectionStrategy, Component, Input, OnChanges, inject } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import { StudentRecord } from '../../../core/models/campus.models';
import { IconComponent } from '../../../ui/icon.component';

/** One thing the records show to this student's credit. */
interface Merit {
  icon: string;
  title: string;
  detail: string;
}

/**
 * What the records show to this student's credit.
 *
 * <p>Nothing here is entered by hand, because nothing here is stored: the
 * institution keeps no table of awards, certificates or activities yet, so the
 * honest answer is what the academic records already prove - a distinction, a
 * term carried without a backlog, a course they never missed.
 *
 * <p>The panel says that about itself. A tab that showed an empty list would
 * read as "this student has achieved nothing", which is a different claim from
 * "the system does not hold that yet".
 */
@Component({
  selector: 'cmp-student-achievements-tab',
  standalone: true,
  imports: [IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header>
        <h3>{{ 'CI_STUDENT_ACHV_TITLE' | t }}</h3>
        <span class="note">{{ 'CI_STUDENT_ACHV_NOTE' | t }}</span>
      </header>

      @if (merits.length === 0) {
        <p class="empty">
          <cmp-icon name="inbox-empty" [size]="18" />
          {{ 'CI_STUDENT_ACHV_EMPTY' | t }}
        </p>
      } @else {
        <ul class="merits">
          @for (merit of merits; track $index) {
            <li>
              <cmp-icon [name]="merit.icon" [size]="18" />
              <div>
                <strong>{{ merit.title }}</strong>
                <span>{{ merit.detail }}</span>
              </div>
            </li>
          }
        </ul>
      }

      <p class="caveat">
        <cmp-icon name="info" [size]="15" />
        {{ 'CI_STUDENT_ACHV_AWARDS' | t }}
      </p>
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
    .panel header { margin-bottom: var(--cmp-s3); }
    h3 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .note { display: block; margin-top: 2px; font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .empty {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary);
    }
    .empty cmp-icon { color: var(--cmp-text-muted); }

    .merits {
      list-style: none; margin: 0; padding: 0;
      display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: var(--cmp-s3);
    }
    .merits li {
      display: flex; align-items: flex-start; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface-sunken);
    }
    .merits cmp-icon { color: var(--accentColor700, var(--cmp-text-secondary)); flex: none; }
    .merits strong { display: block; font: var(--cmp-small); font-weight: 600; color: var(--cmp-text); }
    .merits span { font: var(--cmp-caption); color: var(--cmp-text-secondary); }

    .caveat {
      display: flex; align-items: flex-start; gap: var(--cmp-s2);
      margin: var(--cmp-s4) 0 0;
      padding-top: var(--cmp-s3);
      border-top: 1px solid var(--cmp-border-subtle);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
    .caveat cmp-icon { flex: none; margin-top: 1px; }
  `],
})
export class StudentAchievementsTab implements OnChanges {

  /** The record, already read by the page. */
  @Input({ required: true }) record!: StudentRecord;

  private readonly translations = inject(TranslationService);

  /** What the records show, worked out when the record arrives. */
  merits: Merit[] = [];

  ngOnChanges(): void {
    this.merits = this.meritsOf();
  }

  /**
   * The credit the records support, and nothing beyond it.
   *
   * <p>Each line names the row it came from - a course code, a term, a month -
   * so a reader can check it rather than take it on trust.
   */
  private meritsOf(): Merit[] {
    const merits: Merit[] = [];
    const summary = this.record.summary;

    if (summary.resultsCounted > 0 && summary.coursesFailed === 0) {
      merits.push({
        icon: 'check-circle-bold',
        title: this.translations.translate('CI_STUDENT_ACHV_ALL_PASSED'),
        detail: `${summary.coursesPassed} / ${summary.resultsCounted}`,
      });
    }

    const best = this.bestGraded();
    if (best !== null) {
      merits.push({
        icon: 'certificate-bold',
        title: this.translations.translate('CI_STUDENT_ACHV_TOP_GRADE'),
        detail: `${best.gradeCode} · ${best.courseCode}`,
      });
    }

    for (const course of this.record.courses) {
      if (course.percentage !== null && course.percentage >= 75) {
        merits.push({
          icon: 'sparkle',
          title: this.translations.translate('CI_STUDENT_ACHV_DISTINCTION'),
          detail: `${course.courseCode} · ${course.percentage}%`,
        });
      }
      if (course.classesHeld > 0 && course.attendancePercentage === 100) {
        merits.push({
          icon: 'calendar-blank-bold',
          title: this.translations.translate('CI_STUDENT_ACHV_FULL_COURSE'),
          detail: `${course.courseCode} · ${course.classesHeld}`,
        });
      }
    }

    for (const term of this.record.terms) {
      if (term.backlogCount === 0 && this.carried(term.status)) {
        merits.push({
          icon: 'graduation-cap-bold',
          title: this.translations.translate('CI_STUDENT_ACHV_CLEAN_TERM'),
          detail: term.termName ?? term.termCode ?? '—',
        });
      }
    }

    const month = this.bestMonth();
    if (month !== null) {
      merits.push({
        icon: 'chart-line-bold',
        title: this.translations.translate('CI_STUDENT_ACHV_BEST_MONTH'),
        detail: `${month.month} · ${month.percentage}%`,
      });
    }

    return merits;
  }

  /** The best grade they were awarded, where any carried a grade point. */
  private bestGraded(): { gradeCode: string; courseCode: string } | null {
    let best: { gradeCode: string; courseCode: string; point: number } | null = null;

    for (const course of this.record.courses) {
      if (course.gradePoint === null || course.gradeCode === null) {
        continue;
      }
      if (best === null || course.gradePoint > best.point) {
        best = {
          gradeCode: course.gradeCode,
          courseCode: course.courseCode ?? '—',
          point: course.gradePoint,
        };
      }
    }
    return best === null ? null : { gradeCode: best.gradeCode, courseCode: best.courseCode };
  }

  /** Their best month, where the register holds more than one to compare. */
  private bestMonth(): { month: string; percentage: number } | null {
    const months = this.record.attendanceByMonth.filter((month) => month.percentage !== null);
    if (months.length < 2) {
      return null;
    }

    const best = months.reduce((top, month) =>
      (month.percentage as number) > (top.percentage as number) ? month : top);
    return { month: best.month, percentage: best.percentage as number };
  }

  /** A term they came out of, rather than one still running. */
  private carried(status: string | null): boolean {
    return status === 'COMPLETED' || status === 'PROMOTED' || status === 'GRADUATED';
  }
}
