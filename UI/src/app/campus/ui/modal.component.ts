import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  Input,
  OnDestroy,
  booleanAttribute,
  inject,
  output,
} from '@angular/core';
import { ButtonComponent } from './button.component';
import { IconComponent } from './icon.component';

/**
 * The panel a form or a confirmation opens in.
 *
 * It is a plain element rather than a service that injects one, because the
 * page already knows when the panel is open - it is the same signal that
 * decides what the form is editing. A service would hold that state twice.
 *
 * Closing is the caller's decision: this emits `dismiss` for Escape, the
 * backdrop and the X, and does not remove itself. A form in the middle of
 * saving should not vanish because the backdrop was clicked.
 */
@Component({
  selector: 'cmp-modal',
  standalone: true,
  imports: [ButtonComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="backdrop" (click)="onBackdrop($event)">
      <div
        class="panel"
        [class]="'panel ' + size"
        [class.centred]="centred"
        role="dialog"
        aria-modal="true"
        [attr.aria-label]="title"
      >
        @if (!hideHeader) {
        <header>
          <div class="titles">
            <h2>{{ title }}</h2>
            @if (subtitle) {
              <p>{{ subtitle }}</p>
            }
          </div>
          <cmp-button variant="ghost" size="sm" iconOnly [ariaLabel]="closeLabel" (click)="dismiss.emit()">
            <cmp-icon name="close" [size]="16" />
          </cmp-button>
        </header>
        }

        <div class="body">
          <ng-content />
        </div>

        <footer>
          <ng-content select="[modalFooter]" />
        </footer>
      </div>
    </div>
  `,
  styles: [`
    .backdrop {
      position: fixed; inset: 0; z-index: 100;
      display: flex; align-items: flex-start; justify-content: center;
      padding: var(--cmp-s8) var(--cmp-s4);
      /* The same scrim campus-core uses - 20% of its darkest tone. A heavier
         one reads as the page being blurred out rather than simply behind. */
      background: rgba(0, 22, 46, .20);
      overflow-y: auto;
    }
    .panel {
      width: 100%;
      max-width: 440px;
      display: flex;
      flex-direction: column;
      /* Never taller than the window. The body scrolls inside instead, so the
         title and the buttons stay where they were put - a footer that has
         scrolled off the bottom is a dialog people think is broken. */
      max-height: calc(100vh - var(--cmp-s8) * 2);
      background: var(--cmp-surface);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-lg);
      overflow: hidden;
    }
    .panel.md { max-width: 560px; }
    .panel.lg { max-width: 760px; }
    /* Three columns of compact fields, and no wider: a form that spans the
       whole screen makes the eye travel further than the content deserves. */
    .panel.xl { max-width: 840px; }
    /* Centred in the window rather than near the top, using auto margins
       rather than centring the backdrop: a panel taller than the window then
       still starts at the top and scrolls, instead of losing its head. */
    .panel.centred { margin: auto; }
    header {
      display: flex; align-items: flex-start; justify-content: space-between;
      gap: var(--cmp-s4);
      padding: var(--cmp-s4) var(--cmp-s4) var(--cmp-s3);
      border-bottom: 1px solid var(--cmp-border-subtle);
      flex: none;
    }
    .titles { min-width: 0; }
    h2 { margin: 0; font: var(--cmp-h3); font-weight: 600; color: var(--cmp-text); }
    header p { margin: 2px 0 0; font: var(--cmp-caption); font-weight: 400; color: var(--cmp-text-muted); }
    .body {
      flex: 1;
      min-height: 0;
      overflow-y: auto;
      padding: var(--cmp-s4);
      /* The gutter is reserved whether or not it is needed, so the content
         does not shift sideways the moment the form grows past the window. */
      scrollbar-gutter: stable;
    }
    /* A scrollbar that is always drawn, not one that fades out: a panel whose
       content scrolls should look like it does before anybody tries. */
    .body::-webkit-scrollbar { width: 10px; }
    .body::-webkit-scrollbar-track { background: var(--cmp-surface-sunken); border-radius: var(--cmp-r-full); }
    .body::-webkit-scrollbar-thumb {
      background: var(--neutral300);
      border: 2px solid var(--cmp-surface);
      border-radius: var(--cmp-r-full);
    }
    .body::-webkit-scrollbar-thumb:hover { background: var(--neutral400); }
    .body { scrollbar-width: thin; scrollbar-color: var(--neutral300) var(--cmp-surface-sunken); }
    footer {
      display: flex; align-items: center; justify-content: flex-end;
      gap: var(--cmp-s2);
      padding: var(--cmp-s3) var(--cmp-s4);
      border-top: 1px solid var(--cmp-border-subtle);
      flex: none;
      background: var(--neutral50);
      border-radius: 0 0 var(--cmp-r-lg) var(--cmp-r-lg);
    }
    footer:empty { display: none; }
  `],
})
export class ModalComponent implements AfterViewInit, OnDestroy {

  @Input({ required: true }) title!: string;
  @Input() subtitle = '';

  /**
   * How wide the panel is.
   *
   * A confirmation is narrow because it asks one thing; a form with three
   * columns of fields needs the room, and squeezing it into a reading-width
   * column is what makes a dialog feel cramped.
   */
  @Input() size: 'sm' | 'md' | 'lg' | 'xl' = 'sm';

  /** Sits in the middle of the window. For a short panel that asks one thing. */
  @Input({ transform: booleanAttribute }) centred = false;

  /** Leaves out the title bar, for a panel that speaks for itself. */
  @Input({ transform: booleanAttribute }) hideHeader = false;

  /** Label for the X, translated by the caller. */
  @Input() closeLabel = 'Close';

  /** Escape, the backdrop or the X was used. */
  readonly dismiss = output<void>();

  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly previouslyFocused = document.activeElement as HTMLElement | null;

  ngAfterViewInit(): void {
    this.focusFirstControl();
    // The page behind must not scroll under an open dialog, or a long list
    // slides away while the form sits still.
    document.body.style.overflow = 'hidden';
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
    this.previouslyFocused?.focus();
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.dismiss.emit();
  }

  /** Dismisses only on the backdrop itself, not on a click inside the panel. */
  onBackdrop(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('backdrop')) {
      this.dismiss.emit();
    }
  }

  /**
   * Moves focus into the dialog.
   *
   * Without this, focus stays on the button that opened the dialog, so the
   * first Tab goes to the page behind and Escape is the only way back.
   */
  private focusFirstControl(): void {
    const element = this.host.nativeElement as HTMLElement;
    const target = element.querySelector<HTMLElement>(
      'input:not([disabled]), textarea:not([disabled]), select:not([disabled]), button:not([disabled])',
    );
    target?.focus();
  }
}
