import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { AddressRequest, PersonAddress } from '../../core/models/campus.models';
import { FormSectionComponent } from '../../ui/form-section.component';
import { TextFieldComponent } from '../../ui/text-field.component';

/** One block of the form: the fields an address is typed into. */
interface AddressBlock {
  addressLine1: string;
  addressLine2: string;
  landmark: string;
  city: string;
  district: string;
  state: string;
  postcode: string;
  country: string;
}

/**
 * Where somebody lives: where they are now, and where they are from.
 *
 * <p>Two blocks rather than a list of rows, because those are the two an
 * institution actually holds, and "same as current" is the answer most of the
 * time. A repeatable list would make the common case the slow one.
 *
 * <p>Nothing here touches coordinates. They come from a geocoder, the server
 * carries them across an edit that did not move the address, and a form with
 * no field for them must not be the thing that wipes them.
 */
@Component({
  selector: 'cmp-student-address-form',
  standalone: true,
  imports: [FormSectionComponent, ReactiveFormsModule, TextFieldComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <form [formGroup]="form" novalidate class="blocks">
      <cmp-form-section
        icon="buildings-bold"
        [title]="'CI_ADDRESS_CURRENT_TITLE' | t"
        [subtitle]="'CI_ADDRESS_CURRENT_SUB' | t"
      >
        <div formGroupName="current" class="grid">
          <cmp-text-field
            formControlName="addressLine1"
            class="line1" controlId="student-current-line1"
            leadingIcon="home"
            dense
            [label]="'CI_ADDRESS_LINE1' | t"
            [maxLength]="200"
          />
          <cmp-text-field
            formControlName="addressLine2"
            class="line2" controlId="student-current-line2"
            leadingIcon="text-align-left"
            dense
            [label]="'CI_ADDRESS_LINE2' | t"
            [maxLength]="200"
          />
          <cmp-text-field
            formControlName="landmark"
            class="landmark" controlId="student-current-landmark"
            leadingIcon="megaphone-bold"
            dense
            [label]="'CI_ADDRESS_LANDMARK' | t"
            [maxLength]="120"
          />
          <cmp-text-field
            formControlName="city"
            class="city" controlId="student-current-city"
            leadingIcon="buildings-bold"
            dense
            [label]="'CI_ADDRESS_CITY' | t"
            [maxLength]="100"
          />
          <cmp-text-field
            formControlName="district"
            class="district" controlId="student-current-district"
            leadingIcon="tree-structure-bold"
            dense
            [label]="'CI_ADDRESS_DISTRICT' | t"
            [maxLength]="100"
          />
          <cmp-text-field
            formControlName="state"
            class="state" controlId="student-current-state"
            leadingIcon="dashboard"
            dense
            [label]="'CI_ADDRESS_STATE' | t"
            [maxLength]="100"
          />
          <cmp-text-field
            formControlName="postcode"
            class="postcode" controlId="student-current-postcode"
            leadingIcon="hash"
            dense
            [label]="'CI_ADDRESS_POSTCODE' | t"
            [maxLength]="12"
          />
          <cmp-text-field
            formControlName="country"
            class="country" controlId="student-current-country"
            leadingIcon="shield"
            dense
            [label]="'CI_ADDRESS_COUNTRY' | t"
            [maxLength]="100"
          />
        </div>
      </cmp-form-section>

      <!-- Opened only when there is one on file. Most students give one
           address, and a dialog that opens twice as tall as it needs to be
           makes them scroll past eight empty boxes to reach Save. -->
      <cmp-form-section
        icon="buildings-bold"
        tone="neutral"
        [title]="'CI_ADDRESS_PERMANENT_TITLE' | t"
        [subtitle]="'CI_ADDRESS_PERMANENT_SUB' | t"
        [expanded]="hasPermanent"
      >
        <label class="same">
          <input type="checkbox" formControlName="sameAsCurrent" />
          <span>{{ 'CI_ADDRESS_SAME_AS_CURRENT' | t }}</span>
        </label>

        @if (!form.get('sameAsCurrent')?.value) {
          <div formGroupName="permanent" class="grid">
            <cmp-text-field
              formControlName="addressLine1"
              class="line1" controlId="student-permanent-line1"
            leadingIcon="home"
            dense
              [label]="'CI_ADDRESS_LINE1' | t"
              [maxLength]="200"
            />
            <cmp-text-field
              formControlName="addressLine2"
              class="line2" controlId="student-permanent-line2"
            leadingIcon="text-align-left"
            dense
              [label]="'CI_ADDRESS_LINE2' | t"
              [maxLength]="200"
            />
            <cmp-text-field
              formControlName="landmark"
              class="landmark" controlId="student-permanent-landmark"
            leadingIcon="megaphone-bold"
            dense
              [label]="'CI_ADDRESS_LANDMARK' | t"
              [maxLength]="120"
            />
            <cmp-text-field
              formControlName="city"
              class="city" controlId="student-permanent-city"
            leadingIcon="buildings-bold"
            dense
              [label]="'CI_ADDRESS_CITY' | t"
              [maxLength]="100"
            />
            <cmp-text-field
              formControlName="district"
              class="district" controlId="student-permanent-district"
            leadingIcon="tree-structure-bold"
            dense
              [label]="'CI_ADDRESS_DISTRICT' | t"
              [maxLength]="100"
            />
            <cmp-text-field
              formControlName="state"
              class="state" controlId="student-permanent-state"
            leadingIcon="dashboard"
            dense
              [label]="'CI_ADDRESS_STATE' | t"
              [maxLength]="100"
            />
            <cmp-text-field
              formControlName="postcode"
              class="postcode" controlId="student-permanent-postcode"
            leadingIcon="hash"
            dense
              [label]="'CI_ADDRESS_POSTCODE' | t"
              [maxLength]="12"
            />
            <cmp-text-field
              formControlName="country"
              class="country" controlId="student-permanent-country"
            leadingIcon="shield"
            dense
              [label]="'CI_ADDRESS_COUNTRY' | t"
              [maxLength]="100"
            />
          </div>
        }
      </cmp-form-section>
    </form>
  `,
  styles: [`
    :host { display: block; }
    /* The two blocks are one form, and a gap between them is what says so. */
    .blocks { display: flex; flex-direction: column; gap: var(--cmp-s4); }

    /* Twelve columns, with each field given the width its content needs: a
       street line is long and a postcode is short, and an even split makes
       both wrong. Spans rather than auto-fit, because auto-fit decides by
       how much room there is and reflows the whole block when the dialog
       changes size. */
    .grid {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      column-gap: var(--cmp-s4);
      row-gap: var(--cmp-s3);
    }
    .line1, .line2 { grid-column: span 6; }
    .landmark, .city, .district, .state { grid-column: span 4; }
    .postcode { grid-column: span 3; }
    .country { grid-column: span 5; }

    @media (max-width: 720px) {
      .grid > * { grid-column: 1 / -1; }
    }

    .same {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin-bottom: var(--cmp-s3);
      font: var(--cmp-small); color: var(--cmp-text);
    }
  `],
})
export class StudentAddressFormComponent implements OnInit {

  /** What is on file, which the form starts from. */
  @Input() addresses: PersonAddress[] = [];

  /** Emitted whenever the form becomes valid or invalid. */
  readonly validityChange = output<boolean>();

  /** Whether one is already on file, which decides if the block opens. */
  hasPermanent = false;

  private readonly builder = inject(FormBuilder);
  private readonly translations = inject(TranslationService);

  readonly form: FormGroup = this.builder.group({
    current: this.blockGroup(),
    permanent: this.blockGroup(),
    sameAsCurrent: [false],
  });

  ngOnInit(): void {
    const current = this.addresses.find((address) => address.addressType === 'CURRENT');
    const permanent = this.addresses.find((address) => address.addressType === 'PERMANENT');

    if (current) {
      this.form.get('current')?.patchValue(this.valuesOf(current));
    }
    if (permanent) {
      this.form.get('permanent')?.patchValue(this.valuesOf(permanent));
      this.hasPermanent = true;
    }

    this.validityChange.emit(true);
  }

  private blockGroup(): FormGroup {
    return this.builder.group({
      addressLine1: ['', [Validators.maxLength(200)]],
      addressLine2: ['', [Validators.maxLength(200)]],
      landmark: ['', [Validators.maxLength(120)]],
      city: ['', [Validators.maxLength(100)]],
      district: ['', [Validators.maxLength(100)]],
      state: ['', [Validators.maxLength(100)]],
      postcode: ['', [Validators.maxLength(12)]],
      country: ['India', [Validators.maxLength(100)]],
    });
  }

  private valuesOf(address: PersonAddress): AddressBlock {
    return {
      addressLine1: address.addressLine1 ?? '',
      addressLine2: address.addressLine2 ?? '',
      landmark: address.landmark ?? '',
      city: address.city ?? '',
      district: address.district ?? '',
      state: address.state ?? '',
      postcode: address.postcode ?? '',
      country: address.country ?? 'India',
    };
  }

  /**
   * What the API is sent.
   *
   * <p>A block with no street and no city is nobody's address, so it is left
   * out rather than saved empty; the first one that survives is the primary,
   * because a screen with room for one address has to know which.
   */
  toRequests(): AddressRequest[] {
    const value = this.form.getRawValue();
    const requests: AddressRequest[] = [];

    const current = this.requestFrom(value.current, 'CURRENT');
    if (current) {
      requests.push(current);
    }

    const permanentSource = value.sameAsCurrent ? value.current : value.permanent;
    const permanent = this.requestFrom(permanentSource, 'PERMANENT');
    if (permanent) {
      requests.push(permanent);
    }

    if (requests.length > 0) {
      requests[0].primaryAddress = true;
    }
    return requests;
  }

  private requestFrom(block: AddressBlock,
                      type: 'CURRENT' | 'PERMANENT'): AddressRequest | null {
    const line1 = (block.addressLine1 ?? '').trim();
    const city = (block.city ?? '').trim();
    const state = (block.state ?? '').trim();

    if (line1 === '' || city === '' || state === '') {
      return null;
    }

    return {
      addressType: type,
      addressLine1: line1,
      addressLine2: this.textOrNull(block.addressLine2),
      landmark: this.textOrNull(block.landmark),
      city,
      district: this.textOrNull(block.district),
      state,
      postcode: this.textOrNull(block.postcode),
      country: this.textOrNull(block.country) ?? 'India',
    };
  }

  private textOrNull(value: string | null | undefined): string | null {
    const text = (value ?? '').trim();
    return text === '' ? null : text;
  }

  /** What to say when the form holds nothing worth saving. */
  emptyMessage(): string {
    return this.translations.translate('CI_ADDRESS_NEEDS_LINE');
  }
}
