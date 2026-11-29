import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  AdmissionApplication, AdmissionCycle, AdmissionFunnel, AdmissionOffer, ApplicationAction,
  ApplicationStage,
  ApplicationStatus, Batch, Program,
} from '../../core/models/campus.models';
import { BatchService } from '../batches/batch.service';
import { ProgramService } from '../programs/program.service';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FilterPopoverComponent } from '../../ui/filter-popover.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SearchFieldComponent } from '../../ui/search-field.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { TextFieldComponent } from '../../ui/text-field.component';
import { ToastService } from '../../ui/toast.service';
import { AdmissionService } from './admission.service';
import { ApplicationDecisionComponent } from './application-decision.component';
import { ApplicationFormComponent } from './application-form.component';
import { EnrolmentFormComponent } from './enrolment-form.component';
import { OfferFormComponent } from './offer-form.component';

/** Which dialog is open, if any. */
type OpenDialog =
  | 'none' | 'application' | 'decision' | 'offer' | 'enrol' | 'decline' | 'withdraw';

/**
 * Admissions: how a person becomes a student.
 *
 * <p>The whole path on one screen, because it is one path - enquiry, submission,
 * decision, offer, acceptance, enrolment - and somebody at an admissions desk
 * is moving applications along it all day rather than visiting six pages.
 *
 * <p>Which step an application may take next is the server's answer, not this
 * screen's: every row carries the actions it allows, and the menu is built
 * from that list. A page that worked the rules out for itself would be a
 * second copy of them, and the two would disagree the first time one changed.
 *
 * <p>Enrolment is the only action here that creates a student. It is the last
 * rung of the ladder, and nothing on this page can skip to it.
 */
