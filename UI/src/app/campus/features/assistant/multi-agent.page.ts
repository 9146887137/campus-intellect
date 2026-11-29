import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, of } from 'rxjs';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';

/**
 * The way through to the multi-agent platform.
 *
 * <p>A landing rather than a copy. The platform is its own Angular
 * application on its own port, with its own agents, tools and executions;
 * putting a half of it in here would leave two chat screens to keep in step.
 * What this page does is say where it is, whether it is up, and how this
 * institute appears to it - and open it.
 *
 * <p>When the two are merged this is the route the merged screen takes, so
 * the navigation entry and the link into it do not move.
 */
@Component({
  selector: 'cmp-multi-agent-page',
  standalone: true,
  imports: [ButtonComponent, CardComponent, IconComponent, PageHeaderComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header [title]="'CI_MAS_TITLE' | t" [description]="'CI_MAS_DESCRIPTION' | t">
      <cmp-button variant="primary" (click)="open()">
        <cmp-icon name="arrow-square-out-bold" [size]="15" /> {{ 'CI_MAS_OPEN' | t }}
      </cmp-button>
    </cmp-page-header>

    <cmp-card>
      <ul class="endpoints">
        <li>
          <span class="what">{{ 'CI_MAS_API' | t }}</span>
          <code>{{ apiUrl }}</code>
          <span class="state" [class.up]="apiUp()">
            {{ (apiUp() ? 'CI_MAS_RUNNING' : 'CI_MAS_DOWN') | t }}
          </span>
        </li>
        <li>
          <span class="what">{{ 'CI_MAS_UI' | t }}</span>
          <code>{{ consoleUrl }}</code>
          <span class="state" [class.up]="consoleUp()">
            {{ (consoleUp() ? 'CI_MAS_RUNNING' : 'CI_MAS_DOWN') | t }}
          </span>
        </li>
        <li>
          <span class="what">{{ 'CI_MAS_MCP' | t }}</span>
          <code>{{ mcpUrl }}</code>
          <span class="state up">{{ 'CI_MAS_RUNNING' | t }}</span>
        </li>
      </ul>

      <p class="note">
        <cmp-icon name="info" [size]="14" />
        {{ 'CI_MAS_MERGE_NOTE' | t }}
      </p>
    </cmp-card>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); }

    .endpoints { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .endpoints li {
      display: grid; grid-template-columns: minmax(0, 1fr) auto auto;
      align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
    }
    .what { font: var(--cmp-small); color: var(--cmp-text); }
    code { font-family: var(--cmp-font-mono, monospace); font-size: 11.5px; color: var(--cmp-text-secondary); }
    .state {
      font: var(--cmp-caption); font-weight: 600;
      color: var(--cmp-text-muted);
      padding: 2px var(--cmp-s3); border-radius: var(--cmp-r-full);
      background: var(--cmp-surface-sunken);
    }
    .state.up { color: var(--statusSuccess); background: var(--statusSuccessBg, var(--cmp-surface-sunken)); }

    .note {
      display: flex; align-items: center; gap: var(--cmp-s2);
      margin: var(--cmp-s4) 0 0; font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
  `],
})
export class MultiAgentPage implements OnInit {

  /* Where the platform lives on a developer's machine. Read from nothing:
     these are the ports its own README fixes, and a setting nobody ever
     changes is a setting that only hides where the thing is. */
  readonly apiUrl = 'http://localhost:8090/multiagent';
  readonly consoleUrl = 'http://localhost:5173';
  readonly mcpUrl = `${window.location.origin.replace(/:\d+$/, ':8081')}/campusIntellect/campus/mcp`;

  readonly apiUp = signal(false);
  readonly consoleUp = signal(false);

  private readonly http = inject(HttpClient);

  ngOnInit(): void {
    /* A plain GET, and any answer at all counts as up: the platform refuses
       an unauthenticated call, and a refusal is still proof it is there. */
    this.http.get(`${this.apiUrl}/actuator/health`, { responseType: 'text' })
      .pipe(catchError((error: { status?: number }) => of(error.status ? 'up' : '')))
      .subscribe((answer) => this.apiUp.set(answer !== ''));

    this.http.get(this.consoleUrl, { responseType: 'text' })
      .pipe(catchError((error: { status?: number }) => of(error.status ? 'up' : '')))
      .subscribe((answer) => this.consoleUp.set(answer !== ''));
  }

  open(): void {
    window.open(this.consoleUrl, '_blank');
  }
}
