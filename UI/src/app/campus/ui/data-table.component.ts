import { NgTemplateOutlet } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ContentChild,
  Input,
  TemplateRef,
  booleanAttribute,
  output,
} from '@angular/core';
import { AsyncState } from '../core/api/async-state';
import { StatePanelComponent } from './state-panel.component';
import { TranslatePipe } from '../core/i18n/translate.pipe';
import { IconComponent } from './icon.component';

/** One column of a table. */
export interface TableColumn<T> {
  /** Label key for the header cell, resolved through campus-core. */
  header: string;
  /** Which field to print when no cell template is given. */
  field?: keyof T & string;
  /** Column width as a CSS grid track, for example '1fr' or '140px'. */
  width?: string;
  /** Right-align, for numbers and amounts. */
  numeric?: boolean;
  /** Identifier a cell template matches on. */
  key?: string;
}

/**
 * A list of rows, with the four states a list can be in.
 *
 * The table takes an {@link AsyncState} rather than a plain array, so it is the
 * table - not every page that uses one - that decides what loading, failure and
 * genuine emptiness look like. A page passes what it has and gets the right
 * thing on screen.
 *
 * Columns are laid out with CSS grid rather than a real <table>. A grid lets
 * every row share one track definition, so columns line up without fixed
 * widths, and a row stays a single focusable element. The header keeps
 * role="row" and friends so it is still announced as a table.
 */
@Component({
  selector: 'cmp-data-table',
  standalone: true,
  imports: [NgTemplateOutlet, StatePanelComponent, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @switch (state.status) {
      @case ('loaded') {
        @if (state.value.length === 0) {
          <cmp-state-panel mode="empty" [title]="emptyTitle" [message]="emptyMessage" />
        } @else {
          <div class="grid" role="table" [attr.aria-rowcount]="state.value.length + 1">
            <div class="row head" role="row" [style.grid-template-columns]="tracks">
              @for (column of columns; track column.header) {
                <div class="cell" role="columnheader" [class.numeric]="column.numeric">{{ column.header | t }}</div>
              }
            </div>
            @for (row of state.value; track trackRow(row)) {
              <div
                class="row body"
                role="row"
                [style.grid-template-columns]="tracks"
                [class.clickable]="rowClickable"
                [attr.tabindex]="rowClickable ? 0 : null"
                (click)="onRowActivate(row)"
                (keydown.enter)="onRowActivate(row)"
                (keydown.space)="onRowActivate(row)"
              >
                @for (column of columns; track column.header) {
                  <div class="cell" role="cell" [class.numeric]="column.numeric">
                    @if (cellTemplate) {
                      <ng-container
                        [ngTemplateOutlet]="cellTemplate"
                        [ngTemplateOutletContext]="{ $implicit: row, column: column }"
                      />
                    } @else {
                      {{ valueOf(row, column) }}
                    }
                  </div>
                }
              </div>
            }
          </div>
        }
      }
      @case ('loading') { <cmp-state-panel mode="loading" /> }
      @case ('failed')  { <cmp-state-panel mode="failed" [message]="state.message" (retry)="retry.emit()" /> }
      @case ('idle')    { <cmp-state-panel mode="loading" /> }
    }
  `,
  styles: [`
    /* The table takes the height it is given and scrolls its rows inside, so
       the header stays put and the page itself does not grow past the window. */
    :host { display: flex; flex-direction: column; min-height: 0; flex: 1; }
    .grid { width: 100%; flex: 1; min-height: 0; overflow: auto; }
    /* The horizontal scrollbar stays visible: a grid wider than the screen
       gives no other sign that there are more columns to the right. */
    .grid::-webkit-scrollbar { height: 10px; }
    .grid::-webkit-scrollbar-thumb {
      background: var(--neutral200);
      border-radius: var(--cmp-r-full);
      border: 3px solid var(--cmp-surface);
    }
    .row {
      display: grid;
      align-items: center;
      gap: var(--cmp-s4);
      padding: 0 var(--cmp-s5);
      min-width: max-content;
    }
    .row.head {
      height: 44px;
      background: var(--neutral50);
      border-bottom: 1px solid var(--cmp-border);
      position: sticky;
      top: 0;
      z-index: 1;
    }
    /* Sentence case, not small caps: this is how core labels its grids, and a
       column called "Sits under" is easier to read than one called SITS UNDER. */
    .row.head .cell {
      font: var(--cmp-body-strong);
      color: var(--cmp-text-secondary);
    }
    .row.body {
      min-height: 56px;
      padding-top: var(--cmp-s2);
      padding-bottom: var(--cmp-s2);
      border-bottom: 1px solid var(--cmp-border-subtle);
      font: var(--cmp-body);
      color: var(--cmp-text);
    }
    .row.body:last-child { border-bottom: 0; }
    .row.body.clickable { cursor: pointer; }
    .row.body.clickable:hover { background: var(--accentColor50); }
    .row.body.clickable:focus-visible {
      box-shadow: inset var(--cmp-focus-ring);
      border-radius: 0;
    }
    .cell { min-width: 0; overflow: hidden; text-overflow: ellipsis; }
    .cell.numeric { text-align: right; font-variant-numeric: tabular-nums; }
  `],
})
export class DataTableComponent<T extends object> {

  /** The rows, and whether they arrived. */
  @Input({ required: true }) state!: AsyncState<T[]>;

  /** The columns, in the order they appear. */
  @Input({ required: true }) columns: TableColumn<T>[] = [];

  /** Label key for the heading when the server answered with nothing. */
  @Input() emptyTitle = '';

  /** Sentence under that heading, saying what would put something here. */
  @Input() emptyMessage?: string;

  /** Whether a row responds to a click. */
  @Input({ transform: booleanAttribute }) rowClickable = false;

  /**
   * Draws a cell. Receives the row as $implicit and the column as `column`,
   * so one template can switch on `column.key` and render every column.
   */
  @ContentChild('cell') cellTemplate?: TemplateRef<unknown>;

  /**
   * Which field identifies a row.
   *
   * Rows are tracked by it, so redrawing a list after a save reuses the DOM
   * for rows that did not change. Not every endpoint calls it `id` - the ones
   * that hide their database ids send a `publicId` instead - so the page says
   * which field to use.
   */
  @Input() rowKey = 'id';

  /** A row was clicked, or activated from the keyboard. */
  readonly rowActivate = output<T>();

  /** The Retry button on a failure was pressed. */
  readonly retry = output<void>();

  /** The grid track list, built once per change of columns. */
  get tracks(): string {
    return this.columns.map((column) => column.width ?? 'minmax(120px, 1fr)').join(' ');
  }

  trackRow(row: T): string {
    return String((row as Record<string, unknown>)[this.rowKey]);
  }

  valueOf(row: T, column: TableColumn<T>): string {
    if (!column.field) {
      return '';
    }
    const value = row[column.field];
    return value === null || value === undefined || value === '' ? '—' : String(value);
  }

  onRowActivate(row: T): void {
    if (this.rowClickable) {
      this.rowActivate.emit(row);
    }
  }
}
