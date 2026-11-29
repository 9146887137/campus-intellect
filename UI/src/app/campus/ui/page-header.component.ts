import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

/**
 * The title block at the top of a page.
 *
 * Every page opens with one, so the distance between the topbar and the first
 * card is the same everywhere and a page cannot drift into its own layout.
 */
@Component({
  selector: 'cmp-page-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="text">
      <h1 class="title">{{ title }}</h1>
      @if (description) { <p class="description">{{ description }}</p> }
    </div>
    <div class="actions"><ng-content /></div>
  `,
  styles: [`
    :host {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--cmp-s4);
      margin-bottom: var(--cmp-s5);
      flex-wrap: wrap;
    }
    .title { font: var(--cmp-h1); color: var(--cmp-text); }
    .description { font: var(--cmp-small); color: var(--cmp-text-secondary); margin-top: 2px; max-width: 72ch; }
    .actions { display: flex; align-items: center; gap: var(--cmp-s2); }
  `],
})
export class PageHeaderComponent {
  @Input({ required: true }) title!: string;
  @Input() description?: string;
}
