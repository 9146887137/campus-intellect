import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { StudentRecord, StudentTaskRow } from '../../../core/models/campus.models';
import { IconComponent } from '../../../ui/icon.component';
import { ChipTone, StatusChipComponent } from '../../../ui/status-chip.component';

/**
 * What this student has been asked to do, and what they have finished.
 *
 * <p>A task is assigned to a person's account rather than to a student record,
 * so a student whose account has not been linked yet has none - and the panel
 * says that, rather than showing an empty list that reads as "nothing to do".
 */
@Component({
  selector: 'cmp-student-tasks-tab',
  standalone: true,
  imports: [DatePipe, IconComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="panel">
      <header>
        <div>
          <h3>{{ 'CI_STUDENT_TASKS_TITLE' | t }}</h3>
          <span class="note">{{ 'CI_STUDENT_TASKS_NOTE' | t }}</span>
        </div>
        @if (record.tasks.length > 0) {
          <span class="counts">
            <strong>{{ record.summary.tasksOpen }}</strong> {{ 'CI_STUDENT_TASKS_OPEN' | t }}
            ·
            <strong>{{ record.summary.tasksDone }}</strong> {{ 'CI_STUDENT_TASKS_DONE' | t }}
          </span>
        }
      </header>

      @if (record.tasks.length === 0) {
        <p class="empty">
          <cmp-icon name="inbox-empty" [size]="18" />
          {{ (linked ? 'CI_STUDENT_TASKS_EMPTY' : 'CI_STUDENT_TASKS_NO_ACCOUNT') | t }}
        </p>
      } @else {
        <ul class="items">
          @for (task of record.tasks; track $index) {
            <li [class.done]="isClosed(task)">
              <div class="what">
                <strong>{{ task.title || '—' }}</strong>
                <span class="meta">
                  @if (task.taskType) {
                    {{ task.taskType }}
                  }
                  @if (task.assigneeRole) {
                    · {{ task.assigneeRole }}
                  }
                </span>
              </div>

              <cmp-status-chip
                [label]="task.status ? (('CI_TASK_STATUS_' + task.status) | t) : '—'"
                [tone]="statusTone(task.status)"
              />

              <span class="priority">
                {{ task.priority ? (('CI_TASK_PRIORITY_' + task.priority) | t) : '—' }}
              </span>

              <span class="when">
                @if (task.completedAt) {
                  {{ task.completedAt | date: 'mediumDate' }}
                } @else if (task.dueAt) {
                  {{ 'CI_STUDENT_COL_DUE' | t }} {{ task.dueAt | date: 'mediumDate' }}
                } @else {
                  —
                }
              </span>

              <span class="progress" [attr.title]="progressNote(task)">
                <span class="bar">
                  <span class="fill" [style.width.%]="task.progressPercent ?? 0"></span>
                </span>
                <span class="pct">{{ task.progressPercent ?? 0 }}%</span>
              </span>
            </li>
          }
        </ul>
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
    .counts { font: var(--cmp-small); color: var(--cmp-text-secondary); white-space: nowrap; }
    .counts strong { color: var(--cmp-text); }

    .empty {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary);
    }
    .empty cmp-icon { color: var(--cmp-text-muted); }

    .items { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .items li {
      display: grid;
      grid-template-columns: minmax(0, 1.6fr) 110px 90px 150px 130px;
      align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
    }
    @media (max-width: 900px) { .items li { grid-template-columns: 1fr; } }
    /* Finished work recedes rather than disappearing: somebody checking what
       was done needs to find it, and somebody checking what is left should not
       read it first. */
    .items li.done { background: var(--cmp-surface-sunken); }

    .what { display: flex; flex-direction: column; min-width: 0; }
    .what strong { font: var(--cmp-small); font-weight: 600; color: var(--cmp-text); }
    .meta { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .priority, .when { font: var(--cmp-small); color: var(--cmp-text-secondary); }

    .progress { display: flex; align-items: center; gap: var(--cmp-s2); }
    .bar {
      flex: 1; height: 6px; border-radius: 3px;
      background: var(--cmp-surface-sunken); overflow: hidden;
    }
    .fill { display: block; height: 100%; background: var(--cmp-series-1); }
    .pct { font: var(--cmp-caption); font-variant-numeric: tabular-nums; color: var(--cmp-text-muted); }
  `],
})
export class StudentTasksTab {

  /** The record, already read by the page. */
  @Input({ required: true }) record!: StudentRecord;

  /** Whether this student has a campus-core account, which is what tasks hang on. */
  @Input() linked = false;

  isClosed(task: StudentTaskRow): boolean {
    return task.status === 'DONE' || task.status === 'CANCELLED';
  }

  progressNote(task: StudentTaskRow): string {
    return `${task.progressPercent ?? 0}%`;
  }

  statusTone(status: string | null): ChipTone {
    switch (status) {
      case 'DONE': return 'success';
      case 'IN_PROGRESS': return 'info';
      case 'IN_REVIEW': return 'info';
      case 'BLOCKED': return 'danger';
      case 'OPEN': return 'warning';
      default: return 'neutral';
    }
  }
}
