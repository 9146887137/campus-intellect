import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { ActivatedRoute, Router } from '@angular/router';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { openInTab, saveAs } from '../../core/api/file-handling';
import { InstitutionService } from '../../core/api/institution.service';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import {
  AdmissionApplication, AdmissionCycle, AdmissionOffer, ApplicationAction, ApplicationDocument,
  ApplicationStage, DocumentVerification, Program, Student,
} from '../../core/models/campus.models';
import { ProgramService } from '../programs/program.service';
import { StudentService } from '../students/student.service';
import { ButtonComponent } from '../../ui/button.component';
import { IconComponent } from '../../ui/icon.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { AdmissionService } from './admission.service';
import { ApplicationDocumentsComponent, DocumentAction } from './application-documents.component';
import { ApplicationFormComponent } from './application-form.component';

/** The letter, ready to put on the page. */
interface RenderedLetter {
  markup: SafeHtml;
  stamped: boolean;
  stampCode: string | null;
}

/** One rung of the ladder, as the stepper draws it. */
interface Step {
  key: string;
  label: string;
  /** The stages that count as having reached this rung. */
  stages: ApplicationStage[];
  /** When it happened, where the record knows. */
  on: string | null;
}

/**
 * One application, in full, beside the letter it produces.
 *
 * <p>A page rather than a dialog, because this is where an application is
 * actually worked: somebody reads what the applicant sent, checks it against
 * the entrance score, decides, and sends the letter - and none of that fits
 * in a box over a table. It also means the screen can be linked to, which is
 * what an admissions office does when it passes a case to somebody else.
 *
 * <p>Left is what the applicant told the institution. Right is what the
 * institution is about to tell them. The bar at the bottom is the decision
 * between the two, in the order the process takes them.
 */
