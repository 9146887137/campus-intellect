import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, output, signal } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { Staff } from '../../../core/models/campus.models';
import { ButtonComponent } from '../../../ui/button.component';
import { IconComponent } from '../../../ui/icon.component';
import { MapPreviewComponent } from '../../../ui/map-preview.component';

/**
 * Who this person is and what they have been appointed to.
 *
 * Laid out as an identity card beside the record rather than as three equal
 * columns of label-and-value: the first question a reader has is who they are
 * looking at and how to reach them, and that should not be one list among
 * several.
 *
 * The personal details come from campus-core and are shown as missing rather
 * than invented when core could not be asked.
 */
@Component({
  selector: 'cmp-staff-profile-tab',
  standalone: true,
  imports: [ButtonComponent, DatePipe, IconComponent, MapPreviewComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="layout">

      <!-- Who they are, and how to reach them. -->
      <aside class="card identity">
        <!-- The face beside the name rather than above it. Stacked and
             centred, this card stood half a head taller than the two cards
             it shares a row with, and the row had to grow to the tallest. -->
        <div class="who">
          <!-- Their photograph where campus-core has one, their initials
               where it has not: a grey silhouette says less than two
               letters. -->
          @if (member.photoUrl && !photoFailed()) {
            <img
              class="photo"
              [src]="member.photoUrl"
              [alt]="member.fullName || member.employeeCode"
              (error)="photoFailed.set(true)"
            />
          } @else {
            <span class="avatar" aria-hidden="true">{{ initials() }}</span>
          }
          <div class="names">
            <h3>{{ member.fullName || ('CI_STAFF_NO_NAME' | t) }}</h3>
            <p class="post">{{ member.designation || '—' }}</p>
            <p class="where">{{ member.departmentName || ('CI_STAFF_NO_DEPARTMENT' | t) }}</p>
          </div>
        </div>

        <ul class="contacts">
          @if (member.officialEmail || member.personalEmail) {
            <li>
              <cmp-icon name="envelope" [size]="15" />
              <span>{{ member.officialEmail || member.personalEmail }}</span>
            </li>
          }
          @if (member.officialPhone || member.personalPhone) {
            <li>
              <cmp-icon name="phone" [size]="15" />
              <span>{{ member.officialPhone || member.personalPhone }}</span>
            </li>
          }
          <li>
            <cmp-icon name="identification-badge-bold" [size]="15" />
            <span>{{ member.employeeCode }}</span>
          </li>
        </ul>

        <!--
          Whether this person can actually sign in, said plainly. An
          appointment is not an account, and a screen that shows only the
          employment leaves an administrator guessing why somebody cannot get
          in.
        -->
        @if (!member.identityLinked) {
          <p class="account warn">
            <cmp-icon name="warning-bold" [size]="15" />
            {{ 'CI_STAFF_NO_ACCOUNT_DETAIL' | t }}
          </p>
        } @else if (member.canSignIn === false) {
          <div class="account warn">
            <cmp-icon name="warning-bold" [size]="15" />
            <span class="text">{{ 'CI_STAFF_NO_SIGN_IN_DETAIL' | t }}</span>
            <cmp-button variant="secondary" size="sm" [busy]="inviting" (click)="invite.emit()">
              <cmp-icon name="envelope" [size]="14" />
              {{ 'CI_STAFF_INVITE' | t }}
            </cmp-button>
          </div>
        } @else if (member.canSignIn === true) {
          <div class="account good">
            <cmp-icon name="check-circle-bold" [size]="15" />
            <span class="text">{{ 'CI_STAFF_CAN_SIGN_IN' | t }}</span>
            <cmp-button variant="ghost" size="sm" [busy]="inviting" (click)="invite.emit()">
              {{ 'CI_STAFF_INVITE_AGAIN' | t }}
            </cmp-button>
          </div>
        }
      </aside>

      <section class="card appointment">
          <h3>
            <cmp-icon name="identification-badge-bold" [size]="16" />
            {{ 'CI_STAFF_SECTION_POST' | t }}
          </h3>

          <!-- The employment as a short timeline: joined, confirmed, and left
               where that has happened. Dates in a row read as a sequence;
               the same dates in a list do not. -->
          <ol class="timeline">
            <li>
              <span class="when">{{ dateOr(member.joiningDate) }}</span>
              <span class="what">{{ 'CI_STAFF_FORM_JOINING' | t }}</span>
            </li>
            <li [class.pending]="!member.confirmationDate">
              <span class="when">{{ dateOr(member.confirmationDate) }}</span>
              <span class="what">{{ 'CI_STAFF_FORM_CONFIRMATION' | t }}</span>
            </li>
            @if (member.relievingDate) {
              <li class="ended">
                <span class="when">{{ member.relievingDate | date: 'mediumDate' }}</span>
                <span class="what">{{ 'CI_STAFF_RELIEVE_DATE' | t }}</span>
              </li>
            }
          </ol>

          <dl class="details">
            <dt>{{ 'CI_STAFF_FORM_CATEGORY' | t }}</dt>
            <dd>{{ categoryKeyFor(member.staffCategory) | t }}</dd>

            <dt>{{ 'CI_STAFF_FORM_EMPLOYMENT_TYPE' | t }}</dt>
            <dd>{{ employmentKeyFor(member.employmentType) | t }}</dd>

            <dt>{{ 'CI_STAFF_FORM_LOAD' | t }}</dt>
            <dd>{{ loadLabel() }}</dd>
          </dl>
        </section>

        <section class="card academic">
          <h3>
            <cmp-icon name="certificate-bold" [size]="16" />
            {{ 'CI_STAFF_SECTION_ACADEMIC' | t }}
          </h3>

          <div class="chips">
            @if (member.highestQualification) {
              <span class="chip strong">{{ member.highestQualification }}</span>
            }
            @if (member.specialization) {
              <span class="chip">{{ member.specialization }}</span>
            }
            <span class="chip quiet">{{ experienceLabel() }} {{ 'CI_STAFF_EXPERIENCE_TOTAL' | t }}</span>
          </div>

          <dl class="details">
            <dt>{{ 'CI_STAFF_FORM_DOB' | t }}</dt>
            <dd>{{ dateOr(member.dateOfBirth) }}</dd>

            <dt>{{ 'CI_STAFF_FORM_GENDER' | t }}</dt>
            <dd>{{ member.gender || '—' }}</dd>

            <dt>{{ 'CI_STAFF_FORM_PERSONAL_EMAIL' | t }}</dt>
            <dd>{{ member.personalEmail || '—' }}</dd>

            <dt>{{ 'CI_STAFF_FORM_PERSONAL_PHONE' | t }}</dt>
            <dd>{{ member.personalPhone || '—' }}</dd>
          </dl>
        </section>

        <!-- Where they live. One card per address, because a permanent
             address and a current one are different facts and stacking them
             in one block reads as one long address. -->
        <section class="card addresses">
          <h3>
            <cmp-icon name="buildings-bold" [size]="16" />
            {{ 'CI_STAFF_SECTION_ADDRESS' | t }}
          </h3>

          @if (addresses().length === 0) {
            <p class="none">{{ 'CI_STAFF_ADDRESS_EMPTY' | t }}</p>
          } @else {
            <ul class="address-list">
              @for (address of addresses(); track address.publicId) {
                <li>
                  <div class="kind">
                    <span class="chip">{{ addressKeyFor(address.addressType) | t }}</span>
                    @if (address.primaryAddress) {
                      <span class="chip quiet">{{ 'CI_STAFF_ADDRESS_PRIMARY' | t }}</span>
                    }
                  </div>
                  <p class="lines">{{ address.formatted }}</p>
                  <p class="place">
                    <cmp-icon name="info" [size]="13" />
                    {{ location(address) }}
                  </p>

                  <!-- The place itself, drawn by Google from the coordinates
                       where somebody has resolved them and from the written
                       address where nobody has. Loaded lazily, so the map is
                       fetched when a reader scrolls to it rather than on
                       every profile that is opened. -->
                  <cmp-map-preview
                    [query]="mapQuery(address)"
                    [title]="address.formatted"
                    [openLabel]="'CI_STAFF_ADDRESS_MAP' | t"
                  />
                </li>
              }
            </ul>
          }
        </section>

        <!-- Who entered this record, and who touched it last. Two entries
             side by side, each a label above its value: the same two facts in
             a shared grid put one label beside the other's value. -->
        <section class="card record">
          <div class="entry">
            <span class="label">{{ 'CI_RECORD_CREATED_BY' | t }}</span>
            <span class="value">
              {{ member.creatorName || ('CI_RECORD_SOMEONE' | t) }}
              @if (member.createdTime) {
                <span class="on">· {{ member.createdTime | date: 'mediumDate' }}</span>
              }
            </span>
          </div>

          <div class="entry">
            <span class="label">{{ 'CI_RECORD_CHANGED_BY' | t }}</span>
            <span class="value">
              {{ member.lastModifierName || ('CI_RECORD_SOMEONE' | t) }}
              @if (member.modifiedTime) {
                <span class="on">· {{ member.modifiedTime | date: 'mediumDate' }}</span>
              }
            </span>
          </div>
        </section>
    </div>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    /*
      One grid for the whole tab rather than a card beside a column of cards.
      Nesting them meant the wide cards could only use the right-hand column,
      which left a column of nothing under the identity card; here they run
      the full width and the page has no holes in it.
    */
    .layout {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      gap: var(--cmp-s4);
      align-items: start;
    }
    .identity { grid-column: span 3; }
    .appointment, .academic { grid-column: span 4; }
    .layout > .card.addresses, .layout > .card.record { grid-column: 1 / -1; }

    /* The three cards on the first row end level with each other. */
    .identity, .appointment, .academic { align-self: stretch; }

    /* Too narrow for three columns. Two cards share the first row and the
       third takes the whole of the second, rather than sitting beside an
       empty third of the page. Its fields pair up to fill that width. */
    @media (max-width: 1100px) {
      .identity { grid-column: span 5; }
      .appointment { grid-column: span 7; }
      .academic { grid-column: 1 / -1; }
      .academic .details { grid-template-columns: 130px 1fr 130px 1fr; }
    }
    @media (max-width: 760px) {
      .identity, .appointment, .academic { grid-column: 1 / -1; }
      .academic .details { grid-template-columns: 110px 1fr; }
    }

    .card {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
    }
    /* Cards that share the first row are levelled with each other. */
    .identity, .appointment, .academic { height: 100%; }
    h3 {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0 0 var(--cmp-s3);
      font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text);
    }
    .identity h3 { font: var(--cmp-body-strong); }
    h3 cmp-icon { color: var(--cmp-text-muted); }

    .identity { display: flex; flex-direction: column; }
    .who { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .names { min-width: 0; }
    .photo, .avatar { width: 52px; height: 52px; flex: none; border-radius: 50%; }
    .photo { object-fit: cover; background: var(--cmp-surface-sunken); }
    .avatar {
      display: grid; place-items: center;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-h2); font-weight: 600;
    }
    .identity h3 { margin: 0; }
    .post { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .where { margin: 2px 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .post, .where { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

    .contacts { list-style: none; margin: var(--cmp-s3) 0 0; padding: var(--cmp-s3) 0 0;
      border-top: 1px solid var(--cmp-border-subtle);
      display: flex; flex-direction: column; gap: var(--cmp-s2); text-align: left; }
    .contacts li { display: flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-small); color: var(--cmp-text); min-width: 0; }
    .contacts cmp-icon { color: var(--cmp-text-muted); flex: none; }
    .contacts span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

    /* The employment as a sequence rather than a list of dates. */
    .timeline { list-style: none; margin: 0 0 var(--cmp-s3); padding: 0;
      display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .timeline li {
      display: flex; align-items: baseline; gap: var(--cmp-s3);
      padding-left: var(--cmp-s3);
      border-left: 2px solid var(--accentColor500);
    }
    .timeline li.pending { border-left-color: var(--cmp-border); }
    .timeline li.ended { border-left-color: var(--statusDanger); }
    .timeline .when { font: var(--cmp-body-strong); color: var(--cmp-text); min-width: 110px; }
    .timeline .what { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .chips { display: flex; flex-wrap: wrap; gap: var(--cmp-s2); margin-bottom: var(--cmp-s3); }
    .chip {
      padding: 2px var(--cmp-s2); border-radius: 999px;
      background: var(--cmp-surface-sunken); color: var(--cmp-text);
      font: var(--cmp-caption);
    }
    .chip.strong { background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text)); font-weight: 600; }
    .chip.quiet { color: var(--cmp-text-muted); }

    .details { display: grid; grid-template-columns: 130px 1fr; gap: var(--cmp-s2) var(--cmp-s4); margin: 0; }
    .details dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }

    /* Quieter than the fields above it: this is provenance, not content. */
    .record { display: flex; flex-wrap: wrap; gap: var(--cmp-s2) var(--cmp-s6); }
    .record .entry { display: flex; flex-direction: column; gap: 2px; min-width: 200px; }
    .record .label { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .record .value { font: var(--cmp-small); color: var(--cmp-text-secondary); }
    .record .on { color: var(--cmp-text-muted); }

    .address-list { list-style: none; margin: 0; padding: 0;
      display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: var(--cmp-s3); align-items: start; }
    .address-list li {
      display: flex; flex-direction: column; gap: var(--cmp-s2);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface-sunken);
    }
    .kind { display: flex; gap: var(--cmp-s1); }
    .address-list .lines { margin: 0; font: var(--cmp-small); color: var(--cmp-text); line-height: 1.4; }
    .address-list .place {
      display: flex; align-items: center; gap: var(--cmp-s1);
      margin: 0; font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
    .none { margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted); }
    .address-list cmp-map-preview { display: block; margin-top: auto; }

    /* Wraps rather than squeezes. In a narrow column the sentence and the
       button cannot sit side by side, and a text column a few characters
       wide stacks one word per line; the button drops below instead. */
    .account {
      display: flex; flex-wrap: wrap; align-items: center;
      gap: var(--cmp-s2);
      margin: var(--cmp-s3) 0 0;
      padding: var(--cmp-s2) var(--cmp-s3);
      border-radius: var(--cmp-r-md);
      font: var(--cmp-caption);
      line-height: 1.35;
      text-align: left;
    }
    .account cmp-icon { flex: none; }
    .account .text { flex: 1 1 11ch; min-width: 0; }
    .account cmp-button { flex: none; }
    .account.warn { background: var(--statusWarningBg); color: var(--statusWarning); }
    .account.good { background: var(--statusSuccessBg); color: var(--statusSuccess); }
  `],
})
export class StaffProfileTab {

  /** The person whose record to show. */
  @Input({ required: true }) member!: Staff;

  /** Whether an invitation is on its way. */
  @Input() inviting = false;

  /** The person asked for an invitation to be sent. */
  readonly invite = output<void>();

  /**
   * Whether the photograph could not be fetched.
   *
   * <p>A link to a picture can break - the file moves, the host is offline, the
   * machine has no internet - and a broken image icon where a face should be
   * looks like a fault in this product. Their initials stand in instead.
   */
  readonly photoFailed = signal(false);

  /** Two letters for the circle, from their name or their code. */
  initials(): string {
    const name = (this.member.fullName ?? '').trim();
    if (name === '') {
      return this.member.employeeCode.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  /** The addresses on file, or an empty list where none was fetched. */
  addresses(): NonNullable<Staff['addresses']> {
    return this.member.addresses ?? [];
  }

  addressKeyFor(type: string): string {
    return `CI_ADDRESS_${type}`;
  }

  /**
   * Where the address is, in the words a reader uses.
   *
   * <p>City, district and state, plus the coordinates where somebody has
   * resolved them - which is what makes an address a location rather than a
   * line of text.
   */
  location(address: NonNullable<Staff['addresses']>[number]): string {
    const parts = [address.city, address.district, address.state, address.country]
      .filter((part): part is string => !!part && part.trim() !== '');

    const place = Array.from(new Set(parts)).join(' · ');
    if (address.latitude === null || address.longitude === null) {
      return place;
    }
    return `${place} · ${address.latitude}, ${address.longitude}`;
  }

  /**
   * What to put on the map for one address.
   *
   * <p>Coordinates where they have been resolved, because they are exact; the
   * written address otherwise, which is what somebody would type themselves
   * and which Google resolves the same way.
   */
  mapQuery(address: NonNullable<Staff['addresses']>[number]): string {
    return address.latitude !== null && address.longitude !== null
      ? `${address.latitude},${address.longitude}`
      : address.formatted;
  }

  categoryKeyFor(category: string): string {
    return `CI_STAFF_CATEGORY_${category}`;
  }

  employmentKeyFor(type: string): string {
    return `CI_EMPLOYMENT_${type}`;
  }

  /** A date as text, or a dash where none is recorded. */
  dateOr(value: string | null): string {
    if (!value) {
      return '—';
    }
    return new Date(value).toLocaleDateString(undefined, {
      year: 'numeric', month: 'short', day: 'numeric',
    });
  }

  /**
   * Service here plus whatever they brought with them.
   *
   * Counted from the joining date rather than stored, so it is right on the
   * day it is read; what they did before joining is the only part anybody has
   * to type in.
   */
  experienceLabel(): string {
    const months = this.monthsSinceJoining() + (this.member.priorExperienceMonths ?? 0);
    if (months <= 0) {
      return '—';
    }
    const years = Math.floor(months / 12);
    const rest = months % 12;
    return years > 0 ? `${years}y ${rest}m` : `${rest}m`;
  }

  loadLabel(): string {
    const hours = this.member.teachingLoadHoursPerWeek;
    return hours === null || hours === undefined ? '—' : `${hours}`;
  }

  private monthsSinceJoining(): number {
    if (!this.member.joiningDate) {
      return 0;
    }
    const joined = new Date(this.member.joiningDate);
    const until = this.member.relievingDate ? new Date(this.member.relievingDate) : new Date();
    const months = (until.getFullYear() - joined.getFullYear()) * 12
      + (until.getMonth() - joined.getMonth());
    return Math.max(0, months);
  }
}
