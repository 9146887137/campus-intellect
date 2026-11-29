import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { navigationFor } from '../core/nav/navigation';
import { SessionService } from '../core/api/session.service';
import { EmbeddingService } from '../core/embedding.service';
import { StatePanelComponent } from '../ui/state-panel.component';
import { ToastHostComponent } from '../ui/toast-host.component';
import { TranslatePipe } from '../core/i18n/translate.pipe';
import { SidebarComponent } from './sidebar.component';
import { TopbarComponent } from './topbar.component';

/**
 * The frame every page is drawn inside: rail on the left, bar across the top,
 * routed page in the middle.
 *
 * The frame is the only part that knows who is signed in. A page is handed a
 * route and renders it; it never asks what the user may see, because the
 * navigation they could have arrived from was built for their role.
 *
 * Inside the campus-core shell the rail and the bar are left out: the shell
 * already draws both, and a second set would mean two navigations and two
 * account menus on one screen. The pages are unchanged either way.
 *
 * Until campus-core has answered, the frame says so instead of rendering a
 * page. A screen drawn before the role is known would either show sections the
 * person cannot use or hide ones they can, and both are worse than waiting.
 */
@Component({
  selector: 'cmp-shell',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent, TopbarComponent, StatePanelComponent, ToastHostComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="shell" [class.embedded]="embedded">
      @if (!embedded) {
        <cmp-sidebar
          [groups]="navigation()"
          [collapsed]="collapsed()"
          (toggleCollapse)="collapsed.set(!collapsed())"
        />
      }
      <div class="main">
        @if (!embedded) {
          <cmp-topbar [user]="session.user()" />
        }
        <main class="content">
          <div class="inner">
            @if (session.user()) {
              <router-outlet />
            } @else if (session.loading()) {
              <cmp-state-panel mode="loading" [title]="'CI_STATE_SIGNING_IN' | t" />
            } @else {
              <cmp-state-panel
                mode="failed"
                [title]="'CI_STATE_NO_USER_TITLE' | t"
                [message]="session.failure() ?? ('CI_STATE_NO_USER_MESSAGE' | t)"
                (retry)="session.load()"
              />
            }
          </div>
        </main>
      </div>
    </div>

    <!-- Mounted once here rather than per page, so a confirmation survives the
         navigation that a save sometimes triggers. -->
    <cmp-toast-host />
  `,
  styles: [`
    .shell { display: flex; height: 100vh; overflow: hidden; }
    /* Inside the shell the host already scrolls and already has chrome, so the
       embedded copy stops claiming the full viewport height and stops drawing
       a background behind the host's own. */
    .shell.embedded { height: auto; min-height: 100%; }
    .shell.embedded .content { overflow: visible; }
    .shell.embedded .inner { padding-top: var(--cmp-s5); }
    .main { display: flex; flex-direction: column; flex: 1; min-width: 0; }
    .content { flex: 1; overflow-y: auto; display: flex; flex-direction: column; }
    /* Full width, not a centred column: the grids carry a lot of columns, and
       a capped width leaves them scrolling sideways inside empty margins. */
    .inner {
      width: 100%;
      flex: 1;
      min-height: 0;
      display: flex;
      flex-direction: column;
      padding: var(--cmp-s6) var(--cmp-s6) var(--cmp-s6);
    }
    /* A routed page is a column too, so a page whose last element is a grid
       can hand it the space left between the header and the bottom edge. */
    .inner > * { min-height: 0; }
  `],
})
export class ShellComponent {
  readonly session = inject(SessionService);

  /** True when the campus-core shell is drawing the chrome around us. */
  readonly embedded = inject(EmbeddingService).embedded;

  /** Whether the rail is narrowed. A view preference, so it lives in the view. */
  readonly collapsed = signal(false);

  /** The navigation tree this user's role is offered. */
  readonly navigation = computed(() => {
    const user = this.session.user();
    return user ? navigationFor(user.primaryRole) : [];
  });
}
