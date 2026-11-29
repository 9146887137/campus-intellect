import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  Input,
  inject,
  output,
  signal,
} from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';

/** One entry in a row's menu. */
export interface RowMenuItem {
  /** What the page gets back when this entry is chosen. */
  key: string;
  /** The text, already translated by the page. */
  label: string;
  /** An icon name from the shared set. */
  icon: string;
  /** Red, for an entry that removes something. */
  danger?: boolean;
}

/**
 * The three dots at the end of a row, and the menu behind them.
 *
 * One control per row rather than a button per action, which is how core's
 * grids work: a row with three icon buttons spends a column on actions that
 * are rarely used, and reads as three things competing with the data.
 *
 * The menu is positioned with `position: fixed` against the button's own
 * rectangle. A menu laid out inside the row would be cut off, because a grid
 * cell clips what overflows it - that is what keeps long values from spilling
 * into the next column.
 */
@Component({
  selector: 'cmp-row-menu',
  standalone: true,
  imports: [ButtonComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <!-- Disabled rather than opening on nothing: a menu that opens as an
         empty white box reads as a bug, where a dead trigger reads as "there
         is nothing to do with this row", which is the truth. -->
    <cmp-button
      variant="ghost"
      size="sm"
      iconOnly
      [disabled]="items.length === 0"
      [ariaLabel]="triggerLabel"
      (click)="toggle($event)"
    >
      <cmp-icon name="dots-three-vertical-bold" [size]="16" />
    </cmp-button>

    @if (open()) {
      <div
        class="menu"
        role="menu"
        [style.top.px]="top()"
        [style.left.px]="left()"
      >
        @for (item of items; track item.key) {
          <button
            type="button"
            role="menuitem"
            class="item"
            [class.danger]="item.danger"
            (click)="choose(item, $event)"
          >
            <cmp-icon [name]="item.icon" [size]="16" />
            <span>{{ item.label }}</span>
          </button>
        }
      </div>
    }
  `,
  styles: [`
    :host { display: inline-flex; position: relative; }
    .menu {
      position: fixed;
      z-index: 150;
      min-width: 190px;
      padding: var(--cmp-s2);
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-lg);
      display: flex;
      flex-direction: column;
    }
    .item {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s2) var(--cmp-s4);
      background: transparent;
      border: 0;
      border-radius: var(--cmp-r-sm);
      font: var(--cmp-body);
      color: var(--cmp-text);
      text-align: left;
      cursor: pointer;
      white-space: nowrap;
    }
    /* Icon and label carry the same weight, as core's row menus do: a red
       Delete shouts from a menu that has to be opened deliberately anyway. */
    .item cmp-icon { color: var(--cmp-text); }
    .item:hover { background: var(--cmp-surface-sunken); }
    .item:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); }
    /* Still available, for a menu where one entry genuinely needs the warning. */
    .item.danger, .item.danger cmp-icon { color: var(--statusDanger); }
    .item.danger:hover { background: var(--statusDangerBg); }
  `],
})
export class RowMenuComponent {

  /** The entries, in the order they appear. */
  @Input({ required: true }) items: RowMenuItem[] = [];

  /** What the dots are called aloud, translated by the page. */
  @Input() triggerLabel = 'Actions';

  /** The key of the entry that was chosen. */
  readonly select = output<string>();

  readonly open = signal(false);
  readonly top = signal(0);
  readonly left = signal(0);

  private readonly host = inject(ElementRef<HTMLElement>);

  /** Roughly how tall the menu is, used to decide whether it opens upwards. */
  private static readonly ESTIMATED_HEIGHT = 44;
  private static readonly WIDTH = 190;

  toggle(event: Event): void {
    event.stopPropagation();
    if (this.items.length === 0) {
      return;
    }
    if (this.open()) {
      this.open.set(false);
      return;
    }
    this.placeMenu();
    this.open.set(true);
  }

  /**
   * Picks an entry.
   *
   * <p>The click is stopped here. The menu is drawn inside the row it belongs
   * to, so without this a click on "Deactivate" would also reach the row and
   * open the record - the page would act on the entry and navigate away from
   * it in the same breath.
   */
  choose(item: RowMenuItem, event: Event): void {
    event.stopPropagation();
    this.open.set(false);
    this.select.emit(item.key);
  }

  /** A click anywhere else closes the menu, as a menu should. */
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.open() && !this.host.nativeElement.contains(event.target as Node)) {
      this.open.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.open.set(false);
  }

  /**
   * Scrolling moves the row out from under a fixed menu, so the menu closes
   * rather than hanging over whatever has scrolled into its place.
   */
  @HostListener('window:scroll')
  @HostListener('window:resize')
  onViewportChanged(): void {
    this.open.set(false);
  }

  /**
   * Puts the menu under the dots, pulled inside the window on both axes.
   *
   * Right-aligned to the button, because the dots sit at the end of a row and
   * a menu hanging off the right edge would be half off screen. It flips above
   * the button when there is no room below, for the last rows of a long list.
   */
  private placeMenu(): void {
    const button = (this.host.nativeElement as HTMLElement).getBoundingClientRect();
    const spaceBelow = window.innerHeight - button.bottom;
    const estimated = RowMenuComponent.ESTIMATED_HEIGHT * Math.max(this.items.length, 1);

    const openUpwards = spaceBelow < estimated && button.top > estimated;
    this.top.set(openUpwards ? button.top - estimated - 4 : button.bottom + 4);

    const right = button.right - RowMenuComponent.WIDTH;
    this.left.set(Math.max(8, right));
  }
}
