import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import {
  Department,
  DepartmentInsight,
  DepartmentInsights,
  InsightSeverity,
} from '../../../core/models/campus.models';
import { IconComponent } from '../../../ui/icon.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { DepartmentAnalyticsService } from '../department-analytics.service';
import { DepartmentHeadCard } from './department-head.card';

/**
 * What the department is, and what its figures say about it.
 *
 * The findings come from the server, derived from the department's own
 * records - not from a language model. Each carries the figure it rests on,
 * which is shown beside it: a finding a reader cannot check is a rumour.
 */
@Component({
  selector: 'cmp-department-overview-tab',
  standalone: true,
  imports: [DatePipe, DepartmentHeadCard, IconComponent, StatePanelComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <!--
      Who runs the department, before anything about the record itself. It is
      the first question anybody opening a department asks, and the one act
      on this page that changes who may approve things.
    -->
    <cmp-department-head-card [departmentPublicId]="department.publicId" />

    <div class="columns">
      <section class="panel">
        <h3>{{ 'CI_DEPT_TAB_DETAILS' | t }}</h3>
        <dl class="details">
          <dt>{{ 'CI_DEPT_FORM_CODE' | t }}</dt>
          <dd>{{ department.code }}</dd>

          <dt>{{ 'CI_DEPT_FORM_PARENT' | t }}</dt>
          <dd>{{ department.parentDepartmentName || ('CI_DEPARTMENTS_NO_PARENT' | t) }}</dd>

          <dt>{{ 'CI_DEPT_FORM_EMAIL' | t }}</dt>
          <dd>{{ department.email || '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_PHONE' | t }}</dt>
          <dd>{{ department.phone || '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_YEAR' | t }}</dt>
          <dd>{{ department.establishedYear ?? '—' }}</dd>

          <dt>{{ 'CI_DEPT_FORM_DESCRIPTION' | t }}</dt>
          <dd>{{ department.description || '—' }}</dd>
        </dl>

        <!--
          Who put this record here, and who touched it last. Both come from
          campus-core, which owns people; this service only stores their ids.
          Shown last because it is about the record rather than the department.
        -->
        <dl class="record">
          <dt>{{ 'CI_RECORD_CREATED_BY' | t }}</dt>
          <dd>
            {{ department.creatorName || ('CI_RECORD_SOMEONE' | t) }}
            @if (department.createdTime) {
              <span>· {{ department.createdTime | date: 'mediumDate' }}</span>
            }
          </dd>

          <dt>{{ 'CI_RECORD_CHANGED_BY' | t }}</dt>
          <dd>
            {{ department.lastModifierName || ('CI_RECORD_SOMEONE' | t) }}
            @if (department.modifiedTime) {
              <span>· {{ department.modifiedTime | date: 'mediumDate' }}</span>
            }
          </dd>
        </dl>
      </section>

      <section class="panel">
        <h3>
          {{ 'CI_DEPT_TAB_INSIGHTS' | t }}
          <span class="derived">{{ 'CI_INSIGHTS_DERIVED' | t }}</span>
        </h3>

        @switch (state().status) {
          @case ('loaded') {
            @if (findings().length === 0) {
              <p class="clear">
                <cmp-icon name="check-circle-bold" [size]="18" />
                {{ 'CI_INSIGHTS_NONE' | t }}
              </p>
            } @else {
              <ul class="insights">
                @for (insight of findings(); track insight.key) {
                  <li [class]="'insight ' + insight.severity.toLowerCase()">
                    <cmp-icon [name]="iconFor(insight.severity)" [size]="17" />
                    <div class="body">
                      <p class="message">{{ insight.message }}</p>
                      @if (insight.evidence) {
                        <span class="evidence">{{ insight.evidence }}</span>
                      }
                    </div>
                  </li>
                }
              </ul>
            }
          }
          @case ('failed') {
            <cmp-state-panel mode="failed" [message]="failureMessage()" (retry)="load()" />
          }
          @default {
            <cmp-state-panel mode="loading" />
          }
        }
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }
    cmp-department-head-card { display: block; margin-bottom: var(--cmp-s5); }
    .columns {
      display: grid;
      grid-template-columns: minmax(280px, 1fr) minmax(320px, 1.2fr);
      gap: var(--cmp-s5);
      align-items: start;
    }
    @media (max-width: 900px) { .columns { grid-template-columns: 1fr; } }

    .panel {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
    }
    h3 {
      display: flex; align-items: baseline; gap: var(--cmp-s2);
      margin: 0 0 var(--cmp-s3);
      font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text);
    }
    /* Says plainly where the findings come from, so nobody reads them as a
       machine's opinion. */
    .derived { font: var(--cmp-caption); font-weight: 400; color: var(--cmp-text-muted); }

    /* Quieter than the fields above it: this is provenance, not content. */
    .record {
      display: grid; grid-template-columns: 130px 1fr; gap: var(--cmp-s1) var(--cmp-s4);
      margin: var(--cmp-s4) 0 0;
      padding-top: var(--cmp-s3);
      border-top: 1px solid var(--cmp-border-subtle);
    }
    .record dt, .record dd { margin: 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .details { display: grid; grid-template-columns: 130px 1fr; gap: var(--cmp-s2) var(--cmp-s4); margin: 0; }
    .details dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }

    .insights { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .insight {
      display: flex; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-left-width: 3px;
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .insight.critical { border-left-color: var(--statusDanger); }
    .insight.critical cmp-icon { color: var(--statusDanger); }
    .insight.warning { border-left-color: var(--statusWarning); }
    .insight.warning cmp-icon { color: var(--statusWarning); }
    .insight.info { border-left-color: var(--statusInfo); }
    .insight.info cmp-icon { color: var(--statusInfo); }

    .body { min-width: 0; }
    .message { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .evidence {
      display: inline-block; margin-top: var(--cmp-s1);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
      background: var(--cmp-surface-sunken);
      border-radius: var(--cmp-r-sm);
      padding: 1px 6px;
    }
    .clear {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary);
    }
    .clear cmp-icon { color: var(--statusSuccess); }
  `],
})
export class DepartmentOverviewTab implements OnInit {

  /** The department being shown, already loaded by the page. */
  @Input({ required: true }) department!: Department;

  private readonly analytics = inject(DepartmentAnalyticsService);

  readonly state = signal<AsyncState<DepartmentInsights>>({ status: 'idle' });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.analytics.insights(this.department.publicId).subscribe({
      next: (insights) => this.state.set(loaded(insights)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  /** The findings, or nothing while they are on their way. */
  findings(): DepartmentInsight[] {
    const current = this.state();
    return current.status === 'loaded' ? current.value.insights : [];
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  iconFor(severity: InsightSeverity): string {
    return severity === 'INFO' ? 'bell' : 'warning-bold';
  }
}
