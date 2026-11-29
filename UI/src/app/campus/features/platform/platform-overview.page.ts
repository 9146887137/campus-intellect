import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../../../environments/environment';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { CoreAdminService } from './core-admin.service';

/**
 * Where the platform itself is configured.
 *
 * <p>Everything on this screen belongs to campus-core rather than to the
 * institute: who may sign in, what they may do, what the application is
 * called in each language. They are gathered here because an administrator
 * thinks of them as one job, not because they are one service.
 *
 * <p>Each card says plainly whether this product configures the thing or
 * hands it to the system that owns it. A card that pretended to own
 * Keycloak's password rules would be lying to the one person who most needs
 * to know where the setting really lives.
 */
@Component({
  selector: 'cmp-platform-overview-page',
  standalone: true,
  imports: [ButtonComponent, CardComponent, IconComponent, PageHeaderComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_PLATFORM_TITLE' | t"
      [description]="'CI_PLATFORM_DESCRIPTION' | t"
    >
      <span class="state" [class.up]="coreUp()">
        <cmp-icon [name]="coreUp() ? 'check-circle-bold' : 'warning-bold'" [size]="14" />
        {{ (coreUp() ? 'CI_PLATFORM_CORE_UP' : 'CI_PLATFORM_CORE_DOWN') | t }}
      </span>
    </cmp-page-header>

    <div class="grid">
      @for (card of cards; track card.key) {
        <cmp-card>
          <div class="card">
            <span class="icon"><cmp-icon [name]="card.icon" [size]="18" /></span>
            <h3>{{ card.title }}</h3>
            <p>{{ card.text }}</p>

            @if (card.route) {
              <cmp-button variant="secondary" size="sm" (click)="go(card.route)">
                {{ card.action }}
              </cmp-button>
            } @else if (card.href) {
              <!-- Opened rather than redrawn: the system that owns the
                   setting is the one that should take the change. -->
              <cmp-button variant="secondary" size="sm" (click)="open(card.href)">
                <cmp-icon name="arrow-square-out-bold" [size]="14" /> {{ card.action }}
              </cmp-button>
            } @else {
              <span class="later">{{ card.action }}</span>
            }
          </div>
        </cmp-card>
      }
    </div>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s5); }

    .state {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
    .state.up { color: var(--statusSuccess); }

    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(255px, 1fr)); gap: var(--cmp-s4); }
    .card { display: flex; flex-direction: column; gap: var(--cmp-s2); height: 100%; }
    .icon {
      display: grid; place-items: center; width: 34px; height: 34px;
      border-radius: var(--cmp-r-sm); background: var(--primaryColor50); color: var(--primaryColor600);
      margin-bottom: var(--cmp-s2);
    }
    h3 { margin: 0; font: var(--cmp-body-strong); }
    p { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); flex: 1; }
    .later {
      font: var(--cmp-caption); color: var(--cmp-text-muted);
      padding-top: var(--cmp-s2); border-top: 1px dashed var(--cmp-border-subtle);
    }
    cmp-button { align-self: flex-start; margin-top: var(--cmp-s2); }
  `],
})
export class PlatformOverviewPage implements OnInit {

  readonly coreUp = signal(false);

  readonly cards = [
    {
      key: 'users', icon: 'users-bold', title: 'Institution users',
      text: 'Everyone campus-core holds for this institute, with the roles each of them carries and the details on file.',
      action: 'Open users', route: '/platform/users',
    },
    {
      key: 'roles', icon: 'identification-badge-bold', title: 'Roles and access',
      text: 'Who is a principal, a teacher, a student or a parent, at which institution, and whether that role is live.',
      action: 'Open roles', route: '/platform/roles',
    },
    {
      key: 'account', icon: 'user-bold', title: 'Passwords and sign-in',
      text: 'Passwords, two-factor and sessions are held by the identity service, not by this product. It opens its own account page.',
      action: 'Open the account page', href: `${window.location.origin.replace(/:\d+$/, ':8180')}/realms/campus-local/account`,
    },
    {
      key: 'menus', icon: 'tree-structure-bold', title: 'Modules and menus',
      text: 'What appears in the rail, and in what order. Held in the platform shell that hosts this application.',
      action: 'Configured in the shell, not here', href: '',
    },
    {
      key: 'languages', icon: 'translate-bold', title: 'Languages',
      text: 'Every caption in this application is a key, resolved at render. Adding a language is adding a set of values for those keys.',
      action: 'One language set up so far', href: '',
    },
    {
      key: 'agents', icon: 'sparkle-bold', title: 'Agents and tools',
      text: 'The assistant, the tools it may call and the models behind them are set up in the agent platform.',
      action: 'Open the agent platform', href: environment.maipUiUrl,
    },
  ];

  private readonly core = inject(CoreAdminService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    /* Any answer at all proves core is there; a refusal still means reachable. */
    this.core.myInstitutes().subscribe({
      next: () => this.coreUp.set(true),
      error: (error: { status?: number }) => this.coreUp.set((error.status ?? 0) !== 0),
    });
  }

  go(route: string): void {
    this.router.navigateByUrl(route);
  }

  open(href: string): void {
    if (href !== '') {
      window.open(href, '_blank');
    }
  }
}
