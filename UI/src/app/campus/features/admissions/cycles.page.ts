import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { AdmissionCycle } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { ToastService } from '../../ui/toast.service';
import { AdmissionService } from './admission.service';
import { CycleFormComponent } from './cycle-form.component';

/**
 * The intakes this institution admits to.
 *
 * <p>Its own screen rather than a strip on the applications page, because an
 * intake outlives the applications filed under it: it is opened before there
 * are any, closed while they are still moving, and read years later to answer
 * how an admissions year went.
 *
 * <p>Closing an intake stops new applications and nothing else. The ones
 * already filed carry on through the process, which is the only behaviour
 * that makes sense in March when the window shut in January.
 */
@Component({
  selector: 'cmp-cycles-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, CycleFormComponent, DataTableComponent, DatePipe,
    FormDialogComponent, IconComponent, PageHeaderComponent, RowMenuComponent,
    StatusChipComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_CYCLES_TITLE' | t"
      [description]="'CI_CYCLES_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" (click)="openForm(null)">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_CYCLE_NEW' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        [emptyTitle]="'CI_CYCLES_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_CYCLES_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-cycle let-column="column">
          @switch (column.key) {
            @case ('intake') {
              <div class="lines">
                <span class="line1">{{ cycle.name }}</span>
                <span class="line2">{{ cycle.code }}</span>
              </div>
            }
            @case ('window') {
              {{ windowOf(cycle) }}
            }
            @case ('fee') {
              {{ cycle.applicationFee === null ? '—' : cycle.applicationFee }}
            }
            @case ('validity') {
              {{ cycle.offerValidityDays === null ? '—' : validityOf(cycle) }}
            }
            @case ('applications') {
              <span class="figure">{{ cycle.applications }}</span>
            }
            @case ('status') {
              <cmp-status-chip
                [label]="('CI_CYCLE_STATUS_' + cycle.status) | t"
                [tone]="toneFor(cycle.status)"
              />
            }
            @case ('actions') {
              <cmp-row-menu
                [items]="rowMenuItems(cycle)"
                [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                (select)="onRowAction($event, cycle)"
              />
            }
            @default {
              {{ cycle[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (editing() !== undefined) {
      <cmp-form-dialog
        icon="calendar-blank-bold"
        size="md"
        [title]="(editing() === null ? 'CI_CYCLE_NEW' : 'CI_CYCLE_EDIT') | t"
        [canSubmit]="formValid()"
        [busy]="saving()"
        [submitLabel]="(editing() === null ? 'CI_ACTION_CREATE' : 'CI_ACTION_SAVE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="save()"
        (cancel)="closeForm()"
      >
        <cmp-cycle-form
          [cycle]="editing() ?? null"
          [suggestedCode]="suggestedCode()"
          [fieldErrors]="fieldErrors()"
          (validityChange)="formValid.set($event)"
        />
      </cmp-form-dialog>
    }
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); flex: 1; min-height: 0; }
    cmp-card { flex: 1; min-height: 0; }

    .lines { display: flex; flex-direction: column; min-width: 0; }
    .line1 { font: var(--cmp-small); font-weight: 500; color: var(--cmp-text); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .figure { font-variant-numeric: tabular-nums; }
  `],
})
export class CyclesPage implements OnInit {

  private readonly admissions = inject(AdmissionService);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);
  private readonly router = inject(Router);

  @ViewChild(CycleFormComponent) private form?: CycleFormComponent;

  readonly state = signal<AsyncState<AdmissionCycle[]>>({ status: 'idle' });

  /**
   * The intake in the dialog.
   *
   * <p>Three states, not two: undefined is "no dialog", null is "a new one",
   * and a cycle is "this one". A boolean beside a value would let the two
   * disagree.
   */
  readonly editing = signal<AdmissionCycle | null | undefined>(undefined);

  /** A code the server says is free, read before a new intake's dialog opens. */
  readonly suggestedCode = signal('');

  readonly formValid = signal(false);
  readonly saving = signal(false);
  readonly fieldErrors = signal<Record<string, string>>({});

  readonly columns: TableColumn<AdmissionCycle>[] = [
    { header: 'CI_CYCLES_COL_INTAKE', key: 'intake', width: 'minmax(0, 1.4fr)' },
    { header: 'CI_CYCLES_COL_WINDOW', key: 'window', width: 'minmax(0, 1fr)' },
    { header: 'CI_CYCLES_COL_FEE', key: 'fee', width: '120px', numeric: true },
    { header: 'CI_CYCLES_COL_VALIDITY', key: 'validity', width: '140px' },
    { header: 'CI_CYCLES_COL_APPLICATIONS', key: 'applications', width: '120px', numeric: true },
    { header: 'CI_ADMISSIONS_COL_STATUS', key: 'status', width: '130px' },
    { header: 'CI_STUDENTS_COL_ACTIONS', key: 'actions', width: '64px' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.admissions.cycles().subscribe({
      next: (cycles) => this.state.set(loaded(cycles)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  // ---- The menu -----------------------------------------------------------

  rowMenuItems(cycle: AdmissionCycle): RowMenuItem[] {
    const items: RowMenuItem[] = [
      {
        key: 'APPLICATIONS',
        label: this.translations.translate('CI_CYCLES_SEE_APPLICATIONS'),
        icon: 'user-list-bold',
      },
      { key: 'EDIT', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
    ];

    /* A cancelled intake is not reopened: it was called off, and its window
       is history rather than a switch. */
    if (cycle.status !== 'CANCELLED') {
      items.push({
        key: 'TOGGLE',
        label: this.translations.translate(
          cycle.status === 'OPEN' ? 'CI_CYCLE_CLOSE' : 'CI_CYCLE_OPEN'),
        icon: cycle.status === 'OPEN' ? 'lock-bold' : 'sign-in-bold',
      });
    }
    return items;
  }

  onRowAction(action: string, cycle: AdmissionCycle): void {
    switch (action) {
      case 'APPLICATIONS':
        /* The applications screen opens on this intake, which is what
           somebody asking "how is this one going?" meant. */
        this.router.navigate(['/admissions/applications'], {
          queryParams: { cycle: cycle.publicId },
        });
        return;
      case 'EDIT':
        this.openForm(cycle);
        return;
      case 'TOGGLE':
        this.toggle(cycle);
        return;
      default:
    }
  }

  // ---- Acting -------------------------------------------------------------

  /**
   * Opens the dialog, with a free code already in it for a new intake.
   *
   * <p>The code is asked for first and the dialog opens on the answer, so the
   * field is never filled in under somebody's cursor. If the server cannot
   * answer, the dialog opens with the box empty rather than not at all - a
   * suggestion is a convenience, not a precondition.
   */
  openForm(cycle: AdmissionCycle | null): void {
    this.fieldErrors.set({});
    this.formValid.set(cycle !== null);

    if (cycle !== null) {
      this.suggestedCode.set('');
      this.editing.set(cycle);
      return;
    }

    this.admissions.suggestCycleCode().subscribe({
      next: (suggestion) => {
        this.suggestedCode.set(suggestion.code);
        this.formValid.set(false);
        this.editing.set(null);
      },
      error: () => {
        this.suggestedCode.set('');
        this.editing.set(null);
      },
    });
  }

  closeForm(): void {
    this.editing.set(undefined);
    this.fieldErrors.set({});
  }

  save(): void {
    const form = this.form;
    if (form === undefined) {
      return;
    }
    if (!form.form.valid) {
      form.markTouched();
      return;
    }

    const existing = this.editing() ?? null;
    const request = form.toRequest();
    this.saving.set(true);

    const call = existing === null
      ? this.admissions.createCycle(request)
      : this.admissions.updateCycle(existing.publicId, request);

    call.subscribe({
      next: () => {
        this.saving.set(false);
        this.closeForm();
        this.load();
        this.toasts.success(this.translations.translate(
          existing === null ? 'CI_CYCLE_CREATED' : 'CI_CYCLE_UPDATED'));
      },
      error: (error: Error) => this.onFailure(error),
    });
  }

  /** Starts an intake taking applications, or stops it. */
  private toggle(cycle: AdmissionCycle): void {
    const opening = cycle.status !== 'OPEN';
    this.saving.set(true);

    this.admissions.setCycleOpen(cycle.publicId, opening).subscribe({
      next: () => {
        this.saving.set(false);
        this.load();
        this.toasts.success(this.translations.translate(
          opening ? 'CI_CYCLE_OPENED' : 'CI_CYCLE_CLOSED_DONE'));
      },
      error: (error: Error) => this.onFailure(error),
    });
  }

  private onFailure(error: Error): void {
    this.saving.set(false);
    if (error instanceof ApiRequestError && error.hasFieldErrors) {
      this.fieldErrors.set(error.fields);
      return;
    }
    this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
  }

  // ---- Words --------------------------------------------------------------

  /** The window as one line, which is how it is read. */
  windowOf(cycle: AdmissionCycle): string {
    const pipe = new DatePipe('en-GB');
    const opens = cycle.opensOn === null ? '—' : pipe.transform(cycle.opensOn, 'd MMM y');
    const closes = cycle.closesOn === null ? '—' : pipe.transform(cycle.closesOn, 'd MMM y');
    return `${opens} – ${closes}`;
  }

  validityOf(cycle: AdmissionCycle): string {
    return `${cycle.offerValidityDays} ${this.translations.translate('CI_OFFER_DAYS')}`;
  }

  toneFor(status: string): ChipTone {
    switch (status) {
      case 'OPEN': return 'success';
      case 'DRAFT': return 'info';
      case 'CLOSED': return 'neutral';
      case 'CANCELLED': return 'danger';
      default: return 'neutral';
    }
  }
}
