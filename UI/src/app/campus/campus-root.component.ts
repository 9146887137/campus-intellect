import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AccessTokenStore } from './core/api/access-token.store';
import { SessionService } from './core/api/session.service';
import { TranslationService } from './core/i18n/translation.service';

/**
 * The application's root.
 *
 * Three jobs before the first screen appears: take an access token off the URL
 * if one was passed, fetch the interface's words from campus-core, and ask
 * core who is signed in - the frame builds its navigation from that answer.
 *
 * Deliberately not an APP_INITIALIZER. The application has to start even when
 * core cannot be reached, and say so, rather than hanging on a request that is
 * never going to return.
 */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: '<router-outlet />',
})
export class CampusRootComponent implements OnInit {

  private readonly session = inject(SessionService);
  private readonly tokens = inject(AccessTokenStore);
  private readonly translations = inject(TranslationService);

  ngOnInit(): void {
    this.captureTokenFromUrl();

    // Both go out at once. Neither waits on the other: the labels do not
    // depend on who is signed in, and the frame has its English fallbacks to
    // render with until core answers.
    this.translations.load().subscribe();
    this.session.load();
  }

  /**
   * Accepts an access token handed over in the URL, then removes it from it.
   *
   * This is how another application hands this one a session - the shell
   * redirects here with a token rather than making the user sign in twice.
   *
   * The token is moved into session storage and stripped from the address bar
   * in the same breath, using replaceState so it leaves no history entry. A
   * credential left in a URL ends up in the back button, in a bookmark, in the
   * Referer header of the next request and in any server log along the way.
   */
  private captureTokenFromUrl(): void {
    const url = new URL(window.location.href);
    const token = url.searchParams.get('token');
    if (!token) {
      return;
    }

    this.tokens.set(token);
    url.searchParams.delete('token');
    window.history.replaceState({}, '', url.toString());
  }
}
