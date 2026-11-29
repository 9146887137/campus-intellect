import { ActivatedRoute } from '@angular/router';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiRequestError } from '../../core/api/api-request.error';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { Batch, BatchRequest, Program } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog.component';
import { DataTableComponent, TableColumn } from '../../ui/data-table.component';
import { FormDialogComponent } from '../../ui/form-dialog.component';
import { FormSectionComponent } from '../../ui/form-section.component';
import { IconComponent } from '../../ui/icon.component';
import { ModalComponent } from '../../ui/modal.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { RowMenuComponent, RowMenuItem } from '../../ui/row-menu.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';
import { TextFieldComponent } from '../../ui/text-field.component';
import { ToastService } from '../../ui/toast.service';
import { ProgramService } from '../programs/program.service';
import { BatchService } from './batch.service';

/**
 * The intake groups each programme takes.
 *
 * <p>A batch is the year group students join together, and it is the step
 * between opening a programme and admitting anybody: an offer puts somebody
 * into a batch, and entering an existing student picks one. A programme with
 * no batch cannot take students, which the empty state says plainly.
 *
 * <p>The form is small on purpose - a programme, a code, a name and how many
 * places. The code is suggested from the programme and the year, because that
 * is what institutions call these anyway, and the expected graduation year
 * follows from the programme's length unless somebody says otherwise.
 */
