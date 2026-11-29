import { Injectable } from '@angular/core';

/** Where the token is kept between page loads within one browser tab. */
const STORAGE_KEY = 'campus.accessToken';

/**
 * Holds the access token the API calls are made with.
 *
 * sessionStorage rather than localStorage: the token dies with the tab, so
 * closing the browser ends the session rather than leaving a credential on
 * disk for the next person at the machine.
 *
 * Reading it can throw - a browser with site data blocked raises on access
 * rather than returning null - so every read and write is guarded and the
 * application carries on without a stored token rather than failing to start.
 */
@Injectable({ providedIn: 'root' })
export class AccessTokenStore {

  get(): string | null {
    try {
      return sessionStorage.getItem(STORAGE_KEY);
    } catch {
      return null;
    }
  }

  set(token: string): void {
    try {
      sessionStorage.setItem(STORAGE_KEY, token);
    } catch {
      // A tab that cannot store the token still works for as long as it is
      // open, because the value is also held by whoever called set().
    }
  }

  clear(): void {
    try {
      sessionStorage.removeItem(STORAGE_KEY);
    } catch {
      // Nothing to do: there was nothing stored to begin with.
    }
  }
}
