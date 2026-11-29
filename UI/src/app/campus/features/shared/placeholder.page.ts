import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { CardComponent } from '../../ui/card.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { StatePanelComponent } from '../../ui/state-panel.component';
import { TranslatePipe } from '../../core/i18n/translate.pipe';

/**
 * A section that is routed and navigable but has no screen yet.
 *
 * Deliberately says so, rather than showing a convincing-looking screen with
 * invented rows in it. Someone clicking Timetable before the timetable exists
 * should be able to tell at a glance that they are early, not that the
 * institute has no timetable.
 */
@Component({
  selector: 'cmp-placeholder-page',
  standalone: true,
  imports: [CardComponent, PageHeaderComponent, StatePanelComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header [title]="titleKey | t" [description]="descriptionKey | t" />
    <cmp-card>
      <cmp-state-panel
        mode="empty"
        [title]="'CI_STATE_NOT_BUILT_TITLE' | t"
        [message]="'CI_STATE_NOT_BUILT_MESSAGE' | t"
      />
    </cmp-card>
  `,
})
export class PlaceholderPage {
  private readonly route = inject(ActivatedRoute);

  /** Label key for the heading, supplied by the route. */
  get titleKey(): string {
    return this.route.snapshot.data['titleKey'] ?? '';
  }

  /** Label key of the group this page sits in, for the heading above it. */
  get parentKey(): string {
    return this.route.snapshot.data['parentKey'] ?? '';
  }

  /** Label key for the sentence under it, supplied by the route. */
  get descriptionKey(): string {
    return this.route.snapshot.data['descriptionKey'] ?? '';
  }
}