@Component({
  selector: 'cmp-application-detail-page',
  standalone: true,
  imports: [
    ApplicationDocumentsComponent, ApplicationFormComponent, ButtonComponent, DatePipe,
    IconComponent, StatePanelComponent,
    StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <header class="head">
          <cmp-button variant="ghost" size="sm" iconOnly [ariaLabel]="'CI_ACTION_BACK' | t" (click)="goBack()">
            <cmp-icon name="chevron-left" [size]="18" />
          </cmp-button>

          <span class="avatar" aria-hidden="true">{{ initials() }}</span>

          <div class="titles">
            <div class="line">
              <h1>{{ application().applicantName || application().applicationNumber }}</h1>
              <cmp-status-chip
                [label]="('CI_STAGE_' + application().stage) | t"
                [tone]="stageTone(application().stage)"
              />
              @if (application().decision; as decision) {
                <cmp-status-chip
                  [label]="('CI_DECISION_' + decision) | t"
                  [tone]="decisionTone(decision)"
                />
              }
            </div>
            <p>{{ subtitle() }}</p>
          </div>
        </header>

        <!-- The ladder, and the page's own navigation. Each rung is where
             that part of the work is done, so "go to documents" is the same
             gesture as "see where documents got to". -->
        <ol class="stepper">
          @for (step of steps(); track step.key) {
            <li
              [class.done]="stateOf(step) === 'done'"
              [class.current]="stateOf(step) === 'current'"
              [class.open]="openStep() === step.key"
            >
              <button type="button" (click)="openStep.set(step.key)">
                <span class="dot">
                  @if (stateOf(step) === 'done') {
                    <cmp-icon name="check-circle-bold" [size]="13" />
                  }
                </span>
                <span class="what">
                  <span class="label">{{ step.label }}</span>
                  <span class="when">
                    {{ step.on ? (step.on | date: 'd MMM, HH:mm') : stateWord(step) }}
                  </span>
                </span>
              </button>
            </li>
          }
        </ol>

        <div class="split">
          <!-- One rung at a time, so the pane is a job rather than a pile. -->
          <section class="pane record">
            <header class="pane-head">
              <h2>{{ paneTitle() }}</h2>
              @if (openStep() === 'application' && application().allowedActions.includes('EDIT')) {
                <cmp-button variant="secondary" size="sm" (click)="goEdit()">
                  <cmp-icon name="pencil-bold" [size]="14" /> {{ 'CI_ACTION_EDIT' | t }}
                </cmp-button>
              }
            </header>

            <div class="scroller">
              @switch (openStep()) {
                @case ('documents') {
                  <cmp-application-documents
                    [documents]="documents()"
                    [busy]="uploading()"
                    [readOnly]="false"
                    (act)="onDocument($event)"
                  />
                }
                @case ('decision') {
                  @if (application().decision) {
                    <div class="card">
                      <dl>
                        <dt>{{ 'CI_DECISION_OUTCOME' | t }}</dt>
                        <dd>
                          <cmp-status-chip
                            [label]="('CI_DECISION_' + application().decision) | t"
                            [tone]="decisionTone(application().decision ?? '')"
                          />
                        </dd>
                        <dt>{{ 'CI_DECISION_MERIT_SCORE' | t }}</dt>
                        <dd>{{ application().meritScore ?? '—' }}</dd>
                        <dt>{{ 'CI_DECISION_MERIT_RANK' | t }}</dt>
                        <dd>{{ application().meritRank ?? '—' }}</dd>
                        <dt>{{ 'CI_DECISION_DECIDED_BY' | t }}</dt>
                        <dd>
                          {{ application().decidedByName || ('CI_RECORD_SOMEONE' | t) }}
                          @if (application().decidedAt) {
                            · {{ application().decidedAt | date: 'mediumDate' }}
                          }
                        </dd>
                        <dt>{{ 'CI_DECISION_REMARKS' | t }}</dt>
                        <dd>{{ application().decisionRemarks || '—' }}</dd>
                      </dl>
                    </div>
                  } @else {
                    <p class="nothing">
                      <cmp-icon name="inbox-empty" [size]="18" />
                      {{ 'CI_REVIEW_NO_DECISION' | t }}
                    </p>
                  }
                }
                @case ('offer') {
                  @if (offers().length > 0) {
                    @for (offer of offers(); track offer.publicId) {
                      <div class="card">
                        <h3>{{ offer.offerNumber }}</h3>
                        <dl>
                          <dt>{{ 'CI_ADMISSIONS_COL_STATUS' | t }}</dt>
                          <dd>
                            <cmp-status-chip
                              [label]="('CI_OFFER_STATUS_' + offer.status) | t"
                              [tone]="offerTone(offer.status)"
                            />
                          </dd>
                          <dt>{{ 'CI_OFFER_BATCH' | t }}</dt>
                          <dd>{{ offer.batchName || '—' }}</dd>
                          <dt>{{ 'CI_OFFER_TYPE' | t }}</dt>
                          <dd>{{ ('CI_OFFER_TYPE_' + offer.offerType) | t }}</dd>
                          <dt>{{ 'CI_OFFER_TOKEN' | t }}</dt>
                          <dd>{{ offer.tokenAmount ?? '—' }}</dd>
                          <dt>{{ 'CI_OFFER_EXPIRES' | t }}</dt>
                          <dd>{{ offer.expiresAt ? (offer.expiresAt | date: 'medium') : '—' }}</dd>
                          @if (offer.declineReason) {
                            <dt>{{ 'CI_OFFER_DECLINE_REASON' | t }}</dt>
                            <dd>{{ offer.declineReason }}</dd>
                          }
                        </dl>
                      </div>
                    }
                  } @else {
                    <p class="nothing">
                      <cmp-icon name="inbox-empty" [size]="18" />
                      {{ 'CI_REVIEW_NO_OFFER' | t }}
                    </p>
                  }
                }
                @case ('enrolment') {
                  @if (student(); as enrolled) {
                    <div class="card enrolled">
                      <dl>
                        <dt>{{ 'CI_LETTER_STUDENT_CODE' | t }}</dt>
                        <dd>{{ enrolled.studentCode }}</dd>
                        <dt>{{ 'CI_STUDENTS_COL_ROLL' | t }}</dt>
                        <dd>{{ enrolled.rollNumber || '—' }}</dd>
                        <dt>{{ 'CI_STUDENTS_COL_BATCH' | t }}</dt>
                        <dd>{{ enrolled.batchName || '—' }}</dd>
                        <dt>{{ 'CI_STUDENTS_COL_STATUS' | t }}</dt>
                        <dd>
                          <cmp-status-chip
                            [label]="('CI_STUDENT_STATUS_' + enrolled.status) | t"
                            [tone]="enrolled.status === 'ACTIVE' ? 'success' : 'warning'"
                          />
                        </dd>
                      </dl>

                      <!-- A provisional student is admitted but not yet on the
                           rolls proper: the deposit is outstanding, or a
                           document is still unverified. Saying so, and
                           offering the one step that ends it, beats leaving
                           somebody to wonder why they are amber. -->
                      @if (enrolled.status === 'PROVISIONAL') {
                        <p class="why">{{ 'CI_ENROL_PROVISIONAL_WHY' | t }}</p>
                        <div class="acts">
                          <cmp-button
                            variant="primary"
                            size="sm"
                            [busy]="activating()"
                            [disabled]="!everythingVerified()"
                            (click)="activate()"
                          >
                            {{ 'CI_ENROL_ACTIVATE' | t }}
                          </cmp-button>
                          @if (!everythingVerified()) {
                            <span class="blocked">{{ 'CI_ENROL_ACTIVATE_BLOCKED' | t }}</span>
                          }
                        </div>
                      }

                      <cmp-button variant="secondary" size="sm" (click)="openStudent()">
                        <cmp-icon name="student-bold" [size]="14" /> {{ 'CI_ENROL_OPEN_STUDENT' | t }}
                      </cmp-button>
                    </div>
                  } @else {
                    <p class="nothing">
                      <cmp-icon name="inbox-empty" [size]="18" />
                      {{ 'CI_REVIEW_NOT_ENROLLED' | t }}
                    </p>
                  }
                }
                @default {
                  <cmp-application-form
                    readOnly
                    [application]="application()"
                    [cycles]="cycles()"
                    [programs]="programs()"
                  />
                }
              }
            </div>
          </section>

          <!-- What we are about to tell them. -->
          <section class="pane letter">
            <header class="pane-head">
              <h2>{{ 'CI_REVIEW_LETTER' | t }}</h2>
              <div class="letter-tools">
                <cmp-button variant="secondary" size="sm" (click)="print()">
                  <cmp-icon name="download-bold" [size]="14" /> {{ 'CI_LETTER_PRINT' | t }}
                </cmp-button>
                <cmp-button
                  variant="secondary"
                  size="sm"
                  [disabled]="application().applicantEmail === null"
                  (click)="email()"
                >
                  <cmp-icon name="envelope" [size]="14" /> {{ 'CI_LETTER_EMAIL' | t }}
                </cmp-button>
              </div>
            </header>

            <!-- The figures a reader checks the letter against, above the
                 letter itself: reference, where it has reached, what was
                 decided, and whether the institution has stamped it. -->
            <dl class="at-a-glance">
              <div>
                <dt>{{ 'CI_LETTER_REF' | t }}</dt>
                <dd>{{ letterReference() }}</dd>
              </div>
              <div>
                <dt>{{ 'CI_ADMISSIONS_COL_STAGE' | t }}</dt>
                <dd>{{ ('CI_STAGE_' + application().stage) | t }}</dd>
              </div>
              <div>
                <dt>{{ 'CI_ADMISSIONS_COL_DECISION' | t }}</dt>
                <dd>
                  {{ application().decision
                      ? (('CI_DECISION_' + application().decision) | t)
                      : ('CI_REVIEW_UNDECIDED' | t) }}
                </dd>
              </div>
              <div>
                <dt>{{ 'CI_DOCS_TITLE' | t }}</dt>
                <dd>{{ documentsSummary() }}</dd>
              </div>
            </dl>

            <!-- The server's own rendering, not a second copy built here:
                 what is shown is the document that will be printed and sent,
                 down to the stamp. -->
            @if (letter(); as rendered) {
              <div class="scroller paper" [innerHTML]="rendered.markup"></div>

              <p class="esign">
                <cmp-icon [name]="rendered.stamped ? 'check-circle-bold' : 'info'" [size]="14" />
                @if (rendered.stamped) {
                  {{ 'CI_LETTER_STAMPED' | t }} {{ rendered.stampCode }}
                } @else {
                  {{ 'CI_LETTER_NOT_STAMPED' | t }}
                }
              </p>
            } @else {
              <cmp-state-panel mode="loading" />
            }
          </section>
        </div>

        <!-- The decision, at the bottom of what it is a decision about. -->
        <footer class="review">
          <div class="where">
            <span class="muted">{{ 'CI_REVIEW_NEXT' | t }}</span>
            <strong>{{ nextWord() }}</strong>
          </div>

          <div class="acts">
            @if (allows('WITHDRAW')) {
              <cmp-button variant="ghost" [busy]="saving()" (click)="act('WITHDRAW')">
                {{ 'CI_ADMISSIONS_WITHDRAW' | t }}
              </cmp-button>
            }
            @if (allows('DECLINE_OFFER')) {
              <cmp-button variant="secondary" [busy]="saving()" (click)="act('DECLINE_OFFER')">
                {{ 'CI_OFFER_DECLINE' | t }}
              </cmp-button>
            }
            @if (nextStep(); as step) {
              <cmp-button variant="primary" [busy]="saving()" (click)="act(step)">
                {{ actionLabel(step) }}
              </cmp-button>
            }
          </div>
        </footer>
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
    /* No fixed height, and nothing measured. This application runs inside
       campus-core's shell, which scrolls and cannot be told not to, so a page
       that claims a height is guessing at somebody else's layout. Instead the
       two edges stick and the panes are capped in viewport units: whichever
       ancestor does the scrolling, the stepper stays at the top, the review
       bar stays at the bottom, and the reading happens inside the panes. */
    :host {
      display: flex; flex-direction: column; gap: var(--cmp-s4);
      flex: 1; min-height: 0;
    }

    .head {
      display: flex; align-items: center; gap: var(--cmp-s3); flex: none;
      position: sticky; top: 0; z-index: 3;
      padding-bottom: var(--cmp-s3);
      background: var(--cmp-bg, var(--cmp-surface-sunken));
    }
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

    .stepper {
      position: sticky; top: 76px; z-index: 2;
      list-style: none; margin: 0; padding: var(--cmp-s2) var(--cmp-s3);
      display: flex; gap: var(--cmp-s1); overflow-x: auto; flex: none;
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
    }
    .stepper li { flex: 1 0 auto; display: flex; position: relative; }
    .stepper button {
      display: flex; align-items: center; gap: var(--cmp-s2);
      width: 100%;
      padding: var(--cmp-s2) var(--cmp-s3);
      border: 1px solid transparent; border-radius: var(--cmp-r-md);
      background: transparent; cursor: pointer; text-align: left;
      transition: background var(--cmp-fast) var(--cmp-ease);
    }
    .stepper button:hover { background: var(--cmp-surface-sunken); }
    /* The rung being read, which is not the same as the rung it is on. */
    .stepper li.open button {
      background: var(--primaryColor50);
      border-color: var(--primaryColor200);
    }
    /* The line between rungs, drawn on the item rather than between them so
       the last one does not trail off into nothing. */
    .stepper li:not(:last-child)::after {
      content: ''; align-self: center; width: 14px; height: 1px; flex: none;
      background: var(--cmp-border);
    }
    .stepper .dot {
      display: grid; place-items: center;
      width: 22px; height: 22px; flex: none;
      border-radius: 50%;
      border: 1px solid var(--cmp-border);
      background: var(--cmp-surface);
      color: var(--cmp-text-inverse);
    }
    .stepper li.done .dot { background: var(--statusSuccess); border-color: var(--statusSuccess); }
    .stepper li.current .dot { border-color: var(--primaryColor500); box-shadow: 0 0 0 3px var(--primaryColor50); }
    .stepper .what { display: flex; flex-direction: column; min-width: 0; }
    .stepper .label { font: var(--cmp-small); color: var(--cmp-text-muted); white-space: nowrap; }
    .stepper li.done .label, .stepper li.current .label { color: var(--cmp-text); font-weight: 500; }
    .stepper .when { font: var(--cmp-caption); color: var(--cmp-text-muted); white-space: nowrap; }

    .split {
      display: grid;
      /* The letter is a sheet of paper and does not get wider than one; the
         work happens on the left, so the left takes the slack. */
      grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
      gap: var(--cmp-s4);
      flex: 1; min-height: 0;
      /* Capped against the window, not against a parent that has no height of
         its own: the panes scroll inside this, so the page itself stays about
         one screen tall and the review bar is never below the fold. */
      max-height: calc(100dvh - 300px);
      min-height: 420px;
    }
    @media (max-width: 1180px) { .split { grid-template-columns: 1fr; } }

    .pane {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      padding: var(--cmp-s4);
      display: flex; flex-direction: column; min-height: 0;
    }
    .pane-head {
      display: flex; align-items: center; justify-content: space-between;
      gap: var(--cmp-s3); margin-bottom: var(--cmp-s3);
    }
    h2 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .letter-tools { display: flex; gap: var(--cmp-s2); }

    /* The page itself does not scroll. Each pane does, so a reader can hold
       the letter still while they go down the application, and the stepper
       and the review bar never leave the screen. */
    .scroller {
      flex: 1; min-height: 0; overflow-y: auto;
      display: flex; flex-direction: column; gap: var(--cmp-s3);
      padding-right: var(--cmp-s2);
    }
    /* White, like the pane it sits in. A grey slab holding white rows reads
       as a second surface for no reason; the border is enough to group. */
    .card {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
    }
    .card h3 {
      margin: 0 0 var(--cmp-s2);
      font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-muted); text-transform: uppercase; letter-spacing: 0.04em;
    }
    .card dl { display: grid; grid-template-columns: 150px 1fr; gap: 6px var(--cmp-s3); margin: 0; }
    .card dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .card dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .card.enrolled p { margin: 0 0 var(--cmp-s3); font: var(--cmp-small); }

    .offers { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .offers li { display: flex; flex-direction: column; gap: 2px; }
    .offer-head { display: flex; align-items: center; gap: var(--cmp-s2); }
    .offer-head strong { font: var(--cmp-small); font-weight: 600; }
    .offer-line { font: var(--cmp-caption); color: var(--cmp-text-secondary); }

    .paper { display: block; }
    .esign {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: var(--cmp-s3) 0 0; padding-top: var(--cmp-s3);
      border-top: 1px solid var(--cmp-border-subtle);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }

    .at-a-glance {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
      gap: var(--cmp-s3); margin: 0 0 var(--cmp-s3); flex: none;
      padding-bottom: var(--cmp-s3);
      border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .at-a-glance dt { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .at-a-glance dd { margin: 2px 0 0; font: var(--cmp-small); color: var(--cmp-text); }

    .nothing {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary);
    }
    .nothing cmp-icon { color: var(--cmp-text-muted); }
    .card .why { margin: var(--cmp-s2) 0; font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .card .acts { display: flex; align-items: center; gap: var(--cmp-s3); margin-bottom: var(--cmp-s3); }
    .card .blocked { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .review {
      position: sticky; bottom: 0; z-index: 3;
      display: flex; align-items: center; justify-content: space-between;
      gap: var(--cmp-s4); flex-wrap: wrap;
      padding: var(--cmp-s3) var(--cmp-s4);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      flex: none;
    }
    .where { display: flex; flex-direction: column; }
    .where .muted { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .where strong { font: var(--cmp-small); color: var(--cmp-text); }
    .acts { display: flex; gap: var(--cmp-s2); flex-wrap: wrap; }

    /* Printing produces the letter and nothing else: no navigation, no
       record beside it, no buttons that mean nothing on paper. */
    @media print {
      :host { display: block; }
      .head, .stepper, .review, .pane-head, .esign, .record { display: none !important; }
      .split { display: block; }
      .pane.letter { border: 0; padding: 0; }
      .paper { overflow: visible; display: block; }
    }
  `],
})
export class ApplicationDetailPage implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly admissions = inject(AdmissionService);
  private readonly institutions = inject(InstitutionService);
  private readonly programsApi = inject(ProgramService);
  private readonly students = inject(StudentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);
  private readonly sanitizer = inject(DomSanitizer);

  readonly state = signal<AsyncState<AdmissionApplication>>({ status: 'idle' });
  readonly offers = signal<AdmissionOffer[]>([]);
  readonly institutionName = signal('');

  /* The selects on the form show a name, not an identifier, so the lists
     behind them are read too. */
  /** The documents checklist, and whether one is being taken in. */
  readonly documents = signal<ApplicationDocument[]>([]);
  readonly uploading = signal(false);

  readonly cycles = signal<AdmissionCycle[]>([]);
  readonly programs = signal<Program[]>([]);

  /** The letter, as the server rendered it, with its own stylesheet inside. */
  readonly letter = signal<RenderedLetter | null>(null);
  readonly saving = signal(false);

  readonly publicId = signal('');

  /** Which rung the left pane is showing. Not the same as the rung it is on. */
  readonly openStep = signal('application');

  /** The student an enrolled application became, where there is one. */
  readonly student = signal<Student | null>(null);
  readonly activating = signal(false);

  ngOnInit(): void {
    this.publicId.set(this.route.snapshot.paramMap.get('publicId') ?? '');
    this.load();

    this.institutions.findAll().subscribe({
      next: (rows) => this.institutionName.set(rows[0]?.name ?? ''),
      error: () => this.institutionName.set(''),
    });

    this.admissions.cycles().subscribe({
      next: (cycles) => this.cycles.set(cycles),
      error: () => this.cycles.set([]),
    });

    this.programsApi.search({ size: 200 }).subscribe({
      next: (page) => this.programs.set(page.content),
      error: () => this.programs.set([]),
    });
  }

  load(): void {
    this.state.set(loading());
    this.admissions.findById(this.publicId()).subscribe({
      next: (application) => {
        this.state.set(loaded(application));
        this.openStep.set(this.stepFor(application));
        this.loadStudent(application);
      },
      error: (error: Error) => this.state.set(failed(error.message)),
    });

    this.admissions.offers(this.publicId()).subscribe({
      next: (offers) => this.offers.set(offers),
      error: () => this.offers.set([]),
    });

    this.loadLetter();
    this.loadDocuments();
  }

  private loadDocuments(): void {
    this.admissions.documents(this.publicId()).subscribe({
      next: (documents) => this.documents.set(documents),
      error: () => this.documents.set([]),
    });
  }

  /**
   * Acts on one line of the checklist.
   *
   * <p>A verdict that refuses a document asks for a reason, because an
   * applicant told only that their certificate was refused cannot do anything
   * about it. The browser's own prompt is used for that one line rather than
   * a fifth dialog on this page.
   */
  onDocument(event: DocumentAction): void {
    const document = event.document;

    if (event.action === 'UPLOAD' && event.file) {
      this.uploading.set(true);
      this.admissions
        .uploadDocument(this.publicId(), document.documentType, event.file)
        .subscribe({
          next: (documents) => {
            this.uploading.set(false);
            this.documents.set(documents);
            this.toasts.success(this.translations.translate('CI_DOCS_UPLOADED'));
          },
          error: (error: Error) => {
            this.uploading.set(false);
            this.toasts.failure(error.message
              || this.translations.translate('CI_STATE_FAILED'));
          },
        });
      return;
    }

    if (document.publicId === null) {
      return;
    }

    if (event.action === 'OPEN' || event.action === 'DOWNLOAD') {
      this.showDocument(document, event.action);
      return;
    }

    if (event.action === 'VERIFY') {
      this.recordVerdict(document.publicId, 'VERIFIED', null);
      return;
    }

    if (event.action === 'REJECT') {
      const reason = window.prompt(this.translations.translate('CI_DOCS_REJECT_WHY'));
      if (reason !== null && reason.trim() !== '') {
        this.recordVerdict(document.publicId, 'REJECTED', reason);
      }
    }
  }

  private recordVerdict(documentPublicId: string, status: DocumentVerification,
                        reason: string | null): void {
    this.admissions.verifyDocument(documentPublicId, status, reason).subscribe({
      next: (documents) => {
        this.documents.set(documents);
        this.toasts.success(this.translations.translate('CI_DOCS_CHECKED'));
      },
      error: (error: Error) => this.onFailure(error),
    });
  }

  /**
   * Shows the file, or saves it.
   *
   * <p>Fetched through the API either way, so the access token goes with it.
   * A link to the endpoint would open a tab with no token and be refused.
   */
  private showDocument(document: ApplicationDocument, action: 'OPEN' | 'DOWNLOAD'): void {
    if (document.publicId === null) {
      return;
    }
    this.admissions.documentFile(document.publicId).subscribe({
      next: (blob) => {
        if (action === 'OPEN') {
          openInTab(blob);
        } else {
          saveAs(blob, document.fileName);
        }
      },
      error: (error: Error) => this.onFailure(error),
    });
  }

  /**
   * Reads the letter the server would send.
   *
   * <p>Trusted deliberately. The markup is this application's own template
   * with every value escaped on the server, and it carries the stylesheet it
   * is printed with - which Angular's sanitiser would strip, leaving a
   * document that looked nothing like the one the applicant receives.
   */
  private loadLetter(): void {
    this.letter.set(null);

    this.admissions.letter(this.publicId()).subscribe({
      next: (letter) => this.letter.set({
        markup: this.sanitizer.bypassSecurityTrustHtml(
          `<style>${letter.css}</style>${letter.html}`),
        stamped: letter.stamped,
        stampCode: letter.stampCode,
      }),
      error: () => this.letter.set(null),
    });
  }

  application(): AdmissionApplication {
    const current = this.state();
    if (current.status !== 'loaded') {
      throw new Error('The application is read only once it has loaded.');
    }
    return current.value;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  /** The offer the letter speaks for: the open one, else the most recent. */
  liveOffer(): AdmissionOffer | null {
    const offers = this.offers();
    return offers.find((offer) => offer.live) ?? offers[0] ?? null;
  }

  /**
   * Which rung to open on.
   *
   * <p>The one the application is standing on, because that is the work
   * waiting to be done. A reader who wants another clicks it.
   */
  private stepFor(application: AdmissionApplication): string {
    switch (application.stage) {
      case 'ENROLLED':
        return 'enrolment';
      case 'OFFER_ISSUED':
      case 'OFFER_ACCEPTED':
      case 'FEE_PENDING':
        return 'offer';
      case 'MERIT_LIST':
        return 'decision';
      case 'SUBMITTED':
      case 'DOCUMENTS_PENDING':
      case 'UNDER_VERIFICATION':
        return 'documents';
      default:
        return 'application';
    }
  }

  private loadStudent(application: AdmissionApplication): void {
    const publicId = application.enrolledStudentPublicId;
    if (publicId === null) {
      this.student.set(null);
      return;
    }

    this.students.findById(publicId).subscribe({
      next: (student) => this.student.set(student),
      error: () => this.student.set(null),
    });
  }

  /**
   * Whether every document the institution asked for has been verified.
   *
   * <p>What stands between provisional and on the rolls. A student activated
   * with an unchecked certificate is the case this screen exists to prevent.
   */
  everythingVerified(): boolean {
    const asked = this.documents().filter((document) => document.required);
    return asked.length > 0
        && asked.every((document) => document.verificationStatus === 'VERIFIED');
  }

  /**
   * Puts a provisional student on the rolls.
   *
   * <p>Enrolment leaves them provisional on purpose: admitted, but with
   * something outstanding. This is the step that says the outstanding thing
   * is done, and it goes through the student's own status endpoint so the
   * change lands in their history like every other.
   */
  activate(): void {
    const enrolled = this.student();
    if (enrolled === null) {
      return;
    }

    this.activating.set(true);
    this.students
      .changeStatus(enrolled.publicId, 'ACTIVE',
        this.translations.translate('CI_ENROL_ACTIVATE_REASON'))
      .subscribe({
        next: (student) => {
          this.activating.set(false);
          this.student.set(student);
          this.toasts.success(this.translations.translate('CI_ENROL_ACTIVATED'));
        },
        error: (error: Error) => {
          this.activating.set(false);
          this.onFailure(error);
        },
      });
  }

  /** What the open pane is called. */
  paneTitle(): string {
    switch (this.openStep()) {
      case 'documents': return this.translations.translate('CI_DOCS_TITLE');
      case 'decision': return this.translations.translate('CI_DECISION_TITLE');
      case 'offer': return this.translations.translate('CI_OFFER_TITLE');
      case 'enrolment': return this.translations.translate('CI_ENROL_TITLE');
      default: return this.translations.translate('CI_REVIEW_APPLICATION');
    }
  }

  /** The reference the letter carries, for the summary beside it. */
  letterReference(): string {
    return this.liveOffer()?.offerNumber ?? this.application().applicationNumber;
  }

  /** How much of the checklist is in, for the summary beside the letter. */
  documentsSummary(): string {
    const asked = this.documents().filter((document) => document.required);
    const verified = asked.filter(
      (document) => document.verificationStatus === 'VERIFIED').length;
    return `${verified} / ${asked.length} ${this.translations.translate('CI_DOCS_VERIFIED_SHORT')}`;
  }

  // ---- The ladder ---------------------------------------------------------

  /**
   * The five rungs a reader thinks in.
   *
   * <p>Not the twelve the database keeps: "documents pending" and "under
   * verification" are both "being checked" to the person reading the page,
   * and a stepper with twelve dots is a diagram rather than a summary.
   */
  steps(): Step[] {
    const application = this.application();
    return [
      {
        key: 'application',
        label: this.translations.translate('CI_STEP_APPLICATION'),
        stages: ['ENQUIRY', 'FORM_STARTED'],
        on: null,
      },
      {
        key: 'documents',
        label: this.translations.translate('CI_STEP_DOCUMENTS'),
        stages: ['SUBMITTED', 'DOCUMENTS_PENDING', 'UNDER_VERIFICATION', 'INTERVIEW_SCHEDULED'],
        on: application.submittedAt,
      },
      {
        key: 'decision',
        label: this.translations.translate('CI_STEP_DECIDED'),
        stages: ['MERIT_LIST'],
        on: application.decidedAt,
      },
      {
        key: 'offer',
        label: this.translations.translate('CI_STEP_OFFERED'),
        stages: ['OFFER_ISSUED', 'OFFER_ACCEPTED', 'FEE_PENDING'],
        on: this.liveOffer()?.issuedAt ?? null,
      },
      {
        key: 'enrolment',
        label: this.translations.translate('CI_STEP_ENROLLED'),
        stages: ['ENROLLED'],
        on: null,
      },
    ];
  }

  /** Where this rung stands: passed, standing on it, or still ahead. */
  stateOf(step: Step): 'done' | 'current' | 'ahead' {
    const order = this.steps().map((row) => row.key);
    const currentKey = this.steps()
      .find((row) => row.stages.includes(this.application().stage))?.key;

    if (currentKey === undefined) {
      /* Closed: nothing is current, and what happened still happened. */
      return step.on === null ? 'ahead' : 'done';
    }
    const here = order.indexOf(currentKey);
    const mine = order.indexOf(step.key);
    if (mine < here) {
      return 'done';
    }
    return mine === here ? 'current' : 'ahead';
  }

  stateWord(step: Step): string {
    const state = this.stateOf(step);
    if (state === 'done') {
      return this.translations.translate('CI_STEP_DONE');
    }
    return state === 'current'
      ? this.translations.translate('CI_STEP_HERE')
      : this.translations.translate('CI_STEP_AHEAD');
  }

  // ---- Acting -------------------------------------------------------------

  allows(action: ApplicationAction): boolean {
    return (this.application().allowedActions ?? []).includes(action);
  }

  nextStep(): string | null {
    const allowed = this.application().allowedActions ?? [];
    for (const step of ['SUBMIT', 'DECIDE', 'ISSUE_OFFER', 'ACCEPT_OFFER', 'ENROL']) {
      if (allowed.includes(step as ApplicationAction)) {
        return step;
      }
    }
    return null;
  }

  actionLabel(action: string): string {
    switch (action) {
      case 'SUBMIT': return this.translations.translate('CI_ADMISSIONS_SUBMIT');
      case 'DECIDE': return this.translations.translate('CI_DECISION_TITLE');
      case 'ISSUE_OFFER': return this.translations.translate('CI_OFFER_ISSUE');
      case 'ACCEPT_OFFER': return this.translations.translate('CI_OFFER_ACCEPT');
      case 'ENROL': return this.translations.translate('CI_ENROL_TITLE');
      default: return this.translations.translate('CI_ADMISSIONS_VIEW');
    }
  }

  /** What the bar says is waiting. */
  nextWord(): string {
    const step = this.nextStep();
    return step === null
      ? this.translations.translate('CI_REVIEW_NOTHING')
      : this.actionLabel(step);
  }

  /**
   * Takes the step.
   *
   * <p>The ones that need an answer - a decision, a batch, how they enrol -
   * are taken on the list, which already owns those dialogs. This page sends
   * the reader there with the application in hand rather than growing a
   * second copy of each form.
   */
  act(action: string): void {
    if (action === 'SUBMIT') {
      this.saving.set(true);
      this.admissions.submit(this.publicId()).subscribe({
        next: () => {
          this.saving.set(false);
          /* The letter and the stepper follow the stage, so both are re-read. */
          this.load();
          this.toasts.success(this.translations.translate('CI_ADMISSIONS_SUBMITTED'));
        },
        error: (error: Error) => this.onFailure(error),
      });
      return;
    }

    if (action === 'ACCEPT_OFFER') {
      this.saving.set(true);
      this.admissions.acceptOffer(this.publicId()).subscribe({
        next: () => {
          this.saving.set(false);
          this.load();
          this.toasts.success(this.translations.translate('CI_OFFER_ACCEPTED'));
        },
        error: (error: Error) => this.onFailure(error),
      });
      return;
    }

    /* Everything else asks a question, and the list owns those dialogs. */
    this.router.navigate(['/admissions/applications'], {
      queryParams: { act: action, application: this.publicId() },
    });
  }

  private onFailure(error: Error): void {
    this.saving.set(false);
    this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
  }

  // ---- The letter ---------------------------------------------------------

  /** The browser's own print, which is also how a PDF is produced. */
  print(): void {
    window.print();
  }

  /**
   * Hands the letter to the reader's own mail client.
   *
   * <p>Not sent from the server: this product has no mail route for an offer
   * yet, and a button that claimed to send one would be a lie. The client
   * opens addressed and titled, with the letter to be attached from the
   * print dialog.
   */
  email(): void {
    const application = this.application();
    if (application.applicantEmail === null) {
      return;
    }

    const subject = `${this.translations.translate('CI_LETTER_EMAIL_SUBJECT')} `
      + `${application.applicationNumber}`;
    const body = `${this.translations.translate('CI_LETTER_EMAIL_BODY')}`;
    window.location.href = `mailto:${application.applicantEmail}`
      + `?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
  }

  // ---- Words --------------------------------------------------------------

  subtitle(): string {
    const application = this.application();
    return [application.applicationNumber, application.cycleName, application.programName]
      .filter((part) => part !== null && part !== '')
      .join(' · ');
  }

  initials(): string {
    const application = this.application();
    const name = (application.applicantName ?? '').trim();
    if (name === '') {
      return application.applicationNumber.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  goBack(): void {
    this.router.navigate(['/admissions/applications']);
  }

  goEdit(): void {
    this.router.navigate(['/admissions/applications'], {
      queryParams: { act: 'EDIT', application: this.publicId() },
    });
  }

  openStudent(): void {
    const student = this.application().enrolledStudentPublicId;
    if (student !== null) {
      this.router.navigate(['/students/directory', student]);
    }
  }

  stageTone(stage: ApplicationStage): ChipTone {
    switch (stage) {
      case 'ENROLLED': return 'success';
      case 'OFFER_ACCEPTED': return 'success';
      case 'OFFER_ISSUED': return 'info';
      case 'MERIT_LIST': return 'info';
      case 'FEE_PENDING': return 'warning';
      case 'DOCUMENTS_PENDING': return 'warning';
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

  offerTone(status: string): ChipTone {
    switch (status) {
      case 'ACCEPTED': return 'success';
      case 'ISSUED': return 'info';
      case 'DECLINED': return 'danger';
      case 'EXPIRED': return 'warning';
      default: return 'neutral';
    }
  }
}
