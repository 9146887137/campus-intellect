import { ChangeDetectionStrategy, Component, Input, booleanAttribute, signal } from '@angular/core';
import { IconComponent } from './icon.component';

/**
 * One block of a form: an icon, a name, what the block is for, and its fields.
 *
 * A long form read as one list of twenty boxes is a wall. Split into blocks
 * with a line each saying what they are for, it reads as a few short
 * questions - and a block that says how many of its required fields are still
 * empty tells somebody where to go next without them hunting for red.
 *
 * Collapsible, because a block that is already filled in is noise while the
 * next one is being worked on.
 */
@Component({
  selector: 'cmp-form-section',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="section">
      <header>
        <span class="badge" [class]="'badge ' + tone">
          <cmp-icon [name]="icon" [size]="16" />
        </span>

        <div class="titles">
          <h3>{{ title }}</h3>
          @if (subtitle) {
            <p>{{ subtitle }}</p>
          }
        </div>

        @if (remaining > 0) {
          <span class="remaining">{{ remaining }} {{ remainingLabel }}</span>
        }

        <button
          type="button"
          class="toggle"
          [attr.aria-expanded]="open()"
          [attr.aria-label]="title"
          (click)="open.set(!open())"
        >
          <cmp-icon [name]="open() ? 'chevron-down' : 'chevron-right'" [size]="16" />
        </button>
      </header>

      @if (open()) {
        <div class="body">
          <ng-content />
        </div>
      }
    </section>
  `,
  styles: [`
    :host { display: block; }
    .section {
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      background: var(--cmp-surface);
      box-shadow: var(--cmp-shadow-sm);
    }
    /* The header reads as the handle of the block: tinted, so the fields
       below sit on plain white and the eye finds the next block quickly. */
    .section > header { background: var(--neutral50); border-radius: var(--cmp-r-lg) var(--cmp-r-lg) 0 0; }
    .section:has(.body) > header { border-bottom: 1px solid var(--cmp-border-subtle); }
    header {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s2) var(--cmp-s4);
    }
    .badge {
      display: inline-flex; align-items: center; justify-content: center;
      width: 30px; height: 30px; flex: none;
      border-radius: var(--cmp-r-md);
      background: var(--accentColor50);
      color: var(--accentColor700);
    }
    .badge.neutral { background: var(--cmp-surface-sunken); color: var(--cmp-text-secondary); }
    .badge.success { background: var(--statusSuccessBg); color: var(--statusSuccess); }
    .badge.warning { background: var(--statusWarningBg); color: var(--statusWarning); }

    .titles { min-width: 0; }
    h3 { margin: 0; font: var(--cmp-body-strong); color: var(--cmp-text); }
    header p { margin: 1px 0 0; font: var(--cmp-caption); font-weight: 400; color: var(--cmp-text-muted); }

    /* Amber, and only while something is missing: a block that is done says
       nothing rather than showing a green tick nobody needs to read. */
    .remaining {
      margin-left: auto;
      padding: 2px var(--cmp-s3);
      border-radius: var(--cmp-r-full);
      background: var(--statusWarningBg);
      color: var(--statusWarning);
      font: var(--cmp-caption);
      white-space: nowrap;
    }
    .toggle {
      margin-left: auto;
      background: none; border: 0; padding: var(--cmp-s1);
      color: var(--cmp-text-secondary);
      cursor: pointer;
      display: inline-flex;
    }
    .remaining + .toggle { margin-left: 0; }
    .toggle:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); border-radius: var(--cmp-r-sm); }

    .body { padding: var(--cmp-s3) var(--cmp-s4) var(--cmp-s4); }
  `],
})
export class FormSectionComponent {

  @Input({ required: true }) title!: string;

  /** One line on what this block is for. */
  @Input() subtitle = '';

  /** An icon from the shared set. */
  @Input() icon = 'note-bold';

  /** The badge's colour. */
  @Input() tone: 'accent' | 'neutral' | 'success' | 'warning' = 'accent';

  /** How many required fields in this block are still empty. Zero hides the chip. */
  @Input() remaining = 0;

  /** The words after that number, translated by the page. */
  @Input() remainingLabel = 'required left';

  /** Whether the block starts open. */
  @Input({ transform: booleanAttribute }) set expanded(value: boolean) {
    this.open.set(value);
  }

  readonly open = signal(true);
}
