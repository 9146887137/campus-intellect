import { ChangeDetectionStrategy, Component, Input, booleanAttribute } from '@angular/core';

/** How much weight a button carries on the screen it sits on. */
export type ButtonVariant = 'primary' | 'secondary' | 'subtle' | 'ghost' | 'danger';

export type ButtonSize = 'md' | 'sm';

/**
 * Every button in the application.
 *
 * Pages had been styling their own, which is how two "Add" buttons end up a
 * different height on two screens. The variants here are the only weights a
 * screen may use, and they are built from core's palette, so a change to the
 * theme moves every button at once.
 *
 * Content is projected, so a caller can put an icon beside the label without
 * this component knowing which icons exist.
 */
@Component({
  selector: 'cmp-button',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button
      [attr.type]="type"
      [class]="'btn ' + variant + ' ' + size"
      [class.icon-only]="iconOnly"
      [disabled]="disabled || busy"
      [attr.aria-label]="ariaLabel || null"
      [attr.aria-busy]="busy ? 'true' : null"
    >
      @if (busy) {
        <span class="spinner" aria-hidden="true"></span>
      }
      <ng-content />
    </button>
  `,
  styles: [`
    :host { display: inline-flex; }
    .btn {
      display: inline-flex; align-items: center; justify-content: center;
      gap: var(--cmp-s2);
      border-radius: var(--cmp-r-sm);
      font: var(--cmp-small);
      font-weight: 500;
      cursor: pointer;
      white-space: nowrap;
      transition: background var(--cmp-fast) var(--cmp-ease),
                  border-color var(--cmp-fast) var(--cmp-ease);
    }
    .btn.md { height: 32px; padding: 0 var(--cmp-s4); }
    .btn.sm { height: 28px; padding: 0 var(--cmp-s3); font: var(--cmp-small); }
    .btn.icon-only.md { width: 32px; padding: 0; }
    .btn.icon-only.sm { width: 28px; padding: 0; }

    .btn:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); }
    .btn:disabled { opacity: .55; cursor: not-allowed; }

    .primary   { background: var(--primaryColor500); color: var(--cmp-text-inverse); border: 1px solid var(--primaryColor500); }
    .primary:hover:not(:disabled)   { background: var(--primaryColor600); border-color: var(--primaryColor600); }

    /* The theme's own colour, at a lesser weight than the primary: a button
       that only does something to one card should read as part of the product
       rather than as a grey box the browser drew. The label carries the
       colour and the fill stays white, so a secondary next to a primary is
       still plainly the second of the two. */
    .secondary { background: var(--cmp-surface); color: var(--primaryColor600); border: 1px solid var(--primaryColor200); }
    .secondary:hover:not(:disabled) { background: var(--primaryColor50); border-color: var(--primaryColor400); }

    /* The grey square core puts its grid tools in - present without competing
       with the primary action next to it. */
    .subtle    { background: var(--neutral100); color: var(--cmp-text); border: 1px solid transparent; }
    .subtle:hover:not(:disabled)    { background: var(--neutral200); }

    .ghost     { background: transparent; color: var(--cmp-text-secondary); border: 1px solid transparent; }
    .ghost:hover:not(:disabled)     { background: var(--cmp-surface-sunken); color: var(--cmp-text); }

    .danger    { background: var(--cmp-surface); color: var(--statusDanger); border: 1px solid var(--cmp-border); }
    .danger:hover:not(:disabled)    { background: var(--statusDangerBg); border-color: var(--statusDanger); }

    /* Shown in place of nothing while a request is out, so a second click is
       visibly pointless rather than silently ignored. */
    .spinner {
      width: 13px; height: 13px; flex: none;
      border: 2px solid currentColor;
      border-right-color: transparent;
      border-radius: 50%;
      animation: spin 700ms linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }
    @media (prefers-reduced-motion: reduce) { .spinner { animation-duration: 2s; } }
  `],
})
export class ButtonComponent {
  @Input() variant: ButtonVariant = 'secondary';
  @Input() size: ButtonSize = 'md';
  @Input() type: 'button' | 'submit' = 'button';

  @Input({ transform: booleanAttribute }) disabled = false;

  /** A request is out: shows a spinner and refuses further clicks. */
  @Input({ transform: booleanAttribute }) busy = false;

  /** Square, for a button whose content is only an icon. */
  @Input({ transform: booleanAttribute }) iconOnly = false;

  /** Required when the content is only an icon, which reads as nothing aloud. */
  @Input() ariaLabel = '';
}
