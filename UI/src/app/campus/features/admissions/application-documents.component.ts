import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy, Component, Input, booleanAttribute, inject, output,
} from '@angular/core';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { ApplicationDocument, DocumentVerification } from '../../core/models/campus.models';
import { ButtonComponent } from '../../ui/button.component';
import { IconComponent } from '../../ui/icon.component';
import { ChipTone, StatusChipComponent } from '../../ui/status-chip.component';

/** What the page is asked to do with one line. */
export interface DocumentAction {
  document: ApplicationDocument;
  action: 'UPLOAD' | 'OPEN' | 'DOWNLOAD' | 'VERIFY' | 'REJECT' | 'REMOVE';
  file?: File;
}

/**
 * The documents an applicant has to produce, and what became of each.
 *
 * <p>A checklist, not a list of uploads: every line the institution asks for
 * is drawn whether or not anything has arrived, because the question somebody
 * at a desk is asking is what is still missing. A missing line is the loudest
 * thing on the panel for that reason.
 *
 * <p>The component shows and asks; the page owns the calls. Choosing a file
 * is a click on the row rather than a separate dialog - an admissions officer
 * works through four of these at a time.
 */
@Component({
  selector: 'cmp-application-documents',
  standalone: true,
  imports: [ButtonComponent, DatePipe, IconComponent, StatusChipComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="documents">
      <!-- No heading here: the pane this sits in is already called Documents,
           and saying it twice is noise. The count is the thing worth saying. -->
      <header>
        <span class="progress">{{ progress() }}</span>
      </header>

      <ul class="lines">
        @for (document of documents; track document.documentType) {
          <li [class.missing]="document.required && !document.uploaded">
            <span class="icon">
              <cmp-icon [name]="iconFor(document)" [size]="16" />
            </span>

            <div class="what">
              <span class="label">
                {{ document.label }}
                @if (document.required) {
                  <span class="req" [attr.aria-label]="'CI_DOCS_REQUIRED' | t">*</span>
                }
              </span>

              @if (document.uploaded) {
                <span class="meta">
                  {{ document.fileName }} · {{ sizeOf(document) }}
                  @if (document.uploadedAt) {
                    · {{ document.uploadedAt | date: 'd MMM, HH:mm' }}
                  }
                </span>
                @if (document.rejectionReason) {
                  <span class="why">{{ document.rejectionReason }}</span>
                }
              } @else {
                <span class="meta">
                  {{ (document.required ? 'CI_DOCS_MISSING' : 'CI_DOCS_NOT_ASKED') | t }}
                </span>
              }
            </div>

            <!-- Always rendered, even with nothing in it: an empty cell keeps
                 the buttons on every line in the same place. -->
            @if (document.uploaded && document.verificationStatus) {
              <cmp-status-chip
                [label]="('CI_DOCS_STATUS_' + document.verificationStatus) | t"
                [tone]="toneFor(document.verificationStatus)"
              />
            } @else {
              <span></span>
            }

            <div class="acts">
              @if (document.uploaded) {
                <!-- Two different jobs, so two buttons with words on them: a
                     reader checking a certificate wants it on screen, and a
                     registrar assembling a file wants it saved. -->
                <cmp-button
                  variant="secondary"
                  size="sm"
                  (click)="act.emit({ document, action: 'OPEN' })"
                >
                  <cmp-icon name="eye-bold" [size]="14" /> {{ 'CI_DOCS_VIEW' | t }}
                </cmp-button>
                <cmp-button
                  variant="secondary"
                  size="sm"
                  (click)="act.emit({ document, action: 'DOWNLOAD' })"
                >
                  <cmp-icon name="download-bold" [size]="14" /> {{ 'CI_DOCS_DOWNLOAD' | t }}
                </cmp-button>

                @if (!readOnly && document.verificationStatus !== 'VERIFIED') {
                  <cmp-button
                    variant="ghost"
                    size="sm"
                    iconOnly
                    [ariaLabel]="'CI_DOCS_VERIFY' | t"
                    (click)="act.emit({ document, action: 'VERIFY' })"
                  >
                    <cmp-icon name="check-circle-bold" [size]="15" />
                  </cmp-button>
                  <cmp-button
                    variant="ghost"
                    size="sm"
                    iconOnly
                    [ariaLabel]="'CI_DOCS_REJECT' | t"
                    (click)="act.emit({ document, action: 'REJECT' })"
                  >
                    <cmp-icon name="close" [size]="15" />
                  </cmp-button>
                }
              }

              @if (!readOnly) {
                <!-- The input is the button: a hidden field with a label over
                     it is how a file is chosen without a dialog in between. -->
                <label class="pick" [class.busy]="busy">
                  <input
                    type="file"
                    [accept]="accept"
                    [disabled]="busy"
                    (change)="chosen(document, $event)"
                  />
                  <cmp-icon name="download-bold" [size]="15" />
                  <span>{{ (document.uploaded ? 'CI_DOCS_REPLACE' : 'CI_DOCS_UPLOAD') | t }}</span>
                </label>
              }
            </div>
          </li>
        }
      </ul>

      <p class="note">
        <cmp-icon name="info" [size]="13" />
        {{ 'CI_DOCS_NOTE' | t }}
      </p>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .documents { display: flex; flex-direction: column; }
    header { display: flex; justify-content: flex-end; margin-bottom: var(--cmp-s2); }
    /* The file name is the line's subject and the longest thing on it, so it
       is what gives way when the window is narrow. */
    .what { overflow: hidden; }
    .progress { font: var(--cmp-caption); color: var(--cmp-text-secondary); }

    .lines { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    /* A grid, not a flex row: every line gives the status and the two
       buttons the same columns, so they read down the list as columns rather
       than drifting with the length of each file name. */
    .lines li {
      display: grid;
      grid-template-columns: 24px minmax(0, 1fr) 110px auto;
      align-items: center;
      gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .lines li:hover { border-color: var(--cmp-border); }
    /* The chip column holds its place on a line that has no chip yet. */
    .lines li > cmp-status-chip { justify-self: start; }
    @media (max-width: 720px) {
      .lines li { grid-template-columns: 24px minmax(0, 1fr); }
      .lines li > cmp-status-chip, .lines li .acts { grid-column: 2; justify-self: start; }
    }
    /* What is missing is the point of the panel, so it is what the eye finds. */
    .lines li.missing { border-color: var(--statusWarning); background: var(--statusWarningBg); }

    .icon { display: grid; place-items: center; width: 24px; flex: none; color: var(--cmp-text-muted); }
    .what { display: flex; flex-direction: column; min-width: 0; flex: 1; }
    .label { font: var(--cmp-small); color: var(--cmp-text); }
    .req { color: var(--statusDanger); margin-left: 2px; }
    .meta { font: var(--cmp-caption); color: var(--cmp-text-muted);
      overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .why { font: var(--cmp-caption); color: var(--statusDanger); }

    .acts { display: flex; align-items: center; justify-content: flex-end; gap: var(--cmp-s2); }
    .pick {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      height: 28px; padding: 0 var(--cmp-s3);
      border: 1px solid var(--primaryColor200);
      border-radius: var(--cmp-r-sm);
      color: var(--primaryColor600);
      font: var(--cmp-small); font-weight: 500;
      cursor: pointer; white-space: nowrap;
    }
    .pick:hover { background: var(--primaryColor50); border-color: var(--primaryColor400); }
    .pick.busy { opacity: .55; cursor: not-allowed; }
    .pick input { display: none; }

    .note {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: var(--cmp-s3) 0 0;
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
  `],
})
export class ApplicationDocumentsComponent {

  /** The checklist, as the server built it. */
  @Input() documents: ApplicationDocument[] = [];

  /** What the file picker will accept, from the institution's own list. */
  @Input() accept = 'application/pdf,image/jpeg,image/png';

  /** An upload is in flight. */
  @Input() busy = false;

  /** A finished application is read: nothing more is taken in or decided. */
  @Input({ transform: booleanAttribute }) readOnly = false;

  readonly act = output<DocumentAction>();

  private readonly translations = inject(TranslationService);

  chosen(document: ApplicationDocument, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) {
      this.act.emit({ document, action: 'UPLOAD', file });
    }
    /* Cleared, so choosing the same file again still raises a change. */
    input.value = '';
  }

  /** How much of the checklist is done, which is the thing worth counting. */
  progress(): string {
    const asked = this.documents.filter((document) => document.required);
    const done = asked.filter((document) => document.uploaded).length;
    return `${done} / ${asked.length} ${this.translations.translate('CI_DOCS_RECEIVED')}`;
  }

  sizeOf(document: ApplicationDocument): string {
    const bytes = document.sizeBytes ?? 0;
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${Math.round(bytes / 1024)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  iconFor(document: ApplicationDocument): string {
    if (!document.uploaded) {
      return 'inbox-empty';
    }
    return (document.contentType ?? '').startsWith('image/') ? 'eye-bold' : 'file-text-bold';
  }

  toneFor(status: DocumentVerification): ChipTone {
    switch (status) {
      case 'VERIFIED': return 'success';
      case 'REJECTED': return 'danger';
      case 'RESUBMIT': return 'warning';
      default: return 'neutral';
    }
  }
}
