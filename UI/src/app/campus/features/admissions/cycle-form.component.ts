import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { AdmissionCycle, AdmissionCycleRequest } from '../../core/models/campus.models';
import { DateFieldComponent } from '../../ui/date-field.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/**
 * Opening an intake.
 *
 * <p>An application is filed against an intake, so this is the first thing an
 * institution does in an admissions year and nothing else on the screen works
 * until it exists.
 *
 * <p>How long an offer stands is set here rather than on each offer, so every
 * place offered under one intake expires on the same terms. A deadline that
 * varies by whoever typed it is not a deadline.
 */
@Component({
  selector: 'cmp-cycle-form',
  standalone: true,
  imports: [DateFieldComponent, ReactiveFormsModule, TextFieldComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="grid">
      <cmp-text-field
        class="span4"
        formControlName="code"
        controlId="cycle-code"
        leadingIcon="hash"
        dense
        [label]="'CI_CYCLE_CODE' | t"
        [error]="errorFor('code')"
        [maxLength]="30"
        required
      />
      <cmp-text-field
        class="span8"
        formControlName="name"
        controlId="cycle-name"
        leadingIcon="calendar-blank-bold"
        dense
        [label]="'CI_CYCLE_NAME' | t"
        [error]="errorFor('name')"
        [maxLength]="150"
        required
      />
      <cmp-date-field
        class="span6"
        formControlName="opensOn"
        controlId="cycle-opens"
        [label]="'CI_CYCLE_OPENS' | t"
        [error]="errorFor('opensOn')"
        required
      />
      <cmp-date-field
        class="span6"
        formControlName="closesOn"
        controlId="cycle-closes"
        [label]="'CI_CYCLE_CLOSES' | t"
        [error]="errorFor('closesOn')"
        required
      />
      <cmp-text-field
        class="span6"
        formControlName="applicationFee"
        controlId="cycle-fee"
        type="number"
        leadingIcon="money-bold"
        dense
        [label]="'CI_CYCLE_FEE' | t"
        [error]="errorFor('applicationFee')"
        [min]="0"
      />
      <cmp-text-field
        class="span6"
        formControlName="offerValidityDays"
        controlId="cycle-validity"
        type="number"
        leadingIcon="calendar"
        dense
        [label]="'CI_CYCLE_VALIDITY' | t"
        [hint]="'CI_CYCLE_VALIDITY_HINT' | t"
        [error]="errorFor('offerValidityDays')"
        [min]="1"
        [max]="180"
      />

      <label class="online span12">
        <input type="checkbox" formControlName="online" />
        <span>{{ 'CI_CYCLE_ONLINE' | t }}</span>
      </label>
    </form>
  `,
  styles: [`
    :host { display: block; }
    .grid {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      column-gap: var(--cmp-s4);
      row-gap: var(--cmp-s3);
      align-items: start;
    }
    .span4 { grid-column: span 4; }
    .span6 { grid-column: span 6; }
    .span8 { grid-column: span 8; }
    .span12 { grid-column: 1 / -1; }
    @media (max-width: 620px) { .grid > * { grid-column: 1 / -1; } }

    .online {
      display: flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-small); color: var(--cmp-text);
    }
  `],
})
export class CycleFormComponent implements OnInit {

  /** The intake being corrected, or null while one is being opened. */
  @Input() cycle: AdmissionCycle | null = null;

  /**
   * A code the server says is free, for a new intake.
   *
   * <p>Filled in rather than left blank, because an institution's intake
   * codes should read the same from year to year and typing one by hand is
   * how that stops being true. It stays editable: an institution with its own
   * convention types its own.
   */
  @Input() suggestedCode = '';

  @Input() fieldErrors: Record<string, string> = {};

  readonly validityChange = output<boolean>();

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    code: ['', [Validators.required, Validators.maxLength(30)]],
    name: ['', [Validators.required, Validators.maxLength(150)]],
    opensOn: ['', [Validators.required]],
    closesOn: ['', [Validators.required]],
    applicationFee: [null as number | null, [Validators.min(0)]],
    offerValidityDays: [14, [Validators.min(1), Validators.max(180)]],
    online: [false],
  });

  ngOnInit(): void {
    const cycle = this.cycle;
    if (cycle !== null) {
      this.form.patchValue({
        code: cycle.code,
        name: cycle.name,
        opensOn: cycle.opensOn ?? '',
        closesOn: cycle.closesOn ?? '',
        applicationFee: cycle.applicationFee,
        offerValidityDays: cycle.offerValidityDays ?? 14,
        online: cycle.online === true,
      });
    }

    if (cycle === null && this.suggestedCode !== '') {
      this.form.patchValue({ code: this.suggestedCode, name: this.nameFor(this.suggestedCode) });
    }

    this.validityChange.emit(this.form.valid);
    this.form.statusChanges.subscribe(() => this.validityChange.emit(this.form.valid));
  }

  /**
   * The name that goes with a suggested code.
   *
   * <p>"ADM-2026" is a code, not something to put on a notice board, so the
   * name beside it says the year in words. Typed over as soon as somebody
   * wants to call it something else.
   */
  private nameFor(code: string): string {
    const year = code.match(/\d{4}/);
    return year === null
      ? code
      : `${this.translations.translate('CI_CYCLE_NAME_PREFIX')} ${year[0]}`;
  }

  toRequest(): AdmissionCycleRequest {
    const value = this.form.getRawValue();
    return {
      code: (value.code ?? '').trim().toUpperCase(),
      name: (value.name ?? '').trim(),
      opensOn: value.opensOn,
      closesOn: value.closesOn,
      applicationFee: value.applicationFee === null || value.applicationFee === ''
        ? null
        : Number(value.applicationFee),
      offerValidityDays: value.offerValidityDays === null || value.offerValidityDays === ''
        ? null
        : Number(value.offerValidityDays),
      online: value.online === true,
    };
  }

  markTouched(): void {
    this.form.markAllAsTouched();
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
    if (control.hasError('maxlength')) {
      return this.translations.translate('CI_FORM_TOO_LONG');
    }
    return this.translations.translate('CI_FORM_OUT_OF_RANGE');
  }
}
