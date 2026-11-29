import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  ApplicationDocument,
  PersonAddress, Student, StudentRecord, StudentStatus, StudentStatusHistory,
} from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { IconComponent } from '../../ui/icon.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { StatTileComponent } from '../../ui/stat-tile.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { TabItem, TabsComponent } from '../../ui/tabs.component';
import { ToastService } from '../../ui/toast.service';
import { StudentAddressFormComponent } from './student-address-form.component';
import { StudentAcademicsTab } from './tabs/student-academics.tab';
import { StudentAchievementsTab } from './tabs/student-achievements.tab';
import { StudentAssignmentsTab } from './tabs/student-assignments.tab';
import { openInTab, saveAs } from '../../core/api/file-handling';
import { ApplicationDocumentsComponent } from '../admissions/application-documents.component';
import { StudentEducationTab } from './tabs/student-education.tab';
import { StudentPerformanceTab } from './tabs/student-performance.tab';
import { StudentProfileTab } from './tabs/student-profile.tab';
import { StudentTasksTab } from './tabs/student-tasks.tab';
import { StudentService } from './student.service';

/**
 * One student, in full: who they are, what they are studying, where they
 * live, what they studied before, and how their standing has changed.
 *
 * <p>The same shape as a member of staff's page, because a reader moving
 * between the two should not have to learn a second layout. The record is
 * fetched once; each tab fetches its own rows when it is first opened, so
 * three lists nobody may look at are not loaded to draw a heading.
 *
 * <p>The open tab lives in the URL: a link to somebody's education opens on
 * their education, and going back returns to where the reader was.
 */
