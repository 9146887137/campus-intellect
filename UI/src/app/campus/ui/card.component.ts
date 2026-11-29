import { ChangeDetectionStrategy, Component, HostBinding, Input, booleanAttribute } from '@angular/core';

/**
 * A panel on the page background.
 *
 * Everything on a screen sits in one of these, so the surface colour, border
 * and corner radius are decided here and not re-chosen per feature. The header
 * is optional: a card with no title is just a surface.
 */
@Component({
  selector: 'cmp-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (title || subtitle) {
      <header class="head">
        <div class="titles">
          @if (title) { <h2 class="title">{{ title }}</h2> }
          @if (subtitle) { <p class="subtitle">{{ subtitle }}</p> }
        </div>
        <div class="actions"><ng-content select="[card-actions]" /></div>
      </header>
    }
    <div class="body" [class.flush]="flush" [class.fill]="fill">
      <ng-content />
    </div>
  `,
  styles: [`
    :host {
      display: block;
      min-width: 0;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-sm);
    }
    .head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--cmp-s4);
      padding: var(--cmp-s4) var(--cmp-s5);
      border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .title { font: var(--cmp-h2); color: var(--cmp-text); }
    .subtitle { font: var(--cmp-small); color: var(--cmp-text-secondary); margin-top: 2px; }
    .actions { display: flex; align-items: center; gap: var(--cmp-s2); flex: none; }
    .body { padding: var(--cmp-s5); }
    /* A table fills its card edge to edge; padding would leave the header row
       floating away from the card's own border. */
    .body.flush { padding: 0; }
    /* A card told to fill hands its own height to its content, which is what
       lets a grid scroll inside the card rather than growing it past the
       bottom of the window. min-height:0 is what makes a flex child able to
       shrink; without it the grid pushes the card taller instead of scrolling. */
    :host(.fill) { display: flex; flex-direction: column; min-height: 0; }
    .body.fill { flex: 1; min-height: 0; display: flex; flex-direction: column; }
  `],
})
export class CardComponent {
  @Input() title?: string;
  @Input() subtitle?: string;

  /** True when the content draws its own edges, such as a table. */
  @Input({ transform: booleanAttribute }) flush = false;

  /**
   * True when the card should take the height available to it rather than the
   * height of its content - a grid that scrolls inside the card.
   *
   * Also sets the class the host styling keys off, since a component cannot
   * style its own host conditionally from an input alone.
   */
  @Input({ transform: booleanAttribute })
  @HostBinding('class.fill')
  fill = false;
}
