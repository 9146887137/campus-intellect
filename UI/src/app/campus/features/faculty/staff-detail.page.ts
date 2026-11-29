import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Staff, StaffStatus } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { IconComponent } from '../../ui/icon.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { StatTileComponent } from '../../ui/stat-tile.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { TabItem, TabsComponent } from '../../ui/tabs.component';
import { StaffPerformanceTab } from './tabs/staff-performance.tab';
import { StaffProfileTab } from './tabs/staff-profile.tab';
import { StaffQualificationsTab } from './tabs/staff-qualifications.tab';
import { StaffResponsibilitiesTab } from './tabs/staff-responsibilities.tab';
import { StaffTeachingTab } from './tabs/staff-teaching.tab';
import { ToastService } from '../../ui/toast.service';
import { StaffService } from './staff.service';

/**
 * One member of staff, in full: who they are, what they teach, what they
 * hold and what they have been given to run.
 *
 * The record itself is fetched once; each tab fetches its own rows when it is
 * first opened. Four lists nobody may look at should not be loaded to draw a
 * heading.
 *
 * The open tab lives in the URL, so a link to somebody's teaching opens on
 * their teaching and going back returns to where the reader was.
 */
@Component({
  selector: 'cmp-staff-detail-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, IconComponent, StaffPerformanceTab, StaffProfileTab,
    StaffQualificationsTab, StaffResponsibilitiesTab, StaffTeachingTab, StatePanelComponent,
    StatTileComponent, StatusChipComponent, TabsComponent, TranslatePipe,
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
            @if (member().photoUrl && !photoFailed()) {
              <img
                class="photo"
                [src]="member().photoUrl!"
                [alt]="member().fullName || ''"
                (error)="photoFailed.set(true)"
              />
            } @else {
              <!-- Initials where campus-core holds no photograph: a grey
                   silhouette says less than two letters. -->
              <span class="avatar" aria-hidden="true">{{ initials() }}</span>
            }
            <div class="titles">
              <div class="line">
                <h1>{{ member().fullName || member().employeeCode }}</h1>
                <cmp-status-chip
                  [label]="statusKeyFor(member().status) | t"
                  [tone]="toneFor(member().status)"
                />
                @if (!member().identityLinked) {
                  <cmp-status-chip [label]="'CI_STAFF_NO_ACCOUNT' | t" tone="warning" />
                }
              </div>
              <p>{{ subtitle() }}</p>
            </div>
          </div>
          <!--
            What a reader does with a profile once they have read it. Both
            hand their work to the report builder, which is where a template
            decides what a document contains and looks like; neither invents
            a document here. Until that is connected they say so, because a
            button that quietly does nothing is worse than one that explains
            itself.
          -->
          <div class="tools">
            <cmp-button variant="secondary" (click)="exportProfile()">
              <cmp-icon name="download-bold" [size]="15" />
              {{ 'CI_STAFF_EXPORT_PROFILE' | t }}
            </cmp-button>
            <cmp-button variant="secondary" (click)="generateReport()">
              <cmp-icon name="chart-bar-bold" [size]="15" />
              {{ 'CI_STAFF_REPORT' | t }}
            </cmp-button>
          </div>
        </header>

        <div class="tiles">
          <cmp-stat-tile
            [label]="'CI_STAFF_TILE_CATEGORY' | t"
            [value]="categoryLabel()"
            [periodLabel]="employmentLabel()"
          />
          <cmp-stat-tile
            [label]="'CI_STAFF_TILE_DEPARTMENT' | t"
            [value]="member().departmentName || ('CI_STAFF_NO_DEPARTMENT' | t)"
            [periodLabel]="'CI_STAFF_TILE_DEPARTMENT_NOTE' | t"
          />
          <cmp-stat-tile
            [label]="'CI_STAFF_TILE_SERVICE' | t"
            [value]="serviceLabel()"
            [periodLabel]="'CI_STAFF_TILE_SERVICE_NOTE' | t"
          />
          <cmp-stat-tile
            [label]="'CI_STAFF_TILE_LOAD' | t"
            [value]="loadLabel()"
            [periodLabel]="'CI_STAFF_TILE_LOAD_NOTE' | t"
          />
        </div>

        <cmp-card flush fill>
          <cmp-tabs [tabs]="tabs()" [active]="activeTab()" (select)="openTab($event)" />

          @switch (activeTab()) {
            @case ('performance') {
              <cmp-staff-performance-tab [staffPublicId]="publicId()" />
            }
            @case ('teaching') {
              <cmp-staff-teaching-tab [staffPublicId]="publicId()" />
            }
            @case ('qualifications') {
              <cmp-staff-qualifications-tab [staffPublicId]="publicId()" />
            }
            @case ('responsibilities') {
              <cmp-staff-responsibilities-tab [staffPublicId]="publicId()" />
            }
            @default {
              <cmp-staff-profile-tab
                [member]="member()"
                [inviting]="inviting()"
                (invite)="invite()"
              />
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
    .identity { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .photo {
      flex: none;
      width: 44px; height: 44px;
      border-radius: 50%;
      object-fit: cover;
      background: var(--cmp-surface-sunken);
    }
    .avatar {
      flex: none;
      width: 44px; height: 44px;
      display: grid; place-items: center;
      border-radius: 50%;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-body-strong); letter-spacing: .02em;
    }
    .titles { min-width: 0; }
    .line { display: flex; align-items: center; gap: var(--cmp-s3); flex-wrap: wrap; }
    h1 { margin: 0; font: var(--cmp-display); color: var(--cmp-text); }
    .head p { margin: 2px 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }

    /* Four tiles, so the column count halves rather than being fitted: a
       fitted row leaves one tile stranded beside two tiles' worth of
       nothing at the widths where only three fit. */
    /* The actions sit together and wrap under the name rather than squeezing
       it, which is what a long label would otherwise do on a narrow pane. */
    .tools { display: flex; align-items: center; gap: var(--cmp-s2); flex-wrap: wrap; }

    .tiles {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      gap: var(--cmp-s4);
    }
    @media (max-width: 1000px) { .tiles { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
    @media (max-width: 520px) { .tiles { grid-template-columns: 1fr; } }
    cmp-card { flex: 1; min-height: 0; }
  `],
})
export class StaffDetailPage implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly staff = inject(StaffService);
  private readonly translations = inject(TranslationService);

  private readonly toasts = inject(ToastService);

  readonly state = signal<AsyncState<Staff>>({ status: 'idle' });
  readonly publicId = signal('');
  readonly activeTab = signal('profile');

  /** Whether an invitation is on its way. */
  readonly inviting = signal(false);

  /** Whether the photograph could not be fetched; their initials stand in. */
  readonly photoFailed = signal(false);

  ngOnInit(): void {
    this.publicId.set(this.route.snapshot.paramMap.get('publicId') ?? '');
    this.activeTab.set(this.route.snapshot.queryParamMap.get('tab') ?? 'profile');
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.staff.findById(this.publicId()).subscribe({
      next: (member) => this.state.set(loaded(member)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  /** The record, once it has arrived. */
  member(): Staff {
    const current = this.state();
    if (current.status !== 'loaded') {
      throw new Error('The record is read only once it has loaded.');
    }
    return current.value;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  tabs(): TabItem[] {
    return [
      { key: 'profile', label: this.translations.translate('CI_STAFF_TAB_PROFILE'), count: null },
      { key: 'performance', label: this.translations.translate('CI_STAFF_TAB_PERFORMANCE'), count: null },
      { key: 'teaching', label: this.translations.translate('CI_STAFF_TAB_TEACHING'), count: null },
      { key: 'qualifications', label: this.translations.translate('CI_STAFF_TAB_QUALIFICATIONS'), count: null },
      { key: 'responsibilities', label: this.translations.translate('CI_STAFF_TAB_RESPONSIBILITIES'), count: null },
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

  /**
   * Asks campus-core to give this person an account and email them a link.
   *
   * <p>The record is read again afterwards, because the account may have been
   * created by this very call - the panel should stop saying they cannot sign
   * in the moment they can.
   */
  invite(): void {
    this.inviting.set(true);
    this.staff.invite(this.publicId()).subscribe({
      next: (invitation) => {
        this.inviting.set(false);
        if (invitation.invitationSent) {
          this.toasts.success(this.translations.translate('CI_STAFF_INVITED'));
        } else {
          this.toasts.show(invitation.message || this.translations.translate('CI_STAFF_NOT_INVITED'), 'info');
        }
        this.load();
      },
      error: (error: Error) => {
        this.inviting.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  goBack(): void {
    this.router.navigate(['/faculty/directory']);
  }

  /**
   * Hands this profile to the report builder.
   *
   * <p>The builder holds the templates - what a profile document contains,
   * how it is laid out, what letterhead it carries - and this screen holds
   * the record. Producing a document here as well would be a second answer
   * to a question the builder already answers, and the two would drift.
   */
  exportProfile(): void {
    this.toasts.show(this.translations.translate('CI_REPORT_PENDING'), 'info');
  }

  /** The same, for the report built from the figures on the performance tab. */
  generateReport(): void {
    this.toasts.show(this.translations.translate('CI_REPORT_PENDING'), 'info');
  }

  /**
   * Two letters for the person, from their name where there is one.
   *
   * Falls back to the employee code, because a record whose person could not
   * be read from campus-core still has to show something in the circle.
   */
  initials(): string {
    const member = this.member();
    const name = (member.fullName ?? '').trim();

    if (name === '') {
      return member.employeeCode.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  /** The code and the post, under the name. */
  subtitle(): string {
    const member = this.member();
    return member.designation
      ? `${member.employeeCode} · ${member.designation}`
      : member.employeeCode;
  }

  categoryLabel(): string {
    return this.translations.translate(`CI_STAFF_CATEGORY_${this.member().staffCategory}`);
  }

  employmentLabel(): string {
    return this.translations.translate(`CI_EMPLOYMENT_${this.member().employmentType}`);
  }

  /**
   * How long they have been here, counted from the joining date.
   *
   * Counted rather than stored, so it is right on the day it is read. What
   * they did before joining is on the profile, not in this tile: the tile is
   * about service at this institution.
   */
  serviceLabel(): string {
    const member = this.member();
    if (!member.joiningDate) {
      return '—';
    }

    const joined = new Date(member.joiningDate);
    const until = member.relievingDate ? new Date(member.relievingDate) : new Date();
    const months = Math.max(0,
      (until.getFullYear() - joined.getFullYear()) * 12 + (until.getMonth() - joined.getMonth()));

    const years = Math.floor(months / 12);
    return years > 0 ? `${years}y ${months % 12}m` : `${months}m`;
  }

  loadLabel(): string {
    const hours = this.member().teachingLoadHoursPerWeek;
    return hours === null || hours === undefined ? '—' : `${hours}`;
  }

  statusKeyFor(status: StaffStatus): string {
    return `CI_STAFF_STATUS_${status}`;
  }

  toneFor(status: StaffStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'ON_LEAVE': return 'info';
      case 'SUSPENDED': return 'warning';
      case 'TERMINATED': return 'danger';
      default: return 'neutral';
    }
  }
}
