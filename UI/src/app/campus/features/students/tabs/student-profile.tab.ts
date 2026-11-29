import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input, output, signal } from '@angular/core';
import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { PersonAddress, Student } from '../../../core/models/campus.models';
import { ButtonComponent } from '../../../ui/button.component';
import { IconComponent } from '../../../ui/icon.component';
import { MapPreviewComponent } from '../../../ui/map-preview.component';

/**
 * Who this student is, what they are studying, and where they live.
 *
 * <p>The same shape as a member of staff's profile, for the same reason: the
 * first question a reader has is who they are looking at and how to reach
 * them, and that should not be one list among several.
 *
 * <p>The Aadhaar is shown as its last four digits and nothing more. It is on
 * file - the duplicate check uses it - and this screen is not where a copy of
 * somebody's identity document should be readable over a shoulder.
 */
@Component({
  selector: 'cmp-student-profile-tab',
  standalone: true,
  imports: [ButtonComponent, DatePipe, IconComponent, MapPreviewComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="layout">
      <aside class="card identity">
        <div class="who">
          <span class="avatar" aria-hidden="true">{{ initials() }}</span>
          <div class="names">
            <h3>{{ student.fullName || ('CI_STUDENTS_NO_NAME' | t) }}</h3>
            <p class="post">{{ student.programName || '—' }}</p>
            <p class="where">{{ student.departmentName || '—' }}</p>
          </div>
        </div>

        <ul class="contacts">
          @if (student.personalEmail) {
            <li><cmp-icon name="envelope" [size]="15" /><span>{{ student.personalEmail }}</span></li>
          }
          @if (student.personalPhone) {
            <li><cmp-icon name="phone" [size]="15" /><span>{{ student.personalPhone }}</span></li>
          }
          <li>
            <cmp-icon name="identification-badge-bold" [size]="15" />
            <span>{{ student.studentCode }}</span>
          </li>
          @if (student.registrationNumber) {
            <li><cmp-icon name="hash" [size]="15" /><span>{{ student.registrationNumber }}</span></li>
          }
        </ul>
      </aside>

      <section class="card enrolment">
        <h3>
          <cmp-icon name="graduation-cap-bold" [size]="16" />
          {{ 'CI_STUDENT_TAB_ENROLMENT' | t }}
        </h3>

        <dl class="details">
          <dt>{{ 'CI_STUDENTS_COL_PROGRAMME' | t }}</dt>
          <dd>{{ student.programName || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_BATCH' | t }}</dt>
          <dd>{{ student.batchName || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_ROLL' | t }}</dt>
          <dd>{{ student.rollNumber || '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_YEAR' | t }}</dt>
          <dd>{{ student.currentYearOfStudy ?? '—' }}</dd>

          <dt>{{ 'CI_STUDENTS_COL_ADMITTED' | t }}</dt>
          <dd>{{ student.admissionDate ? (student.admissionDate | date: 'mediumDate') : '—' }}</dd>

          <dt>{{ 'CI_STUDENT_FORM_ADMISSION_TYPE' | t }}</dt>
          <dd>{{ student.admissionType ? (('CI_ADMISSION_TYPE_' + student.admissionType) | t) : '—' }}</dd>
        </dl>
      </section>

      <section class="card identity-numbers">
        <h3>
          <cmp-icon name="identification-badge-bold" [size]="16" />
          {{ 'CI_STUDENT_TAB_IDENTITY' | t }}
        </h3>

        <dl class="details">
          <!-- The last four digits, and nothing more: the number is on file
               for the duplicate check, not for reading off a screen. -->
          <dt>{{ 'CI_STUDENT_FORM_AADHAAR' | t }}</dt>
          <dd>{{ student.aadhaarLastFour ? ('•••• •••• ' + student.aadhaarLastFour) : '—' }}</dd>

          <dt>{{ 'CI_STUDENT_FORM_PAN' | t }}</dt>
          <dd>{{ student.panNumber || '—' }}</dd>

          <dt>{{ 'CI_STUDENT_PROFILE_HOSTEL' | t }}</dt>
          <dd>{{ (student.hosteller ? 'CI_YES' : 'CI_NO') | t }}</dd>

          <dt>{{ 'CI_STUDENT_PROFILE_TRANSPORT' | t }}</dt>
          <dd>{{ (student.usesTransport ? 'CI_YES' : 'CI_NO') | t }}</dd>
        </dl>
      </section>

      <!-- Where they live, with the map beside each address, as a member of
           staff's profile shows it. -->
      <section class="card addresses">
        <header class="section-head">
          <h3>
            <cmp-icon name="buildings-bold" [size]="16" />
            {{ 'CI_STAFF_SECTION_ADDRESS' | t }}
          </h3>
          <cmp-button variant="secondary" size="sm" (click)="editAddresses.emit()">
            {{ (addresses.length === 0 ? 'CI_ACTION_ADD' : 'CI_ACTION_EDIT') | t }}
          </cmp-button>
        </header>

        @if (addresses.length === 0) {
          <p class="none">{{ 'CI_STUDENT_PROFILE_NO_ADDRESS' | t }}</p>
        } @else {
          <ul class="address-list">
            @for (address of addresses; track address.publicId) {
              <li>
                <span class="kind">
                  <strong>{{ ('CI_ADDRESS_' + address.addressType) | t }}</strong>
                  @if (address.primaryAddress) {
                    <small>{{ 'CI_ADDRESS_PRIMARY' | t }}</small>
                  }
                </span>
                <p class="lines">{{ oneLine(address) }}</p>
                <cmp-map-preview
                  [query]="mapQueryFor(address)"
                  [title]="oneLine(address)"
                  [openLabel]="'CI_ADDRESS_OPEN_MAP' | t"
                />
              </li>
            }
          </ul>
        }
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; padding: var(--cmp-s5); overflow-y: auto; }

    .layout {
      display: grid;
      grid-template-columns: repeat(12, minmax(0, 1fr));
      gap: var(--cmp-s4);
      align-items: start;
    }
    .identity { grid-column: span 3; }
    .enrolment, .identity-numbers { grid-column: span 4; }
    .layout > .card.addresses { grid-column: 1 / -1; }
    .identity, .enrolment, .identity-numbers { height: 100%; }

    @media (max-width: 1100px) {
      .identity { grid-column: span 5; }
      .enrolment { grid-column: span 7; }
      .identity-numbers { grid-column: 1 / -1; }
      .identity-numbers .details { grid-template-columns: 130px 1fr 130px 1fr; }
    }
    @media (max-width: 760px) {
      .identity, .enrolment, .identity-numbers { grid-column: 1 / -1; }
      .identity-numbers .details { grid-template-columns: 110px 1fr; }
    }

    .card {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s4);
      background: var(--cmp-surface);
    }
    h3 {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: 0 0 var(--cmp-s3);
      font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text);
    }
    h3 cmp-icon { color: var(--cmp-text-muted); }
    .section-head { display: flex; align-items: center; justify-content: space-between; gap: var(--cmp-s3); }
    .section-head h3 { margin: 0 0 var(--cmp-s3); }

    .identity { display: flex; flex-direction: column; }
    .who { display: flex; align-items: center; gap: var(--cmp-s3); min-width: 0; }
    .names { min-width: 0; }
    .identity h3 { margin: 0; }
    .avatar {
      width: 52px; height: 52px; flex: none;
      display: grid; place-items: center;
      border-radius: 50%;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
      font: var(--cmp-h2); font-weight: 600;
    }
    .post { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    .where { margin: 2px 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .post, .where { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

    .contacts { list-style: none; margin: var(--cmp-s3) 0 0; padding: var(--cmp-s3) 0 0;
      border-top: 1px solid var(--cmp-border-subtle);
      display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .contacts li { display: flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-small); color: var(--cmp-text); min-width: 0; }
    .contacts cmp-icon { color: var(--cmp-text-muted); flex: none; }
    .contacts span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

    .details { display: grid; grid-template-columns: 140px 1fr; gap: var(--cmp-s2) var(--cmp-s4); margin: 0; }
    .details dt { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .details dd { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }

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
    .kind { display: flex; gap: var(--cmp-s1); align-items: baseline; }
    .kind small { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .address-list .lines { margin: 0; font: var(--cmp-small); color: var(--cmp-text); line-height: 1.4; }
    .address-list cmp-map-preview { display: block; margin-top: auto; }
    .none { margin: 0; font: var(--cmp-small); color: var(--cmp-text-muted); }
  `],
})
export class StudentProfileTab {

  /** The student being shown, already loaded by the page. */
  @Input({ required: true }) student!: Student;

  /** Where they live, loaded by the page. */
  @Input() addresses: PersonAddress[] = [];

  /** The reader asked to change the addresses. */
  readonly editAddresses = output<void>();

  readonly photoFailed = signal(false);

  /** Two letters for the circle, from their name or their code. */
  initials(): string {
    const name = (this.student.fullName ?? '').trim();
    if (name === '') {
      return this.student.studentCode.slice(0, 2).toUpperCase();
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : '';
    return (first + last).toUpperCase();
  }

  /** The address as somebody would write it on an envelope. */
  oneLine(address: PersonAddress): string {
    return [
      address.addressLine1,
      address.addressLine2,
      address.landmark,
      address.city,
      address.district,
      address.state,
      address.postcode,
      address.country,
    ].filter((part) => part !== null && part !== '').join(', ');
  }

  /**
   * What the map is asked for.
   *
   * <p>The coordinates where somebody has resolved them, because they are
   * exact; the written address where nobody has, which is what a person
   * would type themselves.
   */
  mapQueryFor(address: PersonAddress): string {
    if (address.latitude !== null && address.longitude !== null) {
      return `${address.latitude},${address.longitude}`;
    }
    return this.oneLine(address);
  }
}
