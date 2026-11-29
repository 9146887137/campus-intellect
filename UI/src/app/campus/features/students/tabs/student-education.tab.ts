import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import {
  AbstractControl, FormArray, FormBuilder, FormGroup, ReactiveFormsModule, ValidationErrors,
  Validators,
} from '@angular/forms';
import { AsyncState, failed, loaded, loading } from '../../../core/api/async-state';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslationService } from '../../../core/i18n/translation.service';
import { StudentEducation, StudentEducationRequest } from '../../../core/models/campus.models';
import { ButtonComponent } from '../../../ui/button.component';
import { IconComponent } from '../../../ui/icon.component';
import { SelectFieldComponent, SelectOption } from '../../../ui/select-field.component';
import { StatePanelComponent } from '../../../ui/state-panel.component';
import { StatusChipComponent, ChipTone } from '../../../ui/status-chip.component';
import { TextFieldComponent } from '../../../ui/text-field.component';
import { ToastService } from '../../../ui/toast.service';
import { StudentService } from '../student.service';

/**
 * What this student studied before they came here.
 *
 * <p>The tenth and twelfth an admission office checks eligibility against,
 * the diploma a lateral entry brings, the degree behind a postgraduate. It
 * belongs on the record rather than on the admission form, because it is
 * checked, corrected and verified for years after somebody is admitted.
 *
 * <p>Read as a list and edited as one: the rows are sent whole, which is the
 * only way to say a qualification is gone. Whether the institution has seen
 * the mark sheet is shown as plainly as the marks themselves - an unverified
 * claim and a verified one are different things.
 */
/**
 * A mark cannot be more than the mark it is out of.
 *
 * <p>On the row rather than on the field, because neither number is wrong on
 * its own - it is the pair that cannot be true.
 */
function marksWithinTotal(group: AbstractControl): ValidationErrors | null {
  const obtained = group.get('marksObtained')?.value;
  const total = group.get('marksTotal')?.value;

  if (obtained === null || obtained === '' || total === null || total === '') {
    return null;
  }
  return Number(obtained) > Number(total) ? { marksAboveTotal: true } : null;
}