@Component({
  selector: 'cmp-admissions-page',
  standalone: true,
  imports: [
    ApplicationDecisionComponent, ApplicationFormComponent, ButtonComponent, CardComponent,
    ConfirmDialogComponent, DataTableComponent, DatePipe, EnrolmentFormComponent,
    FilterPopoverComponent, FormDialogComponent, IconComponent, ModalComponent, OfferFormComponent,
    PageHeaderComponent, ReactiveFormsModule, RowMenuComponent, SearchFieldComponent,
    SelectFieldComponent, StatusChipComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_ADMISSIONS_TITLE' | t"
      [description]="'CI_ADMISSIONS_DESCRIPTION' | t"
    >
      @if (cycles().length > 0) {
        <cmp-button variant="primary" (click)="openCreate()">
          <cmp-icon name="plus" [size]="16" /> {{ 'CI_ADMISSIONS_TAKE' | t }}
        </cmp-button>
      }
    </cmp-page-header>

    @if (cycles().length === 0) {
      <!-- Nothing can be applied to until somebody opens an intake, and
           saying so is more use than an empty table. -->
      <cmp-card>
        <div class="nothing">
          <cmp-icon name="calendar-blank-bold" [size]="22" />
          <div>
            <h3>{{ 'CI_ADMISSIONS_NO_CYCLE_TITLE' | t }}</h3>
            <p>{{ 'CI_ADMISSIONS_NO_CYCLE' | t }}</p>
          </div>
          <cmp-button variant="primary" (click)="goToCycles()">
            {{ 'CI_CYCLES_GO' | t }}
          </cmp-button>
        </div>
      </cmp-card>
    } @else {
      <!-- The intake being read, and how it is going. The counts are the
           server's, taken from the applications rather than stored. -->
      <cmp-card>
        <div class="funnel-head">
          <cmp-select-field
            controlId="admissions-cycle"
            dense
            [label]="'CI_ADMISSIONS_CYCLE' | t"
            [options]="cycleOptions()"
            [formControl]="cycleControl"
            (selectionChange)="onCycle($event)"
          />

          <div class="totals">
            <span class="total">
              <strong>{{ funnel()?.total ?? 0 }}</strong> {{ 'CI_FUNNEL_TOTAL' | t }}
            </span>
            <span class="total">
              <strong>{{ funnel()?.enrolled ?? 0 }}</strong> {{ 'CI_FUNNEL_ENROLLED' | t }}
            </span>
            <span class="total">
              <strong>{{ funnel()?.closed ?? 0 }}</strong> {{ 'CI_FUNNEL_CLOSED' | t }}
            </span>
          </div>

          <!-- Intakes are opened, corrected and closed on their own screen.
               This is a way through to it, not a second place to do it. -->
          <cmp-button variant="secondary" size="sm" (click)="goToCycles()">
            <cmp-icon name="calendar-blank-bold" [size]="14" /> {{ 'CI_CYCLES_MANAGE' | t }}
          </cmp-button>
        </div>

        <!-- One strip, read left to right in the order an application
             climbs. A stage nobody is at is still drawn, quietly: a funnel
             with holes in it cannot be read as a funnel. -->
        @if (stageCounts().length > 0) {
          <ol class="strip">
            @for (stage of stageCounts(); track stage.stage) {
              <li
                [class.active]="stageFilter() === stage.stage"
                [class.empty]="stage.applications === 0"
                [class.terminal]="stage.stage === 'ENROLLED' || stage.stage === 'CLOSED'"
              >
                <button type="button" (click)="onStage(stage.stage)">
                  <span class="count">{{ stage.applications }}</span>
                  <span class="label">{{ ('CI_STAGE_' + stage.stage) | t }}</span>
                </button>
              </li>
            }
          </ol>
        }
      </cmp-card>

      <cmp-card flush fill>
        <div class="toolbar">
          <span class="count">{{ countLabel() }}</span>
          <cmp-search-field
            [placeholder]="'CI_ADMISSIONS_SEARCH' | t"
            (search)="onSearch($event)"
          />

          <div class="tools">
            <cmp-filter-popover
              [triggerLabel]="'CI_ACTION_FILTER' | t"
              [clearLabel]="'CI_FILTERS_CLEAR' | t"
              [active]="stageFilter() !== '' || statusFilter() !== '' || programFilter() !== ''"
              (clear)="clearFilters()"
            >
              <cmp-select-field
                controlId="admissions-stage-filter"
                [label]="'CI_ADMISSIONS_COL_STAGE' | t"
                [options]="stageOptions()"
                [formControl]="stageControl"
                [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
                (selectionChange)="onStageChosen($event)"
              />
              <cmp-select-field
                controlId="admissions-status-filter"
                [label]="'CI_ADMISSIONS_COL_STATUS' | t"
                [options]="statusOptions()"
                [formControl]="statusControl"
                [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
                (selectionChange)="onStatus($event)"
              />
              <cmp-select-field
                controlId="admissions-program-filter"
                [label]="'CI_APPLICATION_PROGRAMME' | t"
                [options]="programOptions()"
                [formControl]="programControl"
                [placeholder]="'CI_STUDENTS_FILTER_ALL' | t"
                (selectionChange)="onProgram($event)"
              />
            </cmp-filter-popover>
          </div>
        </div>

        <cmp-data-table
          [state]="state()"
          [columns]="columns"
          rowClickable
          (rowActivate)="openDetail($event)"
          [emptyTitle]="'CI_ADMISSIONS_EMPTY_TITLE' | t"
          [emptyMessage]="'CI_ADMISSIONS_EMPTY_MESSAGE' | t"
          (retry)="load()"
        >
          <ng-template #cell let-application let-column="column">
            @switch (column.key) {
              @case ('applicant') {
                <div class="identity">
                  <span class="avatar" aria-hidden="true">{{ initialsOf(application) }}</span>
                  <div class="lines">
                    <span class="line1">
                      {{ application.applicantName || ('CI_ADMISSIONS_NO_NAME' | t) }}
                    </span>
                    <span class="line2">
                      {{ application.applicationNumber }}
                      @if (application.applicantPhone) {
                        · {{ application.applicantPhone }}
                      }
                    </span>
                  </div>
                </div>
              }
              @case ('programme') {
                <div class="lines">
                  <span class="line1">{{ application.programName || '—' }}</span>
                  <span class="line2">{{ application.cycleName || '' }}</span>
                </div>
              }
              @case ('stage') {
                <cmp-status-chip
                  [label]="('CI_STAGE_' + application.stage) | t"
                  [tone]="stageTone(application.stage)"
                />
              }
              @case ('decision') {
                @if (application.decision) {
                  <cmp-status-chip
                    [label]="('CI_DECISION_' + application.decision) | t"
                    [tone]="decisionTone(application.decision)"
                  />
                } @else {
                  <span class="muted">—</span>
                }
              }
              @case ('submitted') {
                {{ application.submittedAt ? (application.submittedAt | date: 'mediumDate') : '—' }}
              }
              @case ('actions') {
                <!-- The one step this application is waiting for, as a button
                     somebody can hit without opening anything. A desk moves
                     applications along one rung at a time; hiding that rung
                     in a menu makes the common case the slow one. -->
                <div class="row-actions">
                  @if (nextStep(application); as step) {
                    <cmp-button
                      variant="secondary"
                      size="sm"
                      (click)="onRowAction(step, application)"
                    >
                      {{ actionLabel(step) }}
                    </cmp-button>
                  }
                  <cmp-row-menu
                    [items]="rowMenuItems(application)"
                    [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                    (select)="onRowAction($event, application)"
                  />
                </div>
              }
              @default {
                {{ application[column.field] ?? '—' }}
              }
            }
          </ng-template>
        </cmp-data-table>
      </cmp-card>
    }

    @if (dialog() === 'application') {
      <cmp-form-dialog
        icon="user-list-bold"
        [title]="(editing() === null ? 'CI_ADMISSIONS_TAKE' : 'CI_ADMISSIONS_EDIT') | t"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editing() === null ? 'CI_ACTION_CREATE' : 'CI_ACTION_SAVE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveApplication()"
        (cancel)="closeDialog()"
      >
        <cmp-application-form
          [application]="editing()"
          [cycles]="cycles()"
          [programs]="programs()"
          [cyclePublicId]="cycleFilter()"
          [fieldErrors]="fieldErrors()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }

    @if (dialog() === 'decision' && acting(); as application) {
      <cmp-form-dialog
        icon="check-circle-bold"
        size="md"
        [title]="'CI_DECISION_TITLE' | t"
        [chips]="[application.applicantName || application.applicationNumber]"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="'CI_DECISION_RECORD' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveDecision()"
        (cancel)="closeDialog()"
      >
        <cmp-application-decision
          [fieldErrors]="fieldErrors()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }

    @if (dialog() === 'offer' && acting(); as application) {
      <cmp-form-dialog
        icon="certificate-bold"
        size="md"
        [title]="'CI_OFFER_TITLE' | t"
        [chips]="[application.applicantName || application.applicationNumber]"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="'CI_OFFER_ISSUE' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveOffer()"
        (cancel)="closeDialog()"
      >
        <cmp-offer-form
          [batches]="batches()"
          [offerValidityDays]="validityDays()"
          [fieldErrors]="fieldErrors()"
          (validityChange)="formValid.set($event)"
          (needBatch)="openBatches(application)"
        />
      </cmp-form-dialog>
    }

    @if (dialog() === 'enrol' && acting(); as application) {
      <cmp-form-dialog
        icon="student-bold"
        size="md"
        [title]="'CI_ENROL_TITLE' | t"
        [chips]="[application.applicantName || application.applicationNumber]"
        [canSubmit]="true"
        [busy]="saving()"
        [submitLabel]="'CI_ENROL_CONFIRM' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveEnrolment()"
        (cancel)="closeDialog()"
      >
        <cmp-enrolment-form [fieldErrors]="fieldErrors()" />
      </cmp-form-dialog>
    }

    @if (dialog() === 'decline' && acting(); as application) {
      <cmp-form-dialog
        icon="close"
        size="md"
        [title]="'CI_OFFER_DECLINE_TITLE' | t"
        [chips]="[application.applicantName || application.applicationNumber]"
        [canSubmit]="true"
        [busy]="saving()"
        [submitLabel]="'CI_OFFER_DECLINE' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="saveDecline()"
        (cancel)="closeDialog()"
      >
        <cmp-text-field
          controlId="offer-decline-reason"
          [label]="'CI_OFFER_DECLINE_REASON' | t"
          [note]="'CI_OFFER_DECLINE_REASON_NOTE' | t"
          [maxLength]="300"
          [rows]="3"
          [formControl]="declineReason"
        />
      </cmp-form-dialog>
    }

    @if (dialog() === 'withdraw' && acting(); as application) {
      <cmp-confirm-dialog
        [message]="'CI_ADMISSIONS_WITHDRAW_ASK' | t"
        [detail]="withdrawDetail(application)"
        [confirmLabel]="'CI_ADMISSIONS_WITHDRAW' | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [busy]="saving()"
        (confirm)="confirmWithdraw()"
        (cancel)="closeDialog()"
      />
    }
  `,
  styles: [`
    :host {
      display: flex; flex-direction: column; gap: var(--cmp-s5);
      flex: 1; min-height: 0; overflow: hidden;
    }

    .nothing {
      display: flex; align-items: flex-start; gap: var(--cmp-s3);
      color: var(--cmp-text-secondary);
    }
    .nothing h3 { margin: 0 0 2px; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .nothing p { margin: 0; font: var(--cmp-small); }
    .nothing cmp-icon { color: var(--cmp-text-muted); }
    .nothing cmp-button { margin-left: auto; }

    .funnel-head {
      display: flex; align-items: flex-end; gap: var(--cmp-s4); flex-wrap: wrap;
    }
    .funnel-head cmp-select-field { min-width: 240px; }
    /* The totals take the slack, which puts the one button on this card hard
       against the right edge where every other screen keeps its actions. */
    .totals { display: flex; gap: var(--cmp-s4); flex-wrap: wrap; margin-left: auto; padding-bottom: 4px; }
    .total { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .total strong { font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); margin-right: 4px; }

    .strip {
      list-style: none; margin: var(--cmp-s4) 0 0; padding: 0;
      display: flex; align-items: stretch;
      overflow-x: auto;
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface-sunken);
    }
    .strip li { flex: 1 0 auto; display: flex; }
    .strip button {
      position: relative;
      display: flex; align-items: baseline; gap: var(--cmp-s2);
      width: 100%;
      padding: var(--cmp-s2) var(--cmp-s3) var(--cmp-s2) var(--cmp-s4);
      border: 0; background: transparent; cursor: pointer; text-align: left;
      white-space: nowrap;
      transition: background var(--cmp-fast) var(--cmp-ease);
    }
    /* The notch that makes it a pipeline rather than a row of boxes: each
       segment is cut into the next, so the eye reads a direction. */
    .strip li:not(:last-child) button::after {
      content: ''; position: absolute; right: -10px; top: 0; bottom: 0;
      width: 10px; z-index: 1;
      background: var(--cmp-surface-sunken);
      clip-path: polygon(0 0, 100% 50%, 0 100%);
    }
    .strip li:not(:last-child) button::before {
      content: ''; position: absolute; right: -11px; top: 0; bottom: 0;
      width: 11px;
      background: var(--cmp-border-subtle);
      clip-path: polygon(0 0, 100% 50%, 0 100%);
    }
    .strip button:hover { background: var(--primaryColor50); }
    .strip li.active button { background: var(--primaryColor50); }
    .strip li.active .count, .strip li.active .label { color: var(--primaryColor600); }
    .strip .count {
      font: var(--cmp-body-strong); color: var(--cmp-text);
      font-variant-numeric: tabular-nums;
    }
    .strip .label { font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .strip li.empty .count { color: var(--cmp-text-muted); font-weight: 500; }
    .strip li.empty .label { color: var(--cmp-text-muted); }
    /* The two ends of the process are outcomes, not stages on the way. */
    .strip li.terminal .count { color: var(--statusSuccess); }
    .strip li.terminal.empty .count { color: var(--cmp-text-muted); }

    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4);
      border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .toolbar .count { font: var(--cmp-small); color: var(--cmp-text-secondary); white-space: nowrap; }
    .toolbar cmp-search-field { flex: 1; max-width: 360px; }
    .tools { margin-left: auto; display: flex; align-items: center; gap: var(--cmp-s2); }

    .record {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
      gap: var(--cmp-s4);
    }
    .record section {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      padding: var(--cmp-s3) var(--cmp-s4);
      background: var(--cmp-surface-sunken);
    }
    .record h4 {
      margin: 0 0 var(--cmp-s2);
      font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-muted); text-transform: uppercase; letter-spacing: 0.04em;
    }
    .record dl { display: grid; grid-template-columns: 130px 1fr; gap: 6px var(--cmp-s3); margin: 0; }
    .record dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .record dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .record .offers ul { list-style: none; margin: 0; padding: 0;
      display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .record .offers li { display: flex; flex-direction: column; gap: 2px; }
    .offer-head { display: flex; align-items: center; gap: var(--cmp-s2); }
    .offer-head strong { font: var(--cmp-small); font-weight: 600; color: var(--cmp-text); }
    .offer-line { font: var(--cmp-caption); color: var(--cmp-text-secondary); }

    .record .enrolled p { margin: 0 0 var(--cmp-s3); font: var(--cmp-small); color: var(--cmp-text); }
    .record-footer { display: flex; justify-content: flex-end; gap: var(--cmp-s2); }

    .row-actions { display: flex; align-items: center; justify-content: flex-end; gap: var(--cmp-s2); }
    .identity { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .avatar {
      width: 32px; height: 32px; flex: none;
      display: grid; place-items: center;
      border-radius: 50%;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-caption); font-weight: 600;
    }
    .lines { display: flex; flex-direction: column; min-width: 0; }
    .line1 { font: var(--cmp-small); color: var(--cmp-text); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .muted { color: var(--cmp-text-muted); }

    cmp-card:last-of-type { flex: 1; min-height: 0; }
  `],
})
export class AdmissionsPage implements OnInit {

  private readonly admissions = inject(AdmissionService);
  private readonly programsApi = inject(ProgramService);
  private readonly batchesApi = inject(BatchService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  @ViewChild(ApplicationFormComponent) private applicationForm?: ApplicationFormComponent;
  @ViewChild(ApplicationDecisionComponent) private decisionForm?: ApplicationDecisionComponent;
  @ViewChild(OfferFormComponent) private offerForm?: OfferFormComponent;
  @ViewChild(EnrolmentFormComponent) private enrolmentForm?: EnrolmentFormComponent;

  readonly state = signal<AsyncState<AdmissionApplication[]>>({ status: 'idle' });
  readonly cycles = signal<AdmissionCycle[]>([]);
  readonly programs = signal<Program[]>([]);
  readonly batches = signal<Batch[]>([]);
  readonly funnel = signal<AdmissionFunnel | null>(null);
  readonly total = signal(0);

  readonly cycleFilter = signal('');
  readonly stageFilter = signal('');
  readonly statusFilter = signal('');
  readonly programFilter = signal('');
  readonly search = signal('');

  /* The pickers hold a value as well as emitting one - the intake has to show
     which intake is being read, and the stage has to agree with the funnel
     strip when a tile there is clicked. */
  readonly cycleControl = new FormControl('');
  readonly stageControl = new FormControl('');
  readonly statusControl = new FormControl('');
  readonly programControl = new FormControl('');

  readonly dialog = signal<OpenDialog>('none');
  readonly editing = signal<AdmissionApplication | null>(null);
  readonly acting = signal<AdmissionApplication | null>(null);

  /** What the applicant said, where they said anything. */
  readonly declineReason = new FormControl('');
  readonly formValid = signal(false);
  readonly saving = signal(false);
  readonly fieldErrors = signal<Record<string, string>>({});

  /** The ladder, in the order it is climbed. */
  private static readonly STAGES: ApplicationStage[] = [
    'ENQUIRY', 'FORM_STARTED', 'SUBMITTED', 'DOCUMENTS_PENDING', 'UNDER_VERIFICATION',
    'INTERVIEW_SCHEDULED', 'MERIT_LIST', 'OFFER_ISSUED', 'OFFER_ACCEPTED', 'FEE_PENDING',
    'ENROLLED', 'CLOSED',
  ];

  readonly columns: TableColumn<AdmissionApplication>[] = [
    { header: 'CI_ADMISSIONS_COL_APPLICANT', key: 'applicant', width: 'minmax(0, 1.6fr)' },
    { header: 'CI_ADMISSIONS_COL_PROGRAMME', key: 'programme', width: 'minmax(0, 1.4fr)' },
    { header: 'CI_ADMISSIONS_COL_STAGE', key: 'stage', width: '170px' },
    { header: 'CI_ADMISSIONS_COL_DECISION', key: 'decision', width: '140px' },
    { header: 'CI_ADMISSIONS_COL_SUBMITTED', key: 'submitted', width: '140px' },
    { header: 'CI_STUDENTS_COL_ACTIONS', key: 'actions', width: '190px', numeric: true },
  ];

  ngOnInit(): void {
    /* A link from the intakes screen names the intake it was asking about. */
    const asked = this.route.snapshot.queryParamMap.get('cycle');
    if (asked !== null && asked !== '') {
      this.cycleFilter.set(asked);
      this.cycleControl.setValue(asked);
    }

    this.loadCycles();
    this.loadPrograms();
    this.resumeRequestedAction();
  }

  /**
   * Takes up an action the review page sent back here.
   *
   * <p>The review page owns reading and the two steps that ask nothing; the
   * ones that need a form - a decision, a batch, how somebody enrols - come
   * back to the screen that already owns those dialogs, named in the query.
   */
  private resumeRequestedAction(): void {
    const act = this.route.snapshot.queryParamMap.get('act');
    const publicId = this.route.snapshot.queryParamMap.get('application');
    if (act === null || publicId === null) {
      return;
    }

    this.admissions.findById(publicId).subscribe({
      next: (application) => this.onRowAction(act, application),
      error: () => undefined,
    });

    /* Taken up once: a reload should not reopen the dialog. */
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { act: null, application: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  // ---- Reading ------------------------------------------------------------

  loadCycles(): void {
    this.admissions.cycles().subscribe({
      next: (cycles) => {
        this.cycles.set(cycles);
        /* The one taking applications, where there is one: that is the intake
           somebody at a desk is working in today. */
        const open = cycles.find((cycle) => cycle.status === 'OPEN') ?? cycles[0];
        if (open !== undefined && this.cycleFilter() === '') {
          this.cycleFilter.set(open.publicId);
          this.cycleControl.setValue(open.publicId);
        }
        this.load();
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  private loadPrograms(): void {
    this.programsApi.search({ size: 200 }).subscribe({
      next: (page) => this.programs.set(page.content),
      error: () => this.programs.set([]),
    });
  }

  load(): void {
    if (this.cycles().length === 0) {
      this.state.set(loaded([]));
      return;
    }

    this.state.set(loading());
    const query = {
      search: this.search() || undefined,
      stage: this.stageFilter() || undefined,
      status: this.statusFilter() || undefined,
      cyclePublicId: this.cycleFilter() || undefined,
      programPublicId: this.programFilter() || undefined,
      limit: 100,
    };

    this.admissions.search(query).subscribe({
      next: (page) => {
        this.state.set(loaded(page.content));
        this.total.set(page.totalElements);
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });

    this.admissions.funnel(this.cycleFilter() || undefined).subscribe({
      next: (funnel) => this.funnel.set(funnel),
      error: () => this.funnel.set(null),
    });
  }

  // ---- Filters ------------------------------------------------------------

  onCycle(cyclePublicId: string): void {
    this.cycleFilter.set(cyclePublicId);
    this.load();
  }

  /**
   * A tile of the funnel was clicked.
   *
   * <p>Clicking the stage already chosen clears it, which is what a toggle
   * is, and the filter picker is kept in step so the two never disagree about
   * what is being shown.
   */
  onStage(stage: string): void {
    const next = this.stageFilter() === stage ? '' : stage;
    this.stageFilter.set(next);
    this.stageControl.setValue(next);
    this.load();
  }

  /** Chosen from the filter picker, where choosing is not a toggle. */
  onStageChosen(stage: string): void {
    this.stageFilter.set(stage);
    this.load();
  }

  onStatus(status: string): void {
    this.statusFilter.set(status);
    this.load();
  }

  onProgram(programPublicId: string): void {
    this.programFilter.set(programPublicId);
    this.load();
  }

  onSearch(text: string): void {
    this.search.set(text);
    this.load();
  }

  clearFilters(): void {
    this.stageFilter.set('');
    this.statusFilter.set('');
    this.programFilter.set('');
    this.stageControl.setValue('');
    this.statusControl.setValue('');
    this.programControl.setValue('');
    this.load();
  }

  // ---- The menu -----------------------------------------------------------

  /**
   * What this row offers.
   *
   * <p>Straight from the server's own list. "View" is always there because
   * reading is not a transition; everything else is a rung of the ladder and
   * appears only where the server says it may be climbed.
   */
  rowMenuItems(application: AdmissionApplication): RowMenuItem[] {
    const allowed = application.allowedActions ?? [];
    const promoted = this.nextStep(application);

    /* Reading is not a transition, so it is always on offer - which is also
       what stops the menu ever opening on nothing. */
    const items: RowMenuItem[] = [{
      key: 'VIEW',
      label: this.translations.translate('CI_ADMISSIONS_VIEW'),
      icon: 'eye-bold',
    }];

    if (allowed.includes('EDIT')) {
      items.push({ key: 'EDIT', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' });
    }
    /* The step already on the row as a button is not repeated here. */
    if (allowed.includes('SUBMIT') && promoted !== 'SUBMIT') {
      items.push({ key: 'SUBMIT', label: this.translations.translate('CI_ADMISSIONS_SUBMIT'), icon: 'sign-in-bold' });
    }
    if (allowed.includes('DECIDE') && promoted !== 'DECIDE') {
      items.push({ key: 'DECIDE', label: this.translations.translate('CI_DECISION_TITLE'), icon: 'check-circle-bold' });
    }
    if (allowed.includes('ISSUE_OFFER') && promoted !== 'ISSUE_OFFER') {
      items.push({ key: 'ISSUE_OFFER', label: this.translations.translate('CI_OFFER_ISSUE'), icon: 'certificate-bold' });
    }
    if (allowed.includes('ACCEPT_OFFER') && promoted !== 'ACCEPT_OFFER') {
      items.push({ key: 'ACCEPT_OFFER', label: this.translations.translate('CI_OFFER_ACCEPT'), icon: 'check-circle-bold' });
    }
    if (allowed.includes('DECLINE_OFFER')) {
      items.push({ key: 'DECLINE_OFFER', label: this.translations.translate('CI_OFFER_DECLINE'), icon: 'close' });
    }
    if (allowed.includes('ENROL') && promoted !== 'ENROL') {
      items.push({ key: 'ENROL', label: this.translations.translate('CI_ENROL_TITLE'), icon: 'student-bold' });
    }
    if (allowed.includes('WITHDRAW')) {
      items.push({
        key: 'WITHDRAW',
        label: this.translations.translate('CI_ADMISSIONS_WITHDRAW'),
        icon: 'trash-bold',
        danger: true,
      });
    }
    return items;
  }

  onRowAction(action: string, application: AdmissionApplication): void {
    this.fieldErrors.set({});

    if (action === 'VIEW') {
      this.openDetail(application);
      return;
    }

    this.acting.set(application);

    switch (action as ApplicationAction) {
      case 'EDIT':
        this.editing.set(application);
        this.formValid.set(false);
        this.dialog.set('application');
        return;
      case 'SUBMIT':
        this.submit(application);
        return;
      case 'DECIDE':
        this.formValid.set(true);
        this.dialog.set('decision');
        return;
      case 'ISSUE_OFFER':
        this.openOffer(application);
        return;
      case 'ACCEPT_OFFER':
        this.acceptOffer(application);
        return;
      case 'DECLINE_OFFER':
        this.declineReason.setValue('');
        this.dialog.set('decline');
        return;
      case 'ENROL':
        this.dialog.set('enrol');
        return;
      case 'WITHDRAW':
        this.dialog.set('withdraw');
        return;
      default:
        this.acting.set(null);
    }
  }

  // ---- Acting -------------------------------------------------------------

  /**
   * Opens one application in full.
   *
   * <p>The offers are fetched here rather than carried in the list: most rows
   * have none, and a page of applications should not pay for the few that do.
   */
  /**
   * Opens one application on its own page.
   *
   * <p>A page rather than a panel over the table: this is where an
   * application is read against its letter and decided, and that does not
   * fit in a box - nor can a box be linked to when a case is passed on.
   */
  openDetail(application: AdmissionApplication): void {
    this.router.navigate(['/admissions/applications', application.publicId]);
  }

  openCreate(): void {
    this.editing.set(null);
    this.fieldErrors.set({});
    this.formValid.set(false);
    this.dialog.set('application');
  }

  closeDialog(): void {
    this.dialog.set('none');
    this.editing.set(null);
    this.acting.set(null);
    this.fieldErrors.set({});
  }

  /** Intakes are managed on their own screen. */
  goToCycles(): void {
    this.router.navigate(['/admissions/cycles']);
  }

  saveApplication(): void {
    const form = this.applicationForm;
    if (form === undefined) {
      return;
    }
    if (!form.form.valid) {
      form.markTouched();
      return;
    }

    const existing = this.editing();
    const request = form.toRequest();
    this.saving.set(true);

    const call = existing === null
      ? this.admissions.create(request)
      : this.admissions.update(existing.publicId, request);

    call.subscribe({
      next: () => this.afterChange(existing === null
        ? 'CI_ADMISSIONS_TAKEN' : 'CI_ADMISSIONS_UPDATED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  private submit(application: AdmissionApplication): void {
    this.saving.set(true);
    this.admissions.submit(application.publicId).subscribe({
      next: () => this.afterChange('CI_ADMISSIONS_SUBMITTED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  saveDecision(): void {
    const form = this.decisionForm;
    const application = this.acting();
    if (form === undefined || application === null) {
      return;
    }
    if (!form.isValid()) {
      form.markTouched();
      return;
    }

    this.saving.set(true);
    this.admissions.decide(application.publicId, form.toRequest()).subscribe({
      next: () => this.afterChange('CI_DECISION_RECORDED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  /**
   * Opens the offer dialog, with the batches of the programme applied for.
   *
   * <p>Only that programme's batches: a place is a seat on the course they
   * applied to, and a list of every batch in the institution would make
   * offering the wrong one a single mis-click.
   */
  private openOffer(application: AdmissionApplication): void {
    this.formValid.set(false);
    this.batches.set([]);
    this.dialog.set('offer');

    this.batchesApi.findAll(application.programPublicId ?? undefined, true).subscribe({
      next: (batches) => this.batches.set(batches),
      error: () => this.batches.set([]),
    });
  }

  /**
   * Sends the reader to open a batch for this programme.
   *
   * <p>With the programme named, so the form opens on the right one: being
   * told to go and create something, and then having to find it in a list,
   * is the sort of errand a product should not set.
   */
  openBatches(application: AdmissionApplication): void {
    this.closeDialog();
    this.router.navigate(['/institution/batches'], {
      queryParams: { program: application.programPublicId, new: 1 },
    });
  }

  saveOffer(): void {
    const form = this.offerForm;
    const application = this.acting();
    if (form === undefined || application === null) {
      return;
    }
    if (!form.form.valid) {
      form.markTouched();
      return;
    }

    this.saving.set(true);
    this.admissions.issueOffer(application.publicId, form.toRequest()).subscribe({
      next: () => this.afterChange('CI_OFFER_ISSUED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  private acceptOffer(application: AdmissionApplication): void {
    this.saving.set(true);
    this.admissions.acceptOffer(application.publicId).subscribe({
      next: () => this.afterChange('CI_OFFER_ACCEPTED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  saveDecline(): void {
    const application = this.acting();
    if (application === null) {
      return;
    }

    this.saving.set(true);
    this.admissions.declineOffer(application.publicId, this.declineReason.value).subscribe({
      next: () => this.afterChange('CI_OFFER_DECLINED'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  saveEnrolment(): void {
    const form = this.enrolmentForm;
    const application = this.acting();
    if (form === undefined || application === null) {
      return;
    }

    this.saving.set(true);
    this.admissions.enrol(application.publicId, form.toRequest()).subscribe({
      next: (student) => {
        this.saving.set(false);
        this.closeDialog();
        this.load();
        this.toasts.success(
          `${this.translations.translate('CI_ENROL_DONE')} ${student.studentCode}`);
      },
      error: (error: Error) => this.afterFailure(error),
    });
  }

  confirmWithdraw(): void {
    const application = this.acting();
    if (application === null) {
      return;
    }

    this.saving.set(true);
    this.admissions.withdraw(application.publicId).subscribe({
      next: () => this.afterChange('CI_ADMISSIONS_WITHDRAWN'),
      error: (error: Error) => this.afterFailure(error),
    });
  }

  private afterChange(messageKey: string): void {
    this.saving.set(false);
    this.closeDialog();
    this.load();
    this.toasts.success(this.translations.translate(messageKey));
  }

  /**
   * What to do when the server refuses.
   *
   * <p>Field errors go back to the form that sent them, where the box that is
   * wrong can say so; anything else is a message, because there is no field
   * to put it against.
   */
  private afterFailure(error: Error): void {
    this.saving.set(false);

    if (error instanceof ApiRequestError && error.hasFieldErrors) {
      this.fieldErrors.set(error.fields);
      return;
    }
    this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
  }

  /**
   * The one rung this application is waiting on, or null where it waits on
   * nobody here.
   *
   * <p>In the order the ladder is climbed, so an application that could both
   * be accepted and declined offers the one that moves it forward; declining
   * stays in the menu, where an unusual answer belongs.
   */
  nextStep(application: AdmissionApplication): string | null {
    const allowed = application.allowedActions ?? [];
    for (const step of ['SUBMIT', 'DECIDE', 'ISSUE_OFFER', 'ACCEPT_OFFER', 'ENROL']) {
      if (allowed.includes(step as ApplicationAction)) {
        return step;
      }
    }
    return null;
  }

  /** What that button says. */
  actionLabel(action: string): string {
    switch (action) {
      case 'SUBMIT': return this.translations.translate('CI_ADMISSIONS_SUBMIT_SHORT');
      case 'DECIDE': return this.translations.translate('CI_DECISION_SHORT');
      case 'ISSUE_OFFER': return this.translations.translate('CI_OFFER_SHORT');
      case 'ACCEPT_OFFER': return this.translations.translate('CI_OFFER_ACCEPT_SHORT');
      case 'ENROL': return this.translations.translate('CI_ENROL_SHORT');
      default: return this.translations.translate('CI_ADMISSIONS_VIEW');
    }
  }

  // ---- Words --------------------------------------------------------------

  cycleOptions(): SelectOption[] {
    return this.cycles().map((cycle) => ({
      value: cycle.publicId,
      label: `${cycle.name} · ${this.translations.translate(`CI_CYCLE_STATUS_${cycle.status}`)}`,
    }));
  }

  programOptions(): SelectOption[] {
    return this.programs().map((program) => ({
      value: program.publicId,
      label: program.name,
    }));
  }

  stageOptions(): SelectOption[] {
    return AdmissionsPage.STAGES.map((stage) => ({
      value: stage,
      label: this.translations.translate(`CI_STAGE_${stage}`),
    }));
  }

  statusOptions(): SelectOption[] {
    const statuses: ApplicationStatus[] = [
      'IN_PROGRESS', 'COMPLETED', 'REJECTED', 'WITHDRAWN', 'EXPIRED', 'ON_HOLD',
    ];
    return statuses.map((status) => ({
      value: status,
      label: this.translations.translate(`CI_APPLICATION_STATUS_${status}`),
    }));
  }

  /** The funnel, every stage of it, in the order it is climbed. */
  stageCounts(): { stage: ApplicationStage; applications: number }[] {
    const counted = new Map<string, number>();
    for (const row of this.funnel()?.stages ?? []) {
      counted.set(row.stage, row.applications);
    }
    return AdmissionsPage.STAGES.map((stage) => ({
      stage,
      applications: counted.get(stage) ?? 0,
    }));
  }

  /** How long an offer from the chosen intake stands. */
  validityDays(): number | null {
    const cycle = this.cycles().find((row) => row.publicId === this.cycleFilter());
    return cycle?.offerValidityDays ?? null;
  }

  countLabel(): string {
    if (this.state().status !== 'loaded') {
      return '';
    }
    return this.total() === 1
      ? this.translations.translate('CI_ADMISSIONS_COUNT_ONE')
      : `${this.total()} ${this.translations.translate('CI_ADMISSIONS_COUNT_MANY')}`;
  }

  withdrawDetail(application: AdmissionApplication): string {
    const who = application.applicantName || application.applicationNumber;
    return `${who}. ${this.translations.translate('CI_ADMISSIONS_WITHDRAW_NOTE')}`;
  }

  initialsOf(application: AdmissionApplication): string {
    const name = (application.applicantName ?? '').trim();
    if (name === '') {
      return application.applicationNumber.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  stageTone(stage: ApplicationStage): ChipTone {
    switch (stage) {
      case 'ENROLLED': return 'success';
      case 'OFFER_ACCEPTED': return 'success';
      case 'OFFER_ISSUED': return 'info';
      case 'MERIT_LIST': return 'info';
      case 'FEE_PENDING': return 'warning';
      case 'DOCUMENTS_PENDING': return 'warning';
      case 'CLOSED': return 'neutral';
      default: return 'neutral';
    }
  }

  decisionTone(decision: string): ChipTone {
    switch (decision) {
      case 'SELECTED': return 'success';
      case 'WAITLISTED': return 'warning';
      case 'REJECTED': return 'danger';
      default: return 'neutral';
    }
  }
}
