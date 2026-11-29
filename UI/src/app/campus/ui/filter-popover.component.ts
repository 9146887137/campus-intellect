import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  Input,
  booleanAttribute,
  inject,
  output,
  signal,
} from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';

/**
 * The funnel, and the small card of filters behind it.
 *
 * A card anchored to the button rather than a row pushed into the toolbar:
 * the filters are an aside, and a row that appears and disappears moves the
 * grid under the reader's eye every time it is opened.
 *
 * The controls are projected, so each list decides what it filters on while
 * the opening, closing and placing are decided once here.
 *
 * Positioned with `position: fixed` against the button's own rectangle, for
 * the same reason the row menu is: a card laid out inside the toolbar would be
 * clipped by the card the toolbar sits in.
 */
@Component({
  selector: 'cmp-filter-popover',
  standalone: true,
  imports: [ButtonComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-button
      variant="subtle"
      iconOnly
      [ariaLabel]="triggerLabel"
      (click)="toggle($event)"
    >
      <cmp-icon name="filter" [size]="16" />
      @if (active) {
        <span class="dot" aria-hidden="true"></span>
      }
    </cmp-button>

    @if (open()) {
      <div class="card" role="dialog" [attr.aria-label]="triggerLabel" [style.top.px]="top()" [style.left.px]="left()">
        <header>
          <span>{{ triggerLabel }}</span>
          @if (active) {
            <button type="button" class="clear" (click)="clear.emit()">{{ clearLabel }}</button>
          }
        </header>

        <div class="body">
          <ng-content />
        </div>
      </div>
    }
  `,
  styles: [`
    :host { display: inline-flex; position: relative; }
    /* A filter that is doing something says so, so a short list is never a
       mystery. */
    .dot {
      position: absolute; top: 4px; right: 4px;
      width: 7px; height: 7px; border-radius: 50%;
      background: var(--accentColor500);
      border: 1.5px solid var(--cmp-surface);
    }
    .card {
      position: fixed;
      z-index: 150;
      width: 260px;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-lg);
    }
    header {
      display: flex; align-items: center; justify-content: space-between;
      padding: var(--cmp-s3) var(--cmp-s4);
      border-bottom: 1px solid var(--cmp-border-subtle);
      font: var(--cmp-body-strong);
      color: var(--cmp-text);
    }
    .clear {
      background: none; border: 0; padding: 0;
      font: var(--cmp-small);
      color: var(--cmp-link);
      cursor: pointer;
    }
    .clear:hover { text-decoration: underline; }
    .body { padding: var(--cmp-s4); display: flex; flex-direction: column; gap: var(--cmp-s3); }
  `],
})
export class FilterPopoverComponent {

  /** What the funnel is called aloud, and the card's heading. */
  @Input() triggerLabel = 'Filters';

  /** The word on the link that clears everything. */
  @Input() clearLabel = 'Clear';

  /** Whether any filter is set, which shows the dot and the clear link. */
  @Input({ transform: booleanAttribute }) active = false;

  /** The clear link was used. */
  readonly clear = output<void>();

  readonly open = signal(false);
  readonly top = signal(0);
  readonly left = signal(0);

  private static readonly WIDTH = 260;

  private readonly host = inject(ElementRef<HTMLElement>);

  toggle(event: Event): void {
    event.stopPropagation();
    if (this.open()) {
      this.open.set(false);
      return;
    }
    this.place();
    this.open.set(true);
  }

  /** A click anywhere else closes the card, as an aside should. */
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

  @HostListener('window:resize')
  @HostListener('window:scroll')
  onViewportChanged(): void {
    this.open.set(false);
  }

  /** Under the funnel, right-aligned to it and kept inside the window. */
  private place(): void {
    const button = (this.host.nativeElement as HTMLElement).getBoundingClientRect();
    this.top.set(button.bottom + 6);
    this.left.set(Math.max(8, button.right - FilterPopoverComponent.WIDTH));
  }
}
