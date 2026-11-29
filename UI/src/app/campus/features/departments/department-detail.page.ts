import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { DepartmentDashboard, DepartmentStatus } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { IconComponent } from '../../ui/icon.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { StatTileComponent } from '../../ui/stat-tile.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { TabItem, TabsComponent } from '../../ui/tabs.component';
import { DepartmentAnalyticsService } from './department-analytics.service';
import { DepartmentAtRiskTab } from './tabs/department-at-risk.tab';
import { DepartmentCoursesTab } from './tabs/department-courses.tab';
import { DepartmentOverviewTab } from './tabs/department-overview.tab';
import { DepartmentPerformanceTab } from './tabs/department-performance.tab';
import { DepartmentProgramsTab } from './tabs/department-programs.tab';
import { DepartmentStaffTab } from './tabs/department-staff.tab';
import { DepartmentStudentsTab } from './tabs/department-students.tab';

/**
 * One department, in full: what it is, what it adds up to, and everything
 * filed under it.
 *
 * The figures are fetched once, in a single call, and the tabs each fetch
 * their own rows when first opened. That split is deliberate: the numbers at
 * the top have to agree with each other, so they come from one answer, while
 * four lists nobody may look at should not be loaded to show a heading.
 *
 * The open tab lives in the URL. A link to a department's staff should open on
 * its staff, and going back should return to where the reader was.
 */
