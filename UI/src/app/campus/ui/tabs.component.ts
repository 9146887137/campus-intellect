import { ChangeDetectionStrategy, Component, Input, output } from '@angular/core';

/** One tab. The label is already translated by the page. */
export interface TabItem {
  /** What the page gets back when this tab is chosen. */
  key: string;
  label: string;
  /** A figure shown beside the label, such as how many rows the tab holds. */
  count?: number | null;
}

/**
 * The row of tabs above a panel.
 *
 * Tabs rather than separate pages: everything here is about one department,
 * and the heading and figures above stay put while the lower half changes.
 *
 * The selected tab is an input, not state held here, because the page keeps it
 * in the URL - someone sent a link to a department's staff should land on the
 * staff.
 */
@Component({
  selector: 'cmp-tabs',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="tabs" role="tablist">
      @for (tab of tabs; track tab.key) {
        <button
          type="button"
          role="tab"
          class="tab"
          [class.active]="tab.key === active"
          [attr.aria-selected]="tab.key === active"
          (click)="select.emit(tab.key)"
        >
          {{ tab.label }}
          @if (tab.count !== null && tab.count !== undefined) {
            <span class="count">{{ tab.count }}</span>
          }
        </button>
      }
    </div>
  `,
  styles: [`
    :host { display: block; }
    .tabs {
      display: flex;
      align-items: center;
      gap: var(--cmp-s1);
      border-bottom: 1px solid var(--cmp-border);
      padding: 0 var(--cmp-s5);
      overflow-x: auto;
    }
    .tab {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      padding: var(--cmp-s3) var(--cmp-s3);
      background: transparent;
      border: 0;
      border-bottom: 2px solid transparent;
      margin-bottom: -1px;
      font: var(--cmp-body);
      color: var(--cmp-text-secondary);
      cursor: pointer;
      white-space: nowrap;
    }
    .tab:hover { color: var(--cmp-text); }
    .tab:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); }
    .tab.active {
      color: var(--primaryColor500);
      border-bottom-color: var(--primaryColor500);
      font-weight: 600;
    }
    /* The figure beside a label is secondary to it, and stays so when the tab
       is selected - the label is what is being chosen. */
    .count {
      font: var(--cmp-caption);
      color: var(--cmp-text-muted);
      background: var(--cmp-surface-sunken);
      border-radius: var(--cmp-r-full);
      padding: 1px 7px;
    }
  `],
})
export class TabsComponent {

  /** The tabs, in the order they appear. */
  @Input({ required: true }) tabs: TabItem[] = [];

  /** The key of the tab currently showing. */
  @Input({ required: true }) active!: string;

  /** The key of the tab that was chosen. */
  readonly select = output<string>();
}
