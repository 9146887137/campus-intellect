import { Injectable } from '@angular/core';

/**
 * Whether this application is running inside the campus-core shell.
 *
 * The shell draws embedded applications in an iframe and appends
 * `embeded=true` to the URL - its spelling, not ours. When that flag is
 * present the shell is already providing the navigation rail, the top bar and
 * the institute name, so drawing our own would give the user two of each.
 *
 * Read once at construction. The answer cannot change without a page load,
 * and a value that is read on every render should not re-parse a URL each
 * time.
 */
@Injectable({ providedIn: 'root' })
export class EmbeddingService {

  /** True when the campus-core shell is hosting this application. */
  readonly embedded: boolean;

  constructor() {
    this.embedded = EmbeddingService.detect();
  }

  /**
   * Works out whether the shell is hosting us.
   *
   * The query flag is what decides it, not merely being in an iframe: this
   * application could legitimately be framed by something else, and that is
   * not a reason to hide its own navigation.
   */
  private static detect(): boolean {
    try {
      return new URL(window.location.href).searchParams.get('embeded') === 'true';
    } catch {
      return false;
    }
  }
}