@Component({
  selector: 'cmp-department-detail-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, DepartmentAtRiskTab, DepartmentCoursesTab, DepartmentOverviewTab,
    DepartmentPerformanceTab, DepartmentProgramsTab, DepartmentStaffTab, DepartmentStudentsTab,
    IconComponent, StatePanelComponent, StatTileComponent, StatusChipComponent, TabsComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <header class="head">
          <div class="identity">
            <cmp-button variant="ghost" size="sm" iconOnly [ariaLabel]="'CI_ACTION_BACK' | t" (click)="goBack()">
              <cmp-icon name="chevron-left" [size]="18" />
            </cmp-button>
            <div class="titles">
              <div class="line">
                <h1>{{ figures().department.name }}</h1>
                <cmp-status-chip
                  [label]="statusKeyFor(figures().department.status) | t"
                  [tone]="toneFor(figures().department.status)"
                />
              </div>
              <p>{{ subtitle() }}</p>
            </div>
          </div>
          <cmp-button variant="secondary" (click)="goBack()">
            {{ 'CI_DEPT_DETAIL_ALL' | t }}
          </cmp-button>
        </header>

        <div class="tiles">
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_STAFF' | t"
            [value]="figures().staffActive"
            [periodLabel]="ofTotal(figures().staffTotal)"
          />
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_TEACHERS' | t"
            [value]="figures().staffTeaching"
            [periodLabel]="'CI_DEPT_TILE_TEACHERS_NOTE' | t"
          />
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_PROGRAMMES' | t"
            [value]="figures().programActive"
            [periodLabel]="ofTotal(figures().programTotal)"
          />
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_COURSES' | t"
            [value]="figures().courseTotal"
            [periodLabel]="'CI_DEPT_TILE_COURSES_NOTE' | t"
          />
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_STUDENTS' | t"
            [value]="figures().studentActive"
            [periodLabel]="ofTotal(figures().studentTotal)"
          />
          <cmp-stat-tile
            [label]="'CI_DEPT_TILE_RATIO' | t"
            [value]="ratioLabel()"
            [periodLabel]="'CI_DEPT_TILE_RATIO_NOTE' | t"
          />
        </div>

        <cmp-card flush fill>
          <cmp-tabs [tabs]="tabs()" [active]="activeTab()" (select)="openTab($event)" />

          @switch (activeTab()) {
            @case ('at-risk') {
              <cmp-department-at-risk-tab [departmentPublicId]="publicId()" />
            }
            @case ('performance') {
              <cmp-department-performance-tab [departmentPublicId]="publicId()" />
            }
            @case ('staff') {
              <cmp-department-staff-tab [departmentPublicId]="publicId()" />
            }
            @case ('programmes') {
              <cmp-department-programs-tab [departmentPublicId]="publicId()" />
            }
            @case ('courses') {
              <cmp-department-courses-tab [departmentPublicId]="publicId()" />
            }
            @case ('students') {
              <cmp-department-students-tab [departmentPublicId]="publicId()" />
            }
            @default {
              <cmp-department-overview-tab [department]="figures().department" />
            }
          }
        </cmp-card>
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
    :host {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-height: 0;
      gap: var(--cmp-s4);
    }
    .head { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--cmp-s4); }
    .identity { display: flex; align-items: flex-start; gap: var(--cmp-s2); min-width: 0; }
    .titles { min-width: 0; }
    .line { display: flex; align-items: center; gap: var(--cmp-s3); }
    h1 { margin: 0; font: var(--cmp-display); color: var(--cmp-text); }
    .head p { margin: 2px 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }

    .tiles {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
      gap: var(--cmp-s4);
    }
    cmp-card { flex: 1; min-height: 0; }
  `],
})
export class DepartmentDetailPage implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly analytics = inject(DepartmentAnalyticsService);
  private readonly translations = inject(TranslationService);

  readonly state = signal<AsyncState<DepartmentDashboard>>({ status: 'idle' });
  readonly publicId = signal('');
  readonly activeTab = signal('overview');

  ngOnInit(): void {
    this.publicId.set(this.route.snapshot.paramMap.get('publicId') ?? '');
    this.activeTab.set(this.route.snapshot.queryParamMap.get('tab') ?? 'overview');
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.analytics.dashboard(this.publicId()).subscribe({
      next: (dashboard) => this.state.set(loaded(dashboard)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  /** The figures, once they have arrived. */
  figures(): DepartmentDashboard {
    const current = this.state();
    if (current.status !== 'loaded') {
      throw new Error('The figures are read only once they have loaded.');
    }
    return current.value;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  /**
   * The tabs, each carrying how much is behind it.
   *
   * The counts come from the figures already fetched, so a tab says how many
   * rows it holds before anybody opens it.
   */
  tabs(): TabItem[] {
    const figures = this.figures();
    return [
      { key: 'overview', label: this.translations.translate('CI_DEPT_TAB_OVERVIEW'), count: null },
      { key: 'performance', label: this.translations.translate('CI_DEPT_TAB_PERFORMANCE'), count: null },
      { key: 'at-risk', label: this.translations.translate('CI_DEPT_TAB_AT_RISK'), count: null },
      { key: 'staff', label: this.translations.translate('CI_DEPT_TAB_STAFF'), count: figures.staffTotal },
      { key: 'programmes', label: this.translations.translate('CI_DEPT_TAB_PROGRAMMES'), count: figures.programTotal },
      { key: 'courses', label: this.translations.translate('CI_DEPT_TAB_COURSES'), count: figures.courseTotal },
      { key: 'students', label: this.translations.translate('CI_DEPT_TAB_STUDENTS'), count: figures.studentTotal },
    ];
  }

  /** Opens a tab and records it in the URL, so the view can be linked to. */
  openTab(key: string): void {
    this.activeTab.set(key);
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { tab: key },
      replaceUrl: true,
    });
  }

  goBack(): void {
    this.router.navigate(['/institution/departments']);
  }

  /** The code, and the department above this one when there is one. */
  subtitle(): string {
    const department = this.figures().department;
    const parent = department.parentDepartmentName;
    return parent ? `${department.code} · ${parent}` : department.code;
  }

  /** "of 12", for a tile whose headline figure is the active subset. */
  ofTotal(total: number): string {
    return `${this.translations.translate('CI_DEPARTMENTS_SHOWING_OF')} ${total}`;
  }

  /** The ratio, or a dash when there are no teachers to divide by. */
  ratioLabel(): string {
    const ratio = this.figures().studentsPerTeacher;
    return ratio === null ? '—' : String(ratio);
  }

  statusKeyFor(status: DepartmentStatus): string {
    return `CI_STATUS_${status}`;
  }

  toneFor(status: DepartmentStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'MERGED': return 'info';
      default: return 'neutral';
    }
  }
}
