import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { ApplicationDecisionRequest } from '../../core/models/campus.models';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * The institution's answer to an application.
 *
 * <p>Who decided and when are not asked for: both come from the signed-in
 * person and the clock, which is what makes the decision attributable rather
 * than claimed.
 *
 * <p>A rejection has to say why. A selection does not - "selected" is its own
 * explanation, and a required box there would only be filled with a full stop.
 */
@Component({
  selector: 'cmp-application-decision',
  standalone: true,
  imports: [ReactiveFormsModule, SelectFieldComponent, TextFieldComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="fields">
      <p class="explain">{{ 'CI_DECISION_EXPLAIN' | t }}</p>

      <cmp-select-field
        formControlName="decision"
        controlId="decision-outcome"
        leadingIcon="check-circle-bold"
        [label]="'CI_DECISION_OUTCOME' | t"
        [options]="decisionOptions()"
        required
      />

      <div class="pair">
        <cmp-text-field
          formControlName="meritScore"
          controlId="decision-merit-score"
          type="number"
          leadingIcon="chart-bar-bold"
          dense
          [label]="'CI_DECISION_MERIT_SCORE' | t"
          [hint]="'CI_DECISION_MERIT_HINT' | t"
          [min]="0"
        />
        <cmp-text-field
          formControlName="meritRank"
          controlId="decision-merit-rank"
          type="number"
          leadingIcon="chart-line-bold"
          dense
          [label]="'CI_DECISION_MERIT_RANK' | t"
          [min]="1"
        />
      </div>

      <cmp-text-field
        formControlName="remarks"
        controlId="decision-remarks"
        [label]="'CI_DECISION_REMARKS' | t"
        [note]="'CI_DECISION_REMARKS_NOTE' | t"
        [maxLength]="500"
        [rows]="3"
        [required]="needsReason()"
        [error]="remarksError()"
      />
    </form>
  `,
  styles: [`
    :host { display: block; }
    .fields { display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .explain { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .pair { display: grid; grid-template-columns: 1fr 1fr; gap: var(--cmp-s3); }
    @media (max-width: 520px) { .pair { grid-template-columns: 1fr; } }
  `],
})
export class ApplicationDecisionComponent implements OnInit {

  /** Field errors the server sent back, by field name. */
  @Input() fieldErrors: Record<string, string> = {};

  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    decision: ['SELECTED', [Validators.required]],
    meritScore: [null as number | null, [Validators.min(0)]],
    meritRank: [null as number | null, [Validators.min(1)]],
    remarks: ['', [Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.isValid()));
    /* A rejection that says nothing is a rejection nobody can answer for
       later, so the box becomes required the moment the answer is "no". */
    this.form.get('decision')?.valueChanges.subscribe(() => {
      this.validityChange.emit(this.isValid());
    });
  }

  /** Turning somebody down has to be explained. */
  needsReason(): boolean {
    return this.form.get('decision')?.value === 'REJECTED';
  }

  isValid(): boolean {
    if (this.form.invalid) {
      return false;
    }
    return !this.needsReason() || (this.form.get('remarks')?.value ?? '').trim() !== '';
  }

  toRequest(): ApplicationDecisionRequest {
    const value = this.form.getRawValue();
    return {
      decision: value.decision,
      meritScore: this.numberOrNull(value.meritScore),
      meritRank: this.numberOrNull(value.meritRank),
      remarks: (value.remarks ?? '').trim() === '' ? null : value.remarks.trim(),
    };
  }

  markTouched(): void {
    this.form.markAllAsTouched();
  }

  decisionOptions(): SelectOption[] {
    return ['SELECTED', 'WAITLISTED', 'REJECTED'].map((decision) => ({
      value: decision,
      label: this.translations.translate(`CI_DECISION_${decision}`),
    }));
  }

  remarksError(): string {
    if (this.fieldErrors['remarks']) {
      return this.fieldErrors['remarks'];
    }
    const control = this.form.get('remarks');
    const touched = control !== null && (control.touched || control.dirty);
    if (this.needsReason() && touched && (control?.value ?? '').trim() === '') {
      return this.translations.translate('CI_DECISION_REASON_NEEDED');
    }
    return '';
  }

  private numberOrNull(value: unknown): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