@Component({
  selector: 'cmp-student-education-tab',
  standalone: true,
  imports: [
    ButtonComponent, IconComponent, ReactiveFormsModule, SelectFieldComponent,
    StatePanelComponent, StatusChipComponent, TextFieldComponent, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state().status) {
      @case ('loaded') {
        <div class="board">
          <header class="head">
            <div>
              <h3>{{ 'CI_STUDENT_TAB_EDUCATION' | t }}</h3>
              <p>{{ 'CI_STUDENT_EDUCATION_NOTE' | t }}</p>
            </div>

            @if (!editing()) {
              <cmp-button variant="secondary" size="sm" (click)="startEditing()">
                <cmp-icon name="pencil-bold" [size]="14" />
                {{ (rows().length === 0 ? 'CI_ACTION_ADD' : 'CI_ACTION_EDIT') | t }}
              </cmp-button>
            } @else {
              <div class="actions">
                <cmp-button variant="ghost" size="sm" (click)="cancelEditing()">
                  {{ 'CI_ACTION_CANCEL' | t }}
                </cmp-button>
                <cmp-button variant="primary" size="sm" [busy]="saving()" (click)="save()">
                  {{ 'CI_ACTION_SAVE' | t }}
                </cmp-button>
              </div>
            }
          </header>

          @if (!editing()) {
            @if (rows().length === 0) {
              <p class="empty">
                <cmp-icon name="inbox-empty" [size]="18" />
                {{ 'CI_STUDENT_EDUCATION_EMPTY' | t }}
              </p>
            } @else {
              <ul class="qualifications">
                @for (row of rows(); track row.educationLevel + row.passingYear) {
                  <li>
                    <div class="what">
                      <strong>{{ ('CI_EDUCATION_LEVEL_' + row.educationLevel) | t }}</strong>
                      <span class="where">{{ row.institutionName }}</span>
                      <span class="board">{{ row.boardOrUniversity }}{{ row.stream ? ' · ' + row.stream : '' }}</span>
                    </div>
                    <span class="year">{{ row.passingYear }}</span>
                    <span class="result">{{ resultOf(row) }}</span>
                    <cmp-status-chip
                      [label]="('CI_VERIFICATION_' + row.verificationStatus) | t"
                      [tone]="verificationTone(row.verificationStatus)"
                    />
                  </li>
                }
              </ul>
            }
          } @else {
            <form [formGroup]="form" novalidate>
              <div formArrayName="rows" class="editor">
                @for (group of rowControls().controls; track index; let index = $index) {
                  <div class="row" [formGroupName]="index">
                    <div class="row-head">
                      <span>{{ 'CI_EDUCATION_ROW_TITLE' | t }} {{ index + 1 }}</span>
                      <cmp-button
                        variant="ghost"
                        size="sm"
                        iconOnly
                        [ariaLabel]="'CI_EDUCATION_REMOVE' | t"
                        (click)="removeRow(index)"
                      >
                        <cmp-icon name="trash-bold" [size]="16" />
                      </cmp-button>
                    </div>

                    <cmp-select-field
                      class="level"
                      leadingIcon="graduation-cap-bold"
                      dense
                      formControlName="educationLevel"
                      [controlId]="'education-level-' + index"
                      [label]="'CI_EDUCATION_FORM_LEVEL' | t"
                      [options]="levelOptions()"
                      required
                    />
                    <cmp-text-field
                      formControlName="institutionName"
                      class="institution" [controlId]="'education-institution-' + index"
                      [error]="errorFor(index, 'institutionName')"
                      leadingIcon="buildings-bold"
                      dense
                      [label]="'CI_EDUCATION_FORM_INSTITUTION' | t"
                      [maxLength]="200"
                      required
                    />
                    <cmp-text-field
                      formControlName="boardOrUniversity"
                      class="board-field" [controlId]="'education-board-' + index"
                      [error]="errorFor(index, 'boardOrUniversity')"
                      leadingIcon="certificate-bold"
                      dense
                      [label]="'CI_EDUCATION_FORM_BOARD' | t"
                      [maxLength]="200"
                      required
                    />
                    <cmp-text-field
                      formControlName="stream"
                      class="stream" [controlId]="'education-stream-' + index"
                      leadingIcon="notebook-bold"
                      dense
                      [label]="'CI_EDUCATION_FORM_STREAM' | t"
                      [maxLength]="100"
                    />
                    <cmp-text-field
                      formControlName="passingYear"
                      class="year-field" [controlId]="'education-year-' + index"
                      [error]="errorFor(index, 'passingYear')"
                      leadingIcon="calendar-blank-bold"
                      dense
                      type="number"
                      [label]="'CI_EDUCATION_FORM_YEAR' | t"
                      required
                    />
                    <cmp-text-field
                      formControlName="marksObtained"
                      class="marks" [controlId]="'education-marks-' + index"
                      [error]="errorFor(index, 'marksObtained')"
                      leadingIcon="exam-bold"
                      dense
                      type="number"
                      [label]="'CI_EDUCATION_FORM_MARKS' | t"
                    />
                    <cmp-text-field
                      formControlName="marksTotal"
                      class="total" [controlId]="'education-total-' + index"
                      [error]="errorFor(index, 'marksTotal')"
                      leadingIcon="exam-bold"
                      dense
                      type="number"
                      [label]="'CI_EDUCATION_FORM_TOTAL' | t"
                    />
                    <cmp-text-field
                      formControlName="cgpa"
                      class="cgpa" [controlId]="'education-cgpa-' + index"
                      [min]="0"
                      [max]="10"
                      [error]="errorFor(index, 'cgpa')"
                      leadingIcon="chart-bar-bold"
                      dense
                      type="number"
                      [label]="'CI_EDUCATION_FORM_CGPA' | t"
                      [note]="'CI_EDUCATION_FORM_CGPA_NOTE' | t"
                    />
                  </div>
                }
              </div>

              <cmp-button variant="secondary" size="sm" (click)="addRow()">
                <cmp-icon name="plus" [size]="14" />
                {{ 'CI_EDUCATION_ADD_ROW' | t }}
              </cmp-button>
            </form>
          }
        </div>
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
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }
    .board { display: flex; flex-direction: column; gap: var(--cmp-s4); }
    .head { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--cmp-s4); }
    h3 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .head p { margin: 2px 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .actions { display: flex; gap: var(--cmp-s2); }

    .qualifications { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .qualifications li {
      display: grid;
      grid-template-columns: minmax(0, 1fr) 90px 120px auto;
      align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    @media (max-width: 760px) {
      .qualifications li { grid-template-columns: 1fr; }
    }
    .what { display: flex; flex-direction: column; min-width: 0; line-height: 1.3; }
    .what strong { font: var(--cmp-body-strong); color: var(--cmp-text); }
    .where { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .board { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .year, .result { font: var(--cmp-small); color: var(--cmp-text); font-variant-numeric: tabular-nums; }

    .editor { display: flex; flex-direction: column; gap: var(--cmp-s4); margin-bottom: var(--cmp-s4); }

    /* Twelve columns with a span each, so the eight fields fall into two
       tidy lines whatever the panel's width. Auto-fit put as many 150px
       columns on one line as would fit, which ran the last field off the
       right edge of the page. */
    .row {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      column-gap: var(--cmp-s4);
      row-gap: var(--cmp-s3);
      /* Top, not bottom: a select has no counter under it, and aligning on
         the bottom edge pushed its label out of line with the rest. */
      align-items: start;
      padding: var(--cmp-s4);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .row-head {
      grid-column: 1 / -1;
      display: flex; align-items: center; justify-content: space-between;
      gap: var(--cmp-s3);
      margin-bottom: calc(var(--cmp-s1) * -1);
    }
    .row-head span {
      font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-muted); text-transform: uppercase; letter-spacing: 0.04em;
    }

    .level { grid-column: span 3; }
    .institution { grid-column: span 5; }
    .board-field { grid-column: span 4; }
    .stream { grid-column: span 4; }
    .year-field, .marks, .total { grid-column: span 2; }
    .cgpa { grid-column: span 2; }

    @media (max-width: 1080px) {
      .level, .institution, .board-field, .stream { grid-column: span 6; }
      .year-field, .marks, .total, .cgpa { grid-column: span 3; }
    }
    @media (max-width: 680px) {
      .row > *:not(.row-head) { grid-column: 1 / -1; }
    }
    .empty {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted);
    }
  `],
})
export class StudentEducationTab implements OnInit {

  /** The student whose education this is. */
  @Input({ required: true }) studentPublicId!: string;

  private readonly students = inject(StudentService);
  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);
  private readonly toasts = inject(ToastService);

  readonly state = signal<AsyncState<StudentEducation[]>>({ status: 'idle' });
  readonly editing = signal(false);
  readonly saving = signal(false);

  readonly form: FormGroup = this.builder.group({
    rows: this.builder.array([]),
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.students.education(this.studentPublicId).subscribe({
      next: (rows) => this.state.set(loaded(rows)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  rows(): StudentEducation[] {
    const current = this.state();
    return current.status === 'loaded' ? current.value : [];
  }

  failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  rowControls(): FormArray {
    return this.form.get('rows') as FormArray;
  }

  // ---- Editing ------------------------------------------------------------

  startEditing(): void {
    const array = this.rowControls();
    array.clear();

    for (const row of this.rows()) {
      array.push(this.groupFor(row));
    }
    if (array.length === 0) {
      array.push(this.groupFor(null));
    }
    this.editing.set(true);
  }

  cancelEditing(): void {
    this.editing.set(false);
  }

  addRow(): void {
    this.rowControls().push(this.groupFor(null));
  }

  removeRow(index: number): void {
    this.rowControls().removeAt(index);
  }

  /**
   * One row of the editor.
   *
   * <p>The same limits the column itself has. A grade point of 79 - somebody
   * typing their percentage into the wrong box - used to reach the database
   * and come back as a server error; it is caught here, where the field that
   * is wrong can say so.
   */
  private groupFor(row: StudentEducation | null): FormGroup {
    return this.builder.group({
      educationLevel: [row?.educationLevel ?? 'TWELFTH', [Validators.required]],
      institutionName: [row?.institutionName ?? '', [Validators.required, Validators.maxLength(200)]],
      boardOrUniversity: [row?.boardOrUniversity ?? '', [Validators.required, Validators.maxLength(200)]],
      stream: [row?.stream ?? '', [Validators.maxLength(100)]],
      passingYear: [row?.passingYear ?? new Date().getFullYear(),
        [Validators.required, Validators.min(1950), Validators.max(2200)]],
      marksObtained: [row?.marksObtained ?? null, [Validators.min(0)]],
      marksTotal: [row?.marksTotal ?? null, [Validators.min(0)]],
      cgpa: [row?.cgpa ?? null, [Validators.min(0), Validators.max(10)]],
    }, { validators: [marksWithinTotal] });
  }

  /**
   * What to say under one field of one row, or nothing while it is untouched.
   *
   * <p>Nothing is said about a field nobody has typed in: a form that opens
   * covered in red has told the reader off for not having started.
   */
  errorFor(index: number, name: string): string {
    const group = this.rowControls().at(index);
    const control = group.get(name);
    if (control === null || !(control.touched || control.dirty)) {
      return '';
    }

    if (control.hasError('required')) {
      return this.translations.translate('CI_FORM_REQUIRED');
    }
    if (control.hasError('maxlength')) {
      return this.translations.translate('CI_FORM_TOO_LONG');
    }
    if (control.hasError('min') || control.hasError('max')) {
      return this.translations.translate(name === 'cgpa'
        ? 'CI_EDUCATION_CGPA_RANGE' : 'CI_FORM_OUT_OF_RANGE');
    }
    if (name === 'marksObtained' && group.hasError('marksAboveTotal')) {
      return this.translations.translate('CI_EDUCATION_MARKS_ABOVE_TOTAL');
    }
    return '';
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const requests: StudentEducationRequest[] = this.rowControls().controls.map((group) => {
      const value = group.getRawValue();
      return {
        educationLevel: value.educationLevel,
        institutionName: (value.institutionName ?? '').trim(),
        boardOrUniversity: (value.boardOrUniversity ?? '').trim(),
        stream: this.textOrNull(value.stream),
        passingYear: Number(value.passingYear),
        marksObtained: this.numberOrNull(value.marksObtained),
        marksTotal: this.numberOrNull(value.marksTotal),
        cgpa: this.numberOrNull(value.cgpa),
      };
    });

    this.saving.set(true);
    this.students.replaceEducation(this.studentPublicId, requests).subscribe({
      next: (rows) => {
        this.saving.set(false);
        this.editing.set(false);
        this.state.set(loaded(rows));
        this.toasts.success(this.translations.translate('CI_STUDENT_EDUCATION_SAVED'));
      },
      error: (error: Error) => {
        this.saving.set(false);
        this.toasts.failure(error.message || this.translations.translate('CI_STATE_FAILED'));
      },
    });
  }

  private textOrNull(value: unknown): string | null {
    const text = typeof value === 'string' ? value.trim() : '';
    return text === '' ? null : text;
  }

  private numberOrNull(value: unknown): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
  }

  // ---- Words --------------------------------------------------------------

  levelOptions(): SelectOption[] {
    return ['TENTH', 'TWELFTH', 'DIPLOMA', 'GRADUATION', 'POST_GRADUATION', 'OTHER']
      .map((level) => ({
        value: level,
        label: this.translations.translate(`CI_EDUCATION_LEVEL_${level}`),
      }));
  }

  /** The marks as a reader wants them: a percentage, or the grade point. */
  resultOf(row: StudentEducation): string {
    if (row.percentage !== null) {
      return `${row.percentage}%`;
    }
    if (row.cgpa !== null) {
      return `${row.cgpa} ${this.translations.translate('CI_EDUCATION_CGPA_SHORT')}`;
    }
    return '—';
  }

  verificationTone(status: string): ChipTone {
    switch (status) {
      case 'VERIFIED': return 'success';
      case 'REJECTED': return 'danger';
      case 'NOT_REQUIRED': return 'neutral';
      default: return 'warning';
    }
  }
}
