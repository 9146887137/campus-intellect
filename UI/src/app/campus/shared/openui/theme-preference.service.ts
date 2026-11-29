import { Injectable, signal } from '@angular/core';

/** Light, dark, or whatever the operating system is set to. */
export type ThemePreference = 'light' | 'dark' | 'system';

/**
 * Which theme the OpenUI renderer should draw charts for.
 *
 * <p>A shim, deliberately small. The renderer came from the multi-agent
 * platform, where a service of this name carries the user's choice; this
 * product takes its theme from campus-core's {@code data-theme} attribute
 * instead, which the renderer already watches for itself.
 *
 * <p>What the signal is for is the one thing an attribute watcher cannot do:
 * tell the renderer that the preference changed before the attribute does, so
 * a chart repaints with the rest of the page rather than a frame later.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {

  private readonly current = signal<ThemePreference>('system');

  readonly preference = this.current.asReadonly();

  set(preference: ThemePreference): void {
    this.current.set(preference);
  }
}
