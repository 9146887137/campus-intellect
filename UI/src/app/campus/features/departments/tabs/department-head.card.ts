import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import { DepartmentHead, DepartmentHeadCandidate } from '../../../core/models/campus.models';
import { ButtonComponent } from '../../../ui/button.component';
import { IconComponent } from '../../../ui/icon.component';
import { ModalComponent } from '../../../ui/modal.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { ToastService } from '../../../ui/toast.service';
import { DepartmentService } from '../department.service';

/**
 * Who heads the department, and the two acts that change it.
 *
 * An appointment, not a form field. Who runs a department is a decision with
 * a date behind it, and putting it on the edit form would let it change by
 * accident while somebody corrected a phone number - with no record of when
 * or by whom.
 *
 * The picker offers only the staff the server will accept: active, permanent,
 * teaching members of this same department. An administrator asking "why is
 * Professor X not here?" is answered by the note under the list rather than
 * by a refusal after they have chosen.
 */
@Component({
  selector: 'cmp-department-head-card',
  standalone: true,
  imports: [
    ButtonComponent, DatePipe, IconComponent, ModalComponent, StatePanelComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="card">
      <header>
        <h3>
          <cmp-icon name="user-bold" [size]="16" />
          {{ 'CI_DEPT_HEAD_TITLE' | t }}
        </h3>

        @if (state().status === 'loaded') {
          <div class="actions">
            <cmp-button variant="secondary" size="sm" (click)="openPicker()">
              {{ (head()!.vacant ? 'CI_DEPT_HEAD_APPOINT' : 'CI_DEPT_HEAD_CHANGE') | t }}
            </cmp-button>
            @if (!head()!.vacant) {
              <cmp-button variant="ghost" size="sm" [busy]="vacating()" (click)="vacate()">
                {{ 'CI_DEPT_HEAD_VACATE' | t }}
              </cmp-button>
            }
          </div>
        }
      </header>

      @switch (state().status) {
        @case ('loaded') {
          @if (head()!.vacant) {
            <p class="vacant">
              <cmp-icon name="warning-bold" [size]="16" />
              {{ 'CI_DEPT_HEAD_NONE' | t }}
            </p>
          } @else {
            <div class="who">
              <span class="avatar" aria-hidden="true">{{ initials(head()!.fullName, head()!.employeeCode) }}</span>
              <div class="names">
                <strong>{{ head()!.fullName || head()!.employeeCode }}</strong>
                <span class="post">{{ head()!.designation || '—' }}</span>
                <span class="since">
                  {{ 'CI_DEPT_HEAD_SINCE' | t }}
                  {{ head()!.since ? (head()!.since | date: 'mediumDate') : '—' }}
                  · {{ head()!.employeeCode }}
                </span>
              </div>
            </div>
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

    @if (picking()) {
      <cmp-modal
        [title]="'CI_DEPT_HEAD_PICK_TITLE' | t"
        [subtitle]="'CI_DEPT_HEAD_PICK_NOTE' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        size="md"
        (dismiss)="closePicker()"
      >
        @switch (candidates().status) {
          @case ('loaded') {
            @if (candidates().status === 'loaded' && people().length === 0) {
              <p class="empty">{{ 'CI_DEPT_HEAD_NO_CANDIDATES' | t }}</p>
            } @else {
              <ul class="candidates">
                @for (person of people(); track person.staffPublicId) {
                  <li>
                    <button
                      type="button"
                      class="candidate"
                      [class.chosen]="chosen() === person.staffPublicId"
                      [attr.aria-pressed]="chosen() === person.staffPublicId"
                      (click)="choose(person)"
                    >
                      <span class="avatar" aria-hidden="true">{{ initials(person.fullName, person.employeeCode) }}</span>
                      <span class="names">
                        <strong>{{ person.fullName || person.employeeCode }}</strong>
                        <span class="post">
                          {{ person.designation }} · {{ person.employeeCode }}
                          @if (person.highestQualification) {
                            · {{ person.highestQualification }}
                          }
                        </span>
                      </span>
                      @if (person.current) {
                        <span class="badge">{{ 'CI_DEPT_HEAD_CURRENT' | t }}</span>
                      }
                      @if (chosen() === person.staffPublicId) {
                        <cmp-icon name="check-circle-bold" [size]="18" />
                      }
                    </button>
                  </li>
                }
              </ul>
            }
          }
          @case ('failed') {
            <cmp-state-panel mode="failed" [message]="candidateFailure()" (retry)="loadCandidates()" />
          }
          @default {
            <cmp-state-panel mode="loading" />
          }
        }

        <div modalFooter class="footer">
          <cmp-button variant="ghost" (click)="closePicker()">{{ 'CI_ACTION_CANCEL' | t }}</cmp-button>
          <cmp-button
            variant="primary"
            [busy]="appointing()"
            [disabled]="chosen() === null"
            (click)="appoint()"
          >
            {{ 'CI_DEPT_HEAD_APPOINT' | t }}
          </cmp-button>
        </div>
      </cmp-modal>
    }
  `,
  styles: [`
    :host { display: block; }
    .card {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
      display: flex; flex-direction: column; gap: var(--cmp-s3);
    }
    header { display: flex; align-items: center; justify-content: space-between; gap: var(--cmp-s3); flex-wrap: wrap; }
    h3 {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text);
    }
    h3 cmp-icon { color: var(--cmp-text-muted); }
    .actions { display: flex; align-items: center; gap: var(--cmp-s2); }

    .who { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .names { display: flex; flex-direction: column; min-width: 0; line-height: 1.3; }
    .names strong { font: var(--cmp-body-strong); color: var(--cmp-text); }
    .post { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .since { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .avatar {
      width: 40px; height: 40px; flex: none;
      display: grid; place-items: center;
      border-radius: 50%;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-body-strong);
    }

    /* A vacant post is a state of the institution, not a fault of the page. */
    .vacant {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; padding: var(--cmp-s3);
      border-radius: var(--cmp-r-md);
      background: var(--statusWarningBg); color: var(--statusWarning);
      font: var(--cmp-small);
    }

    .candidates { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .candidate {
      width: 100%;
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
      cursor: pointer; text-align: left;
      transition: border-color var(--cmp-fast) var(--cmp-ease), background var(--cmp-fast) var(--cmp-ease);
    }
    .candidate:hover { background: var(--cmp-surface-sunken); }
    .candidate.chosen { border-color: var(--accentColor500); background: var(--accentColor50, var(--cmp-surface-sunken)); }
    .candidate cmp-icon { color: var(--accentColor600); margin-left: auto; }
    .candidate .names { flex: 1; }
    .badge {
      padding: 2px var(--cmp-s2); border-radius: 999px;
      background: var(--cmp-surface-sunken); color: var(--cmp-text-secondary);
      font: var(--cmp-caption);
    }
    .empty { margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted); }
    .footer { display: flex; justify-content: flex-end; gap: var(--cmp-s2); }
  `],
})
export class DepartmentHeadCard implements OnInit {

  /** The department whose post this is. */
  @Input({ required: true }) departmentPublicId!: string;

  private readonly departments = inject(DepartmentService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  readonly state = signal<AsyncState<DepartmentHead>>({ status: 'idle' });
  readonly candidates = signal<AsyncState<DepartmentHeadCandidate[]>>({ status: 'idle' });

  readonly picking = signal(false);
  readonly chosen = signal<string | null>(null);
  readonly appointing = signal(false);
  readonly vacating = signal(false);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.departments.head(this.departmentPublicId).subscribe({
      next: (head) => this.state.set(loaded(head)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  head(): DepartmentHead | null {
    const current = this.state();
    return current.status === 'loaded' ? current.value : null;
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  // ---- Choosing somebody --------------------------------------------------

  openPicker(): void {
    this.chosen.set(this.head()?.staffPublicId ?? null);
    this.picking.set(true);
    this.loadCandidates();
  }

  closePicker(): void {
    this.picking.set(false);
  }

  loadCandidates(): void {
    this.candidates.set(loading());
    this.departments.headCandidates(this.departmentPublicId).subscribe({
      next: (people) => this.candidates.set(loaded(people)),
      error: (error: Error) => this.candidates.set(failed(error.message)),
    });
  }

  people(): DepartmentHeadCandidate[] {
    const current = this.candidates();
    return current.status === 'loaded' ? current.value : [];
  }

  candidateFailure(): string {
    const current = this.candidates();
    return current.status === 'failed' ? current.message : '';
  }

  choose(person: DepartmentHeadCandidate): void {
    this.chosen.set(person.staffPublicId);
  }

  // ---- The two acts -------------------------------------------------------

  appoint(): void {
    const staffPublicId = this.chosen();
    if (staffPublicId === null) {
      return;
    }

    this.appointing.set(true);
    this.departments.appointHead(this.departmentPublicId, staffPublicId).subscribe({
      next: (head) => {
        this.appointing.set(false);
        this.picking.set(false);
        this.state.set(loaded(head));
        this.toasts.success(
          `${head.fullName || head.employeeCode} ${this.translations.translate('CI_DEPT_HEAD_APPOINTED')}`);
      },
      error: (error: Error) => {
        this.appointing.set(false);
        /* The server's own words. It refuses by naming the rule - "on a
           contract appointment", "belongs to another department" - and
           replacing that with a generic failure would lose the one thing the
           reader can act on. */
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  vacate(): void {
    this.vacating.set(true);
    this.departments.vacateHead(this.departmentPublicId).subscribe({
      next: (head) => {
        this.vacating.set(false);
        this.state.set(loaded(head));
        this.toasts.success(this.translations.translate('CI_DEPT_HEAD_VACATED'));
      },
      error: (error: Error) => {
        this.vacating.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  /** Two letters for the circle, from their name or their code. */
  initials(fullName: string | null, employeeCode: string | null): string {
    const name = (fullName ?? '').trim();
    if (name === '') {
      return (employeeCode ?? '').slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }
}