@Component({
  selector: 'cmp-student-detail-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, DatePipe, FormDialogComponent, IconComponent,
    StatePanelComponent, StatTileComponent, StatusChipComponent, StudentAcademicsTab,
    StudentAchievementsTab, StudentAddressFormComponent, StudentAssignmentsTab,
    ApplicationDocumentsComponent, StudentEducationTab, StudentPerformanceTab, StudentProfileTab,
    StudentTasksTab,
    TabsComponent, TranslatePipe,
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

            <span class="avatar" aria-hidden="true">{{ initials() }}</span>

            <div class="titles">
              <div class="line">
                <h1>{{ student().fullName || student().studentCode }}</h1>
                <cmp-status-chip
                  [label]="statusKeyFor(student().status) | t"
                  [tone]="toneFor(student().status)"
                />
              </div>
              <p>{{ subtitle() }}</p>
            </div>
          </div>
        </header>

        <!-- What a reader asks first about a student: are they turning up,
             how are they scoring, where do they stand, what do they owe.
             Their programme, batch and roll number are already in the line
             above and in the profile, so they do not take a tile each. -->
        <div class="tiles">
          <cmp-stat-tile
            [label]="'CI_STUDENT_TILE_ATTENDANCE' | t"
            [value]="attendanceValue()"
            [periodLabel]="attendanceNote()"
          />
          <cmp-stat-tile
            [label]="'CI_STUDENT_TILE_PERFORMANCE' | t"
            [value]="performanceValue()"
            [periodLabel]="performanceNote()"
          />
          <cmp-stat-tile
            [label]="'CI_STUDENT_TILE_GPA' | t"
            [value]="gradePointValue()"
            [periodLabel]="creditsNote()"
          />
          <cmp-stat-tile
            [label]="'CI_STUDENT_TILE_OPEN_ITEMS' | t"
            [value]="openItemsValue()"
            [periodLabel]="'CI_STUDENT_TILE_ITEMS_NOTE' | t"
          />
        </div>

        <cmp-card flush fill>
          <cmp-tabs [tabs]="tabs()" [active]="activeTab()" (select)="openTab($event)" />

          @switch (activeTab()) {
            @case ('education') {
              <cmp-student-education-tab [studentPublicId]="publicId()" />
            }
            @case ('academics') {
              @if (record(); as figures) {
                <cmp-student-academics-tab [record]="figures" />
              } @else {
                <cmp-state-panel mode="loading" />
              }
            }
            @case ('performance') {
              @if (record(); as figures) {
                <cmp-student-performance-tab [record]="figures" />
              } @else {
                <cmp-state-panel mode="loading" />
              }
            }
            @case ('assignments') {
              @if (record(); as figures) {
                <cmp-student-assignments-tab [record]="figures" />
              } @else {
                <cmp-state-panel mode="loading" />
              }
            }
            @case ('actions') {
              @if (record(); as figures) {
                <cmp-student-tasks-tab
                  [record]="figures"
                  [linked]="student().userId !== null"
                />
              } @else {
                <cmp-state-panel mode="loading" />
              }
            }
            @case ('achievements') {
              @if (record(); as figures) {
                <cmp-student-achievements-tab [record]="figures" />
              } @else {
                <cmp-state-panel mode="loading" />
              }
            }
            @case ('documents') {
              <!-- The admission's own rows, read-only here: a certificate is
                   checked while the application is being decided, and the
                   student's file is where it is afterwards consulted. -->
              @if (documents().length > 0) {
                <div class="documents-pane">
                  <cmp-application-documents
                    readOnly
                    [documents]="documents()"
                    (act)="onDocument($event)"
                  />
                </div>
              } @else {
                <div class="pending">
                  <cmp-icon name="file-text-bold" [size]="22" />
                  <div>
                    <h3>{{ 'CI_STUDENT_TAB_DOCUMENTS' | t }}</h3>
                    <p>{{ 'CI_STUDENT_DOCUMENTS_NONE' | t }}</p>
                  </div>
                </div>
              }
            }
            @case ('history') {
              @if (history().length === 0) {
                <div class="pending">
                  <cmp-icon name="clipboard-text-bold" [size]="22" />
                  <div>
                    <h3>{{ 'CI_STUDENT_TAB_HISTORY' | t }}</h3>
                    <p>{{ 'CI_STUDENT_HISTORY_EMPTY' | t }}</p>
                  </div>
                </div>
              } @else {
                <ol class="history">
                  @for (line of history(); track line.recordedAt) {
                    <li>
                      <div class="change">
                        <cmp-status-chip
                          [label]="statusKeyFor(line.toStatus) | t"
                          [tone]="toneFor(line.toStatus)"
                        />
                        @if (line.fromStatus) {
                          <span class="from">
                            {{ 'CI_STUDENT_HISTORY_FROM' | t }}
                            {{ statusKeyFor(line.fromStatus) | t }}
                          </span>
                        } @else {
                          <span class="from">{{ 'CI_STUDENT_HISTORY_FIRST' | t }}</span>
                        }
                      </div>
                      <span class="when">
                        {{ line.effectiveDate ? (line.effectiveDate | date: 'mediumDate') : '—' }}
                      </span>
                      <span class="why">{{ line.reason || '—' }}</span>
                      <span class="who">{{ line.changedByName || ('CI_RECORD_SOMEONE' | t) }}</span>
                    </li>
                  }
                </ol>
              }
            }
            @default {
              <cmp-student-profile-tab
                [student]="student()"
                [addresses]="addresses()"
                (editAddresses)="openAddresses()"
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

    @if (editingAddresses()) {
      <cmp-form-dialog
        icon="buildings-bold"
        size="lg"
        [title]="'CI_STUDENT_DETAIL_ADDRESSES' | t"
        [canSubmit]="true"
        [busy]="savingAddresses()"
        [submitLabel]="'CI_ACTION_SAVE' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveAddresses()"
        (cancel)="editingAddresses.set(false)"
      >
        <cmp-student-address-form [addresses]="addresses()" />
      </cmp-form-dialog>
    }
  `,
  styles: [`
    /* Room around the list, so the lines are not flush with the card. */
    .documents-pane { padding: var(--cmp-s4); }
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); flex: 1; min-height: 0; }

    .head { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--cmp-s4); }
    .identity { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .avatar {
      display: grid; place-items: center;
      width: 44px; height: 44px; flex: none;
      border-radius: 50%;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-h3); font-weight: 600;
    }
    .titles { min-width: 0; }
    .line { display: flex; align-items: center; gap: var(--cmp-s3); flex-wrap: wrap; }
    h1 { margin: 0; font: var(--cmp-display); color: var(--cmp-text); }
    .head p { margin: 2px 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }

    .tiles {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      gap: var(--cmp-s4);
    }
    @media (max-width: 1000px) { .tiles { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
    @media (max-width: 520px) { .tiles { grid-template-columns: 1fr; } }

    cmp-card { flex: 1; min-height: 0; }

    .pending {
      display: flex; align-items: flex-start; gap: var(--cmp-s3);
      padding: var(--cmp-s6) var(--cmp-s5);
      color: var(--cmp-text-secondary);
    }
    .pending h3 { margin: 0 0 2px; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .pending p { margin: 0; font: var(--cmp-small); }
    .pending cmp-icon { color: var(--cmp-text-muted); }

    .history { list-style: none; margin: 0; padding: var(--cmp-s5); display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .history li {
      display: grid;
      grid-template-columns: minmax(0, 1.2fr) 140px minmax(0, 1.4fr) minmax(0, 1fr);
      align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
    }
    @media (max-width: 860px) { .history li { grid-template-columns: 1fr; } }
    .change { display: flex; align-items: center; gap: var(--cmp-s2); min-width: 0; }
    .from { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .when, .why, .who { font: var(--cmp-small); color: var(--cmp-text); }
    .who { color: var(--cmp-text-muted); }
  `],
})
export class StudentDetailPage implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly students = inject(StudentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  @ViewChild(StudentAddressFormComponent) private addressForm?: StudentAddressFormComponent;

  readonly state = signal<AsyncState<Student>>({ status: 'idle' });
  readonly addresses = signal<PersonAddress[]>([]);
  readonly history = signal<StudentStatusHistory[]>([]);

  /** Their studies, as the records hold them. Null while it is being read. */
  readonly record = signal<StudentRecord | null>(null);

  readonly activeTab = signal('profile');

  /** The certificates produced at admission. */
  readonly documents = signal<ApplicationDocument[]>([]);
  readonly editingAddresses = signal(false);
  readonly savingAddresses = signal(false);

  readonly publicId = signal('');

  ngOnInit(): void {
    this.publicId.set(this.route.snapshot.paramMap.get('publicId') ?? '');
    this.activeTab.set(this.route.snapshot.queryParamMap.get('tab') ?? 'profile');
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.students.findById(this.publicId()).subscribe({
      next: (student) => {
        this.state.set(loaded(student));
        /* The single read already carries them; the signal keeps them where
           the tab and the dialog can both see the same list. */
        this.addresses.set(student.addresses ?? []);
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });

    this.students.statusHistory(this.publicId()).subscribe({
      next: (lines) => this.history.set(lines),
      error: () => this.history.set([]),
    });

    /* One read for the tiles and for five of the tabs, so a figure above
       cannot disagree with the rows underneath it. */
    this.students.record(this.publicId()).subscribe({
      next: (figures) => this.record.set(figures),
      error: () => this.record.set(null),
    });

    this.students.documents(this.publicId()).subscribe({
      next: (documents) => this.documents.set(documents),
      error: () => this.documents.set([]),
    });
  }

  student(): Student {
    const current = this.state();
    if (current.status !== 'loaded') {
      throw new Error('The student is read only once they have loaded.');
    }
    return current.value;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  // ---- The tabs -----------------------------------------------------------

  tabs(): TabItem[] {
    const figures = this.record();
    return [
      { key: 'profile', label: this.translations.translate('CI_STAFF_TAB_PROFILE') },
      {
        key: 'academics',
        label: this.translations.translate('CI_STUDENT_TAB_ACADEMICS'),
        count: figures === null ? null : figures.courses.length,
      },
      { key: 'performance', label: this.translations.translate('CI_STUDENT_TAB_PERFORMANCE') },
      {
        key: 'assignments',
        label: this.translations.translate('CI_STUDENT_TAB_ASSIGNMENTS'),
        count: figures === null ? null : figures.assignments.length,
      },
      {
        key: 'actions',
        label: this.translations.translate('CI_STUDENT_TAB_ACTIONS'),
        count: figures === null ? null : figures.summary.tasksOpen,
      },
      { key: 'achievements', label: this.translations.translate('CI_STUDENT_TAB_ACHIEVEMENTS') },
      { key: 'education', label: this.translations.translate('CI_STUDENT_TAB_EDUCATION') },
      { key: 'documents', label: this.translations.translate('CI_STUDENT_TAB_DOCUMENTS') },
      {
        key: 'history',
        label: this.translations.translate('CI_STUDENT_TAB_HISTORY'),
        count: this.history().length === 0 ? null : this.history().length,
      },
    ];
  }

  /**
   * Shows or saves one of the student's documents.
   *
   * <p>Fetched through the API either way, so the access token goes with it;
   * a link to the endpoint would open a tab without one and be refused.
   */
  onDocument(event: { document: ApplicationDocument; action: string }): void {
    const publicId = event.document.publicId;
    if (publicId === null || (event.action !== 'OPEN' && event.action !== 'DOWNLOAD')) {
      return;
    }

    this.students.documentFile(publicId).subscribe({
      next: (blob) => {
        if (event.action === 'OPEN') {
          openInTab(blob);
        } else {
          saveAs(blob, event.document.fileName);
        }
      },
      error: (error: Error) => this.toasts.failure(
        error.message || this.translations.translate('CI_STATE_FAILED')),
    });
  }

  openTab(tab: string): void {
    this.activeTab.set(tab);
    /* In the URL, so a link to somebody's education opens on it and the back
       button returns to the tab the reader was on. */
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { tab },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  goBack(): void {
    this.router.navigate(['/students/directory']);
  }

  // ---- Addresses ----------------------------------------------------------

  openAddresses(): void {
    this.editingAddresses.set(true);
  }

  saveAddresses(): void {
    const form = this.addressForm;
    if (!form) {
      return;
    }

    this.savingAddresses.set(true);
    this.students.replaceAddresses(this.publicId(), form.toRequests()).subscribe({
      next: (addresses) => {
        this.savingAddresses.set(false);
        this.editingAddresses.set(false);
        this.addresses.set(addresses);
        this.toasts.success(this.translations.translate('CI_ADDRESS_SAVED'));
      },
      error: (error: Error) => {
        this.savingAddresses.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  // ---- Words --------------------------------------------------------------

  /**
   * The tiles.
   *
   * <p>A dash where nothing has been recorded, never a nought. A student whose
   * course has not been examined has no mark; showing them zero per cent reads
   * as a failure they did not earn.
   */
  attendanceValue(): string {
    const figures = this.record();
    const attendance = figures?.summary.attendancePercentage ?? null;
    return attendance === null ? '—' : `${attendance}%`;
  }

  attendanceNote(): string {
    const figures = this.record();
    if (figures === null || figures.summary.classesHeld === 0) {
      return this.translations.translate('CI_STUDENT_TILE_NOTHING');
    }
    const words = this.translations.translate('CI_STUDENT_TILE_CLASSES_NOTE');
    return `${figures.summary.classesAttended} / ${figures.summary.classesHeld} ${words}`;
  }

  performanceValue(): string {
    const performance = this.record()?.summary.performancePercentage ?? null;
    return performance === null ? '—' : `${performance}%`;
  }

  performanceNote(): string {
    const figures = this.record();
    if (figures === null || figures.summary.resultsCounted === 0) {
      return this.translations.translate('CI_STUDENT_TILE_NOTHING');
    }
    const words = this.translations.translate('CI_STUDENT_TILE_RESULTS_NOTE');
    return `${figures.summary.resultsCounted} ${words}`;
  }

  gradePointValue(): string {
    const average = this.record()?.summary.gradePointAverage ?? null;
    return average === null ? '—' : `${average}`;
  }

  creditsNote(): string {
    const figures = this.record();
    if (figures === null || figures.summary.creditsRegistered === 0) {
      return this.translations.translate('CI_STUDENT_TILE_NOTHING');
    }
    const words = this.translations.translate('CI_STUDENT_TILE_CREDITS_NOTE');
    return `${figures.summary.creditsEarned} / ${figures.summary.creditsRegistered} ${words}`;
  }

  /** What they still owe: work not handed in, and tasks not finished. */
  openItemsValue(): number | string {
    const figures = this.record();
    if (figures === null) {
      return '—';
    }
    return figures.summary.assignmentsPending + figures.summary.tasksOpen;
  }

  subtitle(): string {
    const student = this.student();
    const parts = [student.studentCode, student.programName, student.batchName]
      .filter((part) => part !== null && part !== '');
    return parts.join(' · ');
  }

  initials(): string {
    const student = this.student();
    const name = (student.fullName ?? '').trim();
    if (name === '') {
      return student.studentCode.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  statusKeyFor(status: StudentStatus): string {
    return `CI_STUDENT_STATUS_${status}`;
  }

  toneFor(status: StudentStatus): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'GRADUATED': return 'info';
      case 'PROVISIONAL': return 'warning';
      case 'ON_HOLD': return 'warning';
      case 'DETAINED': return 'danger';
      case 'SUSPENDED': return 'danger';
      default: return 'neutral';
    }
  }
}
