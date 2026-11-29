import { ChangeDetectionStrategy, Component, Input, booleanAttribute, output } from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';
import { ModalComponent } from './modal.component';
import { StatusChipComponent } from './status-chip.component';

/**
 * The panel a record is created or edited in.
 *
 * An icon beside the title, chips saying what is being made, the sections,
 * and two buttons at the bottom where the save stays out of reach until the
 * form can be saved.
 *
 * Each section says how many of its own required fields are still empty,
 * which is the useful half of a progress count: it points at where to go
 * next, where a total only says how far there is to go.
 */
@Component({
  selector: 'cmp-form-dialog',
  standalone: true,
  imports: [ButtonComponent, IconComponent, ModalComponent, StatusChipComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-modal
      size="xl"
      hideHeader
      [title]="title"
      [closeLabel]="closeLabel"
      (dismiss)="cancel.emit()"
    >
      <header class="head">
        <span class="badge">
          <cmp-icon [name]="icon" [size]="18" />
        </span>

        <div class="titles">
          <h2>{{ title }}</h2>
          @if (chips.length > 0) {
            <div class="chips">
              @for (chip of chips; track chip) {
                <cmp-status-chip [label]="chip" tone="info" />
              }
            </div>
          }
        </div>

        <cmp-button variant="ghost" size="sm" iconOnly [ariaLabel]="closeLabel" (click)="cancel.emit()">
          <cmp-icon name="close" [size]="16" />
        </cmp-button>
      </header>

      <div class="sections">
        <ng-content />
      </div>

      <div modalFooter>
        <cmp-button variant="secondary" [disabled]="busy" (click)="cancel.emit()">
          {{ cancelLabel }}
        </cmp-button>
        <cmp-button variant="primary" [busy]="busy" [disabled]="!canSubmit" (click)="submit.emit()">
          {{ submitLabel }}
        </cmp-button>
      </div>
    </cmp-modal>
  `,
  styles: [`
    /* The header is pulled out to the panel's edges and stays put while the
       sections scroll under it, so the title and the progress are always
       visible on a long form. */
    .head {
      position: sticky;
      top: calc(var(--cmp-s4) * -1);
      z-index: 1;
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s2) var(--cmp-s4);
      background: var(--cmp-surface);
      border-bottom: 1px solid var(--cmp-border-subtle);
      margin: calc(var(--cmp-s4) * -1) calc(var(--cmp-s4) * -1) var(--cmp-s4);
    }
    .badge {
      display: inline-flex; align-items: center; justify-content: center;
      width: 34px; height: 34px; flex: none;
      border-radius: 50%;
      background: var(--accentColor50);
      color: var(--accentColor700);
    }
    .titles { min-width: 0; margin-right: auto; }
    h2 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    .chips { display: flex; gap: var(--cmp-s2); margin-top: var(--cmp-s1); }

    .sections {
      display: flex;
      flex-direction: column;
      gap: var(--cmp-s2);
      padding: 0 var(--cmp-s1) var(--cmp-s1);
    }
    :host { display: block; }
  `],
})
export class FormDialogComponent {

  @Input({ required: true }) title!: string;

  /** The icon beside the title. */
  @Input() icon = 'note-pencil-bold';

  /** Short words under the title saying what is being made. */
  @Input() chips: string[] = [];

  /** Whether the save may be pressed. */
  @Input({ transform: booleanAttribute }) canSubmit = false;

  /** Whether a save is in flight. */
  @Input({ transform: booleanAttribute }) busy = false;

  @Input() submitLabel = 'Create';
  @Input() cancelLabel = 'Cancel';
  @Input() closeLabel = 'Close';

  readonly submit = output<void>();
  readonly cancel = output<void>();
}