@Component({
  selector: 'cmp-batches-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, ConfirmDialogComponent, DataTableComponent,
    FormDialogComponent, FormSectionComponent, IconComponent, ModalComponent, PageHeaderComponent,
    ReactiveFormsModule, RowMenuComponent, SelectFieldComponent, StatusChipComponent,
    TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_BATCHES_TITLE' | t"
      [description]="'CI_BATCHES_DESCRIPTION' | t"
    >
      <cmp-button variant="primary" [disabled]="programs().length === 0" (click)="openCreate()">
        <cmp-icon name="plus" [size]="16" /> {{ 'CI_BATCHES_ADD' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card flush fill>
      <div class="toolbar">
        <span class="showing">{{ showingLabel() }}</span>
        <div class="tools">
          <cmp-select-field
            controlId="batch-program-filter"
            [label]="''"
            [options]="programOptions()"
            [placeholder]="'CI_BATCHES_FILTER_ALL' | t"
            (selectionChange)="onProgramFilter($event)"
          />
        </div>
      </div>

      <cmp-data-table
        [state]="state()"
        [columns]="columns"
        rowKey="publicId"
        [emptyTitle]="'CI_BATCHES_EMPTY_TITLE' | t"
        [emptyMessage]="'CI_BATCHES_EMPTY_MESSAGE' | t"
        (retry)="load()"
      >
        <ng-template #cell let-batch let-column="column">
          @switch (column.key) {
            @case ('name') {
              <div class="lines">
                <span class="line1">{{ batch.name }}</span>
                <span class="line2">{{ batch.code }}</span>
              </div>
            }
            @case ('programme') {
              {{ batch.programName || '—' }}
            }
            @case ('places') {
              <div class="lines">
                <span class="line1">{{ batch.students }} / {{ batch.intakeCapacity ?? '—' }}</span>
                <span class="line2">{{ placesLeftLabel(batch) }}</span>
              </div>
            }
            @case ('graduates') {
              {{ batch.expectedGraduationYear ?? '—' }}
            }
            @case ('status') {
              <cmp-status-chip
                [label]="statusKeyFor(batch.status) | t"
                [tone]="toneFor(batch.status)"
              />
            }
            @case ('actions') {
              <cmp-row-menu
                [items]="rowMenuItems(batch)"
                [triggerLabel]="'CI_ACTION_ROW_MENU' | t"
                (select)="onRowAction($event, batch)"
              />
            }
            @default {
              {{ batch[column.field] ?? '—' }}
            }
          }
        </ng-template>
      </cmp-data-table>
    </cmp-card>

    @if (editing()) {
      <cmp-form-dialog
        icon="users-bold"
        [title]="(editingBatch() ? 'CI_BATCHES_EDIT' : 'CI_BATCHES_ADD') | t"
        [canSubmit]="form.valid"
        [busy]="saving()"
        [submitLabel]="(editingBatch() ? 'CI_ACTION_SAVE' : 'CI_ACTION_CREATE') | t"
        [cancelLabel]="'CI_ACTION_CANCEL' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (submit)="save()"
        (cancel)="closeForm()"
      >
        <form [formGroup]="form" novalidate>
          <cmp-form-section
            icon="users-bold"
            [title]="'CI_BATCHES_SECTION' | t"
            [subtitle]="'CI_BATCHES_SECTION_SUB' | t"
          >
            <div class="grid">
              <cmp-select-field
                formControlName="programPublicId"
                controlId="batch-program"
                leadingIcon="graduation-cap-bold"
                [label]="'CI_BATCHES_FORM_PROGRAMME' | t"
                [options]="programOptions()"
                [placeholder]="'CI_BATCHES_FORM_PROGRAMME_PLACEHOLDER' | t"
                [note]="editingBatch() ? ('CI_BATCHES_FORM_PROGRAMME_LOCKED' | t) : ''"
                [error]="errorFor('programPublicId')"
                required
              />

              <cmp-text-field
                formControlName="name"
                controlId="batch-name"
                [label]="'CI_BATCHES_FORM_NAME' | t"
                [placeholder]="'CI_BATCHES_FORM_NAME_PLACEHOLDER' | t"
                [error]="errorFor('name')"
                [maxLength]="120"
                required
              />

              <cmp-text-field
                formControlName="code"
                controlId="batch-code"
                autocomplete="off"
                leadingIcon="hash"
                [label]="'CI_BATCHES_FORM_CODE' | t"
                [placeholder]="'CI_BATCHES_FORM_CODE_PLACEHOLDER' | t"
                [note]="'CI_BATCHES_FORM_CODE_NOTE' | t"
                [error]="errorFor('code')"
                [maxLength]="30"
                required
              >
                <cmp-button
                  field-action
                  variant="secondary"
                  size="sm"
                  [busy]="suggesting()"
                  [disabled]="!form.get('programPublicId')?.value"
                  (click)="suggestCode()"
                >
                  <cmp-icon name="sparkle" [size]="14" />
                  {{ 'CI_CODE_GENERATE' | t }}
                </cmp-button>
              </cmp-text-field>

              <cmp-text-field
                formControlName="intakeCapacity"
                controlId="batch-capacity"
                type="number"
                [label]="'CI_BATCHES_FORM_CAPACITY' | t"
                [note]="'CI_BATCHES_FORM_CAPACITY_NOTE' | t"
                [error]="errorFor('intakeCapacity')"
                required
              />

              <cmp-text-field
                formControlName="expectedGraduationYear"
                controlId="batch-graduation"
                type="number"
                [label]="'CI_BATCHES_FORM_GRADUATION' | t"
                [note]="'CI_BATCHES_FORM_GRADUATION_NOTE' | t"
                [error]="errorFor('expectedGraduationYear')"
              />
            </div>
          </cmp-form-section>
        </form>
      </cmp-form-dialog>
    }

    @if (completing(); as batch) {
      <cmp-modal
        hideHeader
        centred
        [title]="'CI_BATCHES_COMPLETE' | t"
        [closeLabel]="'CI_ACTION_CANCEL' | t"
        (dismiss)="completing.set(null)"
      >
        <cmp-confirm-dialog
          tone="warning"
          [message]="'CI_BATCHES_COMPLETE_CONFIRM' | t"
          [detail]="batch.name"
          [confirmLabel]="'CI_BATCHES_COMPLETE' | t"
          [cancelLabel]="'CI_ACTION_CANCEL' | t"
          [busy]="saving()"
          (confirm)="complete(batch)"
          (cancel)="completing.set(null)"
        />
      </cmp-modal>
    }
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); flex: 1; min-height: 0; }
    .toolbar {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4);
      border-bottom: 1px solid var(--cmp-border-subtle);
      flex-wrap: wrap;
    }
    .showing { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .tools { margin-left: auto; min-width: 220px; }
    .lines { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .line1 { font: var(--cmp-body-strong); }
    .line2 { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--cmp-s4);
    }
  `],
})
export class BatchesPage implements OnInit {

  private readonly batches = inject(BatchService);
  private readonly programService = inject(ProgramService);
  private readonly builder = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  readonly state = signal<AsyncState<Batch[]>>({ status: 'idle' });
  readonly programs = signal<Program[]>([]);
  readonly programFilter = signal('');

  readonly editing = signal(false);
  readonly editingBatch = signal<Batch | null>(null);
  readonly saving = signal(false);
  readonly suggesting = signal(false);
  readonly completing = signal<Batch | null>(null);

  private serverErrors: Record<string, string> = {};

  readonly form: FormGroup = this.builder.group({
    programPublicId: ['', [Validators.required]],
    name: ['', [Validators.required, Validators.maxLength(120)]],
    code: ['', [Validators.required, Validators.maxLength(30)]],
    intakeCapacity: [60, [Validators.required, Validators.min(1)]],
    expectedGraduationYear: [null as number | null],
  });

  readonly columns: TableColumn<Batch>[] = [
    { header: 'CI_BATCHES_COL_NAME', key: 'name', width: 'minmax(180px, 1.4fr)' },
    { header: 'CI_BATCHES_COL_PROGRAMME', key: 'programme', width: 'minmax(180px, 1.4fr)' },
    { header: 'CI_BATCHES_COL_PLACES', key: 'places', width: '150px' },
    { header: 'CI_BATCHES_COL_GRADUATES', key: 'graduates', width: '120px', numeric: true },
    { header: 'CI_BATCHES_COL_STATUS', key: 'status', width: '130px' },
    { header: 'CI_BATCHES_COL_ACTIONS', key: 'actions', width: '72px' },
  ];

  ngOnInit(): void {
    /* Arriving from an offer that had no seat to give: the programme is
       named in the query, and the form opens on it. */
    const programme = this.route.snapshot.queryParamMap.get('program');
    if (programme !== null && programme !== '') {
      this.programFilter.set(programme);
    }

    this.loadPrograms();
    this.load();

    if (this.route.snapshot.queryParamMap.get('new') !== null) {
      this.openCreate();
    }
  }

  // ---- Reading ------------------------------------------------------------

  load(): void {
    this.state.set(loading());
    this.batches.findAll(this.programFilter() || undefined).subscribe({
      next: (batches) => this.state.set(loaded(batches)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  private loadPrograms(): void {
    this.programService.search({ status: 'ACTIVE', size: 200 }).subscribe({
      next: (page) => this.programs.set(page.content),
      error: () => this.programs.set([]),
    });
  }

  programOptions(): SelectOption[] {
    return this.programs().map((program) => ({
      value: program.publicId,
      label: program.name,
    }));
  }

  onProgramFilter(value: string): void {
    this.programFilter.set(value ?? '');
    this.load();
  }

  showingLabel(): string {
    const current = this.state();
    const shown = current.status === 'loaded' ? current.value.length : 0;
    return `${this.translations.translate('CI_BATCHES_SHOWING')} ${shown}`;
  }

  placesLeftLabel(batch: Batch): string {
    return `${batch.placesLeft} ${this.translations.translate('CI_BATCHES_PLACES_LEFT')}`;
  }

  // ---- Writing ------------------------------------------------------------

  openCreate(): void {
    this.editingBatch.set(null);
    this.serverErrors = {};
    this.form.reset({
      programPublicId: this.programFilter() || '',
      name: '',
      code: '',
      intakeCapacity: 60,
      expectedGraduationYear: null,
    });
    this.form.get('programPublicId')?.enable();
    this.editing.set(true);
  }

  openEdit(batch: Batch): void {
    this.editingBatch.set(batch);
    this.serverErrors = {};
    this.form.reset({
      programPublicId: batch.programPublicId ?? '',
      name: batch.name,
      code: batch.code,
      intakeCapacity: batch.intakeCapacity,
      expectedGraduationYear: batch.expectedGraduationYear,
    });
    /* A batch cannot move to another programme: that would move every student
       in it, which is a transfer and not an edit. */
    this.form.get('programPublicId')?.disable();
    this.editing.set(true);
  }

  closeForm(): void {
    this.editing.set(false);
    this.editingBatch.set(null);
  }

  suggestCode(): void {
    const programPublicId = this.form.get('programPublicId')?.value;
    if (!programPublicId) {
      return;
    }

    this.suggesting.set(true);
    this.batches.suggestCode(programPublicId).subscribe({
      next: (suggestion) => {
        this.suggesting.set(false);
        this.form.patchValue({ code: suggestion.code });
        this.form.get('code')?.markAsDirty();
      },
      error: (error: Error) => {
        this.suggesting.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  save(): void {
    if (this.form.invalid) {
      return;
    }

    const value = this.form.getRawValue();
    const request: BatchRequest = {
      programPublicId: value.programPublicId,
      code: (value.code ?? '').trim(),
      name: (value.name ?? '').trim(),
      intakeCapacity: Number(value.intakeCapacity),
      expectedGraduationYear: value.expectedGraduationYear === null
        || value.expectedGraduationYear === ''
        ? null : Number(value.expectedGraduationYear),
    };

    const existing = this.editingBatch();
    this.saving.set(true);
    this.serverErrors = {};

    const call = existing
      ? this.batches.update(existing.publicId, request)
      : this.batches.create(request);

    call.subscribe({
      next: (batch) => {
        this.saving.set(false);
        this.closeForm();
        this.toasts.success(`${batch.name} ${this.translations.translate(
          existing ? 'CI_BATCHES_SAVED' : 'CI_BATCHES_CREATED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        if (error instanceof ApiRequestError && error.hasFieldErrors) {
          this.serverErrors = { ...error.fields };
        }
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  complete(batch: Batch): void {
    this.saving.set(true);
    this.batches.complete(batch.publicId).subscribe({
      next: () => {
        this.saving.set(false);
        this.completing.set(null);
        this.toasts.success(`${batch.name} ${this.translations.translate('CI_BATCHES_COMPLETED')}`);
        this.load();
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  // ---- The row menu -------------------------------------------------------

  rowMenuItems(batch: Batch): RowMenuItem[] {
    const items: RowMenuItem[] = [
      { key: 'edit', label: this.translations.translate('CI_ACTION_EDIT'), icon: 'pencil-bold' },
    ];
    if (batch.status === 'ACTIVE') {
      items.push({
        key: 'complete',
        label: this.translations.translate('CI_BATCHES_COMPLETE'),
        icon: 'check-circle-bold',
      });
    }
    return items;
  }

  onRowAction(action: string, batch: Batch): void {
    if (action === 'edit') {
      this.openEdit(batch);
    }
    if (action === 'complete') {
      this.completing.set(batch);
    }
  }

  // ---- Words --------------------------------------------------------------

  errorFor(name: string): string {
    if (this.serverErrors[name]) {
      return this.serverErrors[name];
    }

    const control = this.form.get(name);
    if (control === null || control.valid || !(control.touched || control.dirty)) {
      return '';
    }
    if (control.hasError('required')) {
      return this.translations.translate('CI_FORM_REQUIRED');
    }
    if (control.hasError('maxlength')) {
      return this.translations.translate('CI_FORM_TOO_LONG');
    }
    return this.translations.translate('CI_FORM_INVALID');
  }

  statusKeyFor(status: string): string {
    return `CI_BATCH_STATUS_${status}`;
  }

  toneFor(status: string): ChipTone {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'COMPLETED': return 'info';
      default: return 'neutral';
    }
  }
}
