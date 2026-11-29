import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { AdmissionOfferRequest, Batch } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { IconComponent } from '../../ui/icon.component';
import { SelectFieldComponent, SelectOption } from '../../ui/select-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * Offering somebody a place.
 *
 * <p>The batch is the offer: a place is a seat in a named intake of a
 * programme, not an abstract yes, and the seat count is kept against the
 * batch. Which is why the batch is required and nothing here is optional
 * except the deposit.
 *
 * <p>How long the offer stands is not asked. The intake decides that, so
 * every offer made under it expires on the same terms rather than on whatever
 * the person at the desk happened to type.
 */
@Component({
  selector: 'cmp-offer-form',
  standalone: true,
  imports: [
    ButtonComponent, IconComponent, ReactiveFormsModule, SelectFieldComponent, TextFieldComponent,
    TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="fields">
      <p class="explain">{{ validityNote() }}</p>

      <cmp-select-field
        formControlName="batchPublicId"
        controlId="offer-batch"
        leadingIcon="users-bold"
        [label]="'CI_OFFER_BATCH' | t"
        [options]="batchOptions()"
        [placeholder]="'CI_OFFER_BATCH_PLACEHOLDER' | t"
        [error]="errorFor('batchPublicId')"
        required
      />

      <!-- A seat has to exist before it can be offered. Saying so and
           stopping would leave somebody in a dialog with nothing to do, so
           the way out is on the dialog. -->
      @if (batches.length === 0) {
        <p class="no-batch">
          <cmp-icon name="warning-bold" [size]="15" />
          <span>{{ 'CI_OFFER_NO_BATCH' | t }}</span>
          <cmp-button variant="secondary" size="sm" (click)="needBatch.emit()">
            {{ 'CI_OFFER_OPEN_BATCH' | t }}
          </cmp-button>
        </p>
      }

      <cmp-select-field
        formControlName="offerType"
        controlId="offer-type"
        leadingIcon="certificate-bold"
        [label]="'CI_OFFER_TYPE' | t"
        [options]="typeOptions()"
        required
      />

      <cmp-text-field
        formControlName="tokenAmount"
        controlId="offer-token"
        type="number"
        leadingIcon="money-bold"
        [label]="'CI_OFFER_TOKEN' | t"
        [hint]="'CI_OFFER_TOKEN_HINT' | t"
        [error]="errorFor('tokenAmount')"
        [min]="0"
      />
    </form>
  `,
  styles: [`
    :host { display: block; }
    .fields { display: flex; flex-direction: column; gap: var(--cmp-s3); }
    .explain { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .no-batch {
      display: flex; align-items: center; gap: var(--cmp-s2); flex-wrap: wrap;
      margin: 0; padding: var(--cmp-s3);
      border: 1px solid var(--statusWarning);
      border-radius: var(--cmp-r-md);
      background: var(--statusWarningBg);
      font: var(--cmp-small); color: var(--cmp-text);
    }
    .no-batch cmp-button { margin-left: auto; }
  `],
})
export class OfferFormComponent implements OnInit {

  /** The batches of the programme applied for. */
  @Input() batches: Batch[] = [];

  /** How many days an offer from this intake stands, where the intake says. */
  @Input() offerValidityDays: number | null = null;

  @Input() fieldErrors: Record<string, string> = {};

  readonly validityChange = output<boolean>();

  /** The programme has no batch, and the reader asked to go and open one. */
  readonly needBatch = output<void>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    batchPublicId: ['', [Validators.required]],
    offerType: ['PROVISIONAL', [Validators.required]],
    tokenAmount: [null as number | null, [Validators.min(0)]],
  });

  ngOnInit(): void {
    if (this.batches.length === 1) {
      this.form.patchValue({ batchPublicId: this.batches[0].publicId });
    }
    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.form.valid));
  }

  toRequest(): AdmissionOfferRequest {
    const value = this.form.getRawValue();
    return {
      batchPublicId: value.batchPublicId,
      offerType: value.offerType,
      tokenAmount: value.tokenAmount === null || value.tokenAmount === ''
        ? null
        : Number(value.tokenAmount),
    };
  }

  markTouched(): void {
    this.form.markAllAsTouched();
  }

  batchOptions(): SelectOption[] {
    return this.batches.map((batch) => ({
      value: batch.publicId,
      label: `${batch.name} (${batch.code})`,
    }));
  }

  typeOptions(): SelectOption[] {
    return ['PROVISIONAL', 'FIRM', 'WAITLIST'].map((type) => ({
      value: type,
      label: this.translations.translate(`CI_OFFER_TYPE_${type}`),
    }));
  }

  /** What the reader should know before they commit a seat. */
  validityNote(): string {
    if (this.offerValidityDays === null) {
      return this.translations.translate('CI_OFFER_EXPLAIN');
    }
    return `${this.translations.translate('CI_OFFER_EXPLAIN')} `
      + `${this.translations.translate('CI_OFFER_VALID_FOR')} ${this.offerValidityDays} `
      + this.translations.translate('CI_OFFER_DAYS');
  }

  errorFor(name: string): string {
    if (this.fieldErrors[name]) {
      return this.fieldErrors[name];
    }
    const control = this.form.get(name);
    if (control === null || control.valid || !(control.touched || control.dirty)) {
      return '';
    }
    if (control.hasError('required')) {
      return this.translations.translate('CI_FORM_REQUIRED');
    }
    return this.translations.translate('CI_FORM_OUT_OF_RANGE');
  }
}
