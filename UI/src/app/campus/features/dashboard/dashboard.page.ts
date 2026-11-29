import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { AsyncState, failed, loaded, loading } from '../../core/api/async-state';
import { DashboardMetric } from '../../core/models/campus.models';
import { SessionService } from '../../core/api/session.service';
import { CardComponent } from '../../ui/card.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { StatTileComponent } from '../../ui/stat-tile.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { DashboardService } from './dashboard.service';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';

/** The opening screen: how the institute is doing, in numbers. */
@Component({
  selector: 'cmp-dashboard-page',
  standalone: true,
  imports: [CardComponent, PageHeaderComponent, StatTileComponent, StatePanelComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header [title]="greeting" [description]="subtitle" />

    @switch (state().status) {
      @case ('loaded') {
        @if (metrics().length === 0) {
          <cmp-card>
            <cmp-state-panel
              mode="empty"
              [title]="'CI_DASHBOARD_EMPTY_TITLE' | t"
              [message]="'CI_DASHBOARD_EMPTY_MESSAGE' | t"
            />
          </cmp-card>
        } @else {
          <section class="tiles" [attr.aria-label]="'CI_DASHBOARD_FIGURES_ARIA' | t">
            @for (metric of metrics(); track metric.key) {
              <cmp-stat-tile
                [label]="metric.label"
                [value]="metric.value"
                [deltaPercent]="metric.deltaPercent"
                [improvement]="metric.improvement"
                [periodLabel]="'CI_DASHBOARD_PERIOD' | t"
              />
            }
          </section>
        }
      }
      @case ('failed') {
        <cmp-card>
          <cmp-state-panel mode="failed" [message]="failureMessage" (retry)="load()" />
        </cmp-card>
      }
      @default {
        <cmp-card><cmp-state-panel mode="loading" /></cmp-card>
      }
    }
  `,
  styles: [`
    .tiles {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
      gap: var(--cmp-s4);
    }
  `],
})
export class DashboardPage implements OnInit {

  private readonly dashboard = inject(DashboardService);
  private readonly session = inject(SessionService);
  private readonly translations = inject(TranslationService);

  readonly state = signal<AsyncState<DashboardMetric[]>>({ status: 'idle' });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set(loading());
    this.dashboard.findMetrics().subscribe({
      next: (metrics) => this.state.set(loaded(metrics)),
      error: (error: Error) => this.state.set(failed(error.message)),
    });
  }

  metrics(): DashboardMetric[] {
    const current = this.state();
    return current.status === 'loaded' ? current.value : [];
  }

  get failureMessage(): string {
    const current = this.state();
    return current.status === 'failed' ? current.message : '';
  }

  /** Addressed to whoever is signed in, falling back to the plain noun. */
  get greeting(): string {
    const name = this.session.user()?.name;
    if (!name) {
      return this.translations.translate('CI_DASHBOARD_TITLE');
    }
    return `${this.translations.translate('CI_DASHBOARD_GREETING')}, ${name.split(/\s+/)[0]}`;
  }

  get subtitle(): string {
    return this.session.user()?.instituteName
      ?? this.translations.translate('CI_DASHBOARD_SUBTITLE');
  }
}
